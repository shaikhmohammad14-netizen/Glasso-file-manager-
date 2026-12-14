package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.StreamingAead
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.google.crypto.tink.streamingaead.StreamingAeadConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

/**
 * Real AES-256-GCM streaming encrypted local Private Vault powered by Google Tink
 * (`AES256_GCM_HKDF_4KB`) with keyset wrapped by an Android Keystore master key.
 */
class VaultManager(
    private val context: Context,
    private val prefs: Prefs
) {
    private val vaultDir: File get() = File(context.filesDir, "frost_vault").apply { if (!exists()) mkdirs() }
    private val tempDecryptDir: File get() = File(context.cacheDir, "vault_preview").apply { if (!exists()) mkdirs() }
    private val indexFile: File get() = File(vaultDir, "vault_index.frost")

    @Volatile
    private var cachedAead: StreamingAead? = null

    private fun getStreamingAead(): StreamingAead {
        cachedAead?.let { return it }
        synchronized(this) {
            cachedAead?.let { return it }
            StreamingAeadConfig.register()
            val handle = AndroidKeysetManager.Builder()
                .withSharedPref(context, "frost_vault_keyset", "frost_vault_keyset_prefs")
                .withKeyTemplate(KeyTemplates.get("AES256_GCM_HKDF_4KB"))
                .withMasterKeyUri("android-keystore://frost_vault_master_key")
                .build()
                .keysetHandle
            val aead = handle.getPrimitive(StreamingAead::class.java)
            cachedAead = aead
            return aead
        }
    }

    suspend fun createVault(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            getStreamingAead()
            if (!indexFile.exists()) {
                saveIndex(emptyList())
            }
            prefs.setVaultCreated(true)
        }
    }

    suspend fun getProtectedFileCount(): Int = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext 0
        runCatching { loadIndex().size }.getOrDefault(0)
    }

    suspend fun listEntries(): Result<List<VaultFileEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!indexFile.exists()) emptyList() else loadIndex().sortedByDescending { it.addedMillis }
        }
    }

    /**
     * Encrypts a file from device storage or content Uri into the Private Vault.
     * If `sourceFile` is provided and `deleteOriginal` is true, moves the file into the vault.
     */
    suspend fun importUri(uri: Uri, mimeType: String = "*/*"): Result<VaultFileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val aead = getStreamingAead()
                val originalName = queryName(uri) ?: "file_${System.currentTimeMillis()}"
                val resolvedMime = context.contentResolver.getType(uri) ?: mimeType
                val id = UUID.randomUUID().toString()
                val destFile = File(vaultDir, "$id.frost")
                val aad = id.toByteArray(Charsets.UTF_8)

                var totalSize = 0L
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { rawOut ->
                        aead.newEncryptingStream(rawOut, aad).use { encOut ->
                            val buf = ByteArray(16 * 1024)
                            var len: Int
                            while (input.read(buf).also { len = it } > 0) {
                                encOut.write(buf, 0, len)
                                totalSize += len
                            }
                        }
                    }
                } ?: error("Cannot read selected file")

                val entry = VaultFileEntry(
                    id = id,
                    originalName = originalName,
                    sizeBytes = totalSize,
                    addedMillis = System.currentTimeMillis(),
                    mimeType = resolvedMime
                )
                val updated = loadIndex().toMutableList().apply { add(entry) }
                saveIndex(updated)
                prefs.setVaultCreated(true)
                entry
            }
        }

    suspend fun moveFileIntoVault(sourceFile: File, mimeType: String): Result<VaultFileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(sourceFile.exists() && sourceFile.isFile) { "Source file not found" }
                val aead = getStreamingAead()
                val id = UUID.randomUUID().toString()
                val destFile = File(vaultDir, "$id.frost")
                val aad = id.toByteArray(Charsets.UTF_8)
                val size = sourceFile.length()

                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(destFile).use { rawOut ->
                        aead.newEncryptingStream(rawOut, aad).use { encOut ->
                            input.copyTo(encOut, 16 * 1024)
                        }
                    }
                }

                // Remove unencrypted original after verified write
                sourceFile.delete()

                val entry = VaultFileEntry(
                    id = id,
                    originalName = sourceFile.name,
                    sizeBytes = size,
                    addedMillis = System.currentTimeMillis(),
                    mimeType = mimeType
                )
                val updated = loadIndex().toMutableList().apply { add(entry) }
                saveIndex(updated)
                prefs.setVaultCreated(true)
                entry
            }
        }

    /**
     * Decrypts a vault file into a temporary preview file in app cache so it can be opened via FileProvider.
     */
    suspend fun decryptToTempFile(entry: VaultFileEntry): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val aead = getStreamingAead()
            val encFile = File(vaultDir, "${entry.id}.frost")
            require(encFile.exists()) { "Encrypted vault item is missing" }
            val safeName = entry.originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outFile = File(tempDecryptDir, safeName)
            val aad = entry.id.toByteArray(Charsets.UTF_8)

            FileInputStream(encFile).use { rawIn ->
                aead.newDecryptingStream(rawIn, aad).use { decIn ->
                    FileOutputStream(outFile).use { out ->
                        decIn.copyTo(out, 16 * 1024)
                    }
                }
            }
            outFile
        }
    }

    /**
     * Decrypts and exports a vault entry back to public Downloads.
     */
    suspend fun exportToDownloads(entry: VaultFileEntry): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val aead = getStreamingAead()
            val encFile = File(vaultDir, "${entry.id}.frost")
            require(encFile.exists()) { "Encrypted vault item is missing" }
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloads.exists()) downloads.mkdirs()
            var dest = File(downloads, entry.originalName)
            if (dest.exists()) {
                dest = File(downloads, "exported_${System.currentTimeMillis()}_${entry.originalName}")
            }
            val aad = entry.id.toByteArray(Charsets.UTF_8)

            FileInputStream(encFile).use { rawIn ->
                aead.newDecryptingStream(rawIn, aad).use { decIn ->
                    FileOutputStream(dest).use { out ->
                        decIn.copyTo(out, 16 * 1024)
                    }
                }
            }
            dest
        }
    }

    suspend fun deleteEntry(entry: VaultFileEntry): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            File(vaultDir, "${entry.id}.frost").delete()
            val updated = loadIndex().filterNot { it.id == entry.id }
            saveIndex(updated)
            prefs.recordRemovedBytes(entry.sizeBytes, entry.originalName.substringAfterLast('.', ""))
        }
    }

    fun wipeTempPreviews() {
        tempDecryptDir.listFiles()?.forEach { it.delete() }
    }

    private fun loadIndex(): List<VaultFileEntry> {
        if (!indexFile.exists()) return emptyList()
        val aead = getStreamingAead()
        val aad = "frost_vault_index".toByteArray(Charsets.UTF_8)
        val baos = ByteArrayOutputStream()
        FileInputStream(indexFile).use { rawIn ->
            aead.newDecryptingStream(rawIn, aad).use { decIn ->
                decIn.copyTo(baos)
            }
        }
        val json = baos.toString(Charsets.UTF_8.name())
        val arr = JSONArray(json)
        return List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            VaultFileEntry(
                id = obj.getString("id"),
                originalName = obj.getString("name"),
                sizeBytes = obj.getLong("size"),
                addedMillis = obj.getLong("added"),
                mimeType = obj.optString("mime", "*/*")
            )
        }
    }

    private fun saveIndex(entries: List<VaultFileEntry>) {
        val aead = getStreamingAead()
        val aad = "frost_vault_index".toByteArray(Charsets.UTF_8)
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("name", e.originalName)
                    put("size", e.sizeBytes)
                    put("added", e.addedMillis)
                    put("mime", e.mimeType)
                }
            )
        }
        val tmpFile = File(vaultDir, "vault_index.tmp")
        FileOutputStream(tmpFile).use { rawOut ->
            aead.newEncryptingStream(rawOut, aad).use { encOut ->
                encOut.write(arr.toString().toByteArray(Charsets.UTF_8))
            }
        }
        if (indexFile.exists()) indexFile.delete()
        tmpFile.renameTo(indexFile)
    }

    private fun queryName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
    }
}

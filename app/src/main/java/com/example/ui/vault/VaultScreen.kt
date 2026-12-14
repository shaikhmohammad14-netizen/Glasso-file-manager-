package com.example.ui.vault

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddModerator
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FormatUtils
import com.example.data.VaultFileEntry
import com.example.ui.components.JellyAccentSurface
import com.example.ui.components.JellyButton
import com.example.ui.components.JellyButtonStyle
import com.example.ui.components.JellyDialog
import com.example.ui.components.JellyIconButton
import com.example.ui.components.JellySurface
import com.example.ui.components.jellyClick
import com.example.ui.theme.FrostMonoSmall
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors
import java.io.File

@Composable
fun VaultScreen(
    viewModel: VaultViewModel,
    onOpenDecryptedFile: (File) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalFrostColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var deleteTarget by remember { mutableStateOf<VaultFileEntry?>(null) }

    // Block screenshots & recents preview while on Vault screens (FLAG_SECURE)
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Auto-lock vault when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && viewModel.uiState.value.isUnlocked) {
                viewModel.lockVault()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importFiles(uris, onShowMessage)
        }
    }

    fun promptBiometricUnlock() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            onShowMessage("Biometric authentication unavailable")
            return
        }
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val bm = BiometricManager.from(context)
        val canAuth = bm.canAuthenticate(authenticators)

        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            // Device has no biometric or lock-screen PIN enrolled: unlock locally with security notice
            viewModel.onAuthenticated()
            onShowMessage("No screen lock enrolled on device — Vault opened locally")
            return
        }

        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.onAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onShowMessage(errString.toString())
                    }
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Private Vault")
            .setSubtitle("Verify with Biometric or device PIN")
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vault",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JellySurface(
                        shape = FrostRadii.Pill,
                        elevation = 6.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EnhancedEncryption,
                                contentDescription = "AES-256 encryption",
                                tint = colors.mint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "AES-256",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.mint
                            )
                        }
                    }

                    if (state.isUnlocked) {
                        JellyIconButton(
                            onClick = { viewModel.lockVault() },
                            contentDescription = "Lock vault",
                            size = 44.dp,
                            modifier = Modifier.testTag("vault_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (!state.isUnlocked) {
                // Locked Hero Card (matches vault.html)
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    JellySurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = FrostRadii.ExtraLarge,
                        elevation = 16.dp,
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.20f))
                                    .border(1.dp, colors.accent.copy(alpha = 0.42f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = colors.accent,
                                    modifier = Modifier.size(38.dp)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Private Vault Locked",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Sensitive documents, IDs, and private media stay encrypted inside your local Frost container.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                JellySurface(
                                    modifier = Modifier.weight(1f),
                                    shape = FrostRadii.ExtraLarge,
                                    elevation = 4.dp,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = FormatUtils.formatCount(state.protectedCount, "file", "files"),
                                            style = FrostMonoSmall,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = "Protected",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                                JellySurface(
                                    modifier = Modifier.weight(1f),
                                    shape = FrostRadii.ExtraLarge,
                                    elevation = 4.dp,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Biometric",
                                            style = FrostMonoSmall,
                                            color = colors.mint
                                        )
                                        Text(
                                            text = "PIN + Face",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                JellyButton(
                                    onClick = {
                                        viewModel.createVault { msg ->
                                            onShowMessage(msg)
                                            promptBiometricUnlock()
                                        }
                                    },
                                    style = JellyButtonStyle.Mint,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("vault_create_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddModerator,
                                        contentDescription = null,
                                        tint = colors.onMint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Create vault",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onMint,
                                        maxLines = 1
                                    )
                                }

                                JellyButton(
                                    onClick = { promptBiometricUnlock() },
                                    style = JellyButtonStyle.Accent,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("vault_unlock_button")
                                ) {
                                    val activeContent = if (colors.isDark) colors.onAccent else Color.White
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = activeContent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Unlock",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = activeContent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Unlocked Vault Content
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = colors.mint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${FormatUtils.formatCount(state.entries.size, "encrypted file", "encrypted files")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }

                    JellyButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        style = JellyButtonStyle.Accent,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("vault_add_file_button")
                    ) {
                        val activeContent = if (colors.isDark) colors.onAccent else Color.White
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = activeContent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add files",
                            style = MaterialTheme.typography.labelLarge,
                            color = activeContent
                        )
                    }
                }

                if (state.isBusy) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }

                if (state.entries.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        JellySurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = FrostRadii.ExtraLarge,
                            contentPadding = PaddingValues(28.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EnhancedEncryption,
                                    contentDescription = null,
                                    tint = colors.mint,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Your vault is empty",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "Tap Add files to encrypt photos, PDFs, or sensitive documents with AES-256-GCM.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.entries, key = { it.id }) { entry ->
                            VaultFileRow(
                                entry = entry,
                                onOpen = {
                                    viewModel.openEntry(
                                        entry = entry,
                                        onDecrypted = onOpenDecryptedFile,
                                        onError = onShowMessage
                                    )
                                },
                                onExport = { viewModel.exportEntry(entry, onShowMessage) },
                                onDelete = { deleteTarget = entry }
                            )
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        JellyDialog(
            title = "Delete from Vault?",
            highlightedLead = target.originalName,
            bodyText = "(${FormatUtils.formatSize(target.sizeBytes)}) will be permanently erased from your encrypted vault. This cannot be undone.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                viewModel.deleteEntry(target, onShowMessage)
            }
        )
    }
}

@Composable
private fun VaultFileRow(
    entry: VaultFileEntry,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalFrostColors.current
    JellySurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FrostRadii.Pill)
            .jellyClick(onClick = onOpen),
        shape = FrostRadii.Pill,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.mint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.InsertDriveFile,
                    contentDescription = null,
                    tint = colors.mint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.originalName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FormatUtils.formatSize(entry.sizeBytes)} · ${FormatUtils.formatTimestamp(entry.addedMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
            JellyIconButton(
                onClick = onExport,
                contentDescription = "Export ${entry.originalName} to Downloads",
                size = 40.dp
            ) {
                Icon(Icons.Rounded.Download, null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
            }
            JellyIconButton(
                onClick = onDelete,
                contentDescription = "Delete ${entry.originalName}",
                size = 40.dp,
                accent = true
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    null,
                    tint = if (colors.isDark) colors.onAccent else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

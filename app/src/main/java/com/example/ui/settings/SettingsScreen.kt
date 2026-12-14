package com.example.ui.settings

import android.Manifest
import android.os.Build
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.JellyAccentSurface
import com.example.ui.components.JellyButton
import com.example.ui.components.JellyButtonStyle
import com.example.ui.components.JellyDialog
import com.example.ui.components.JellySurface
import com.example.ui.components.JellyToggle
import com.example.ui.components.jellyClick
import com.example.ui.theme.FrostAppearanceMode
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.FrostThemePreset
import com.example.ui.theme.LocalFrostColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.prefs
    val colors = LocalFrostColors.current

    var showResetDialog by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var pendingBackupFolders by remember { mutableStateOf(emptySet<String>()) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setAutoCleanWeekly(true)
        if (!granted) {
            onShowMessage("Auto-clean scheduled (enable notifications for weekly alerts)")
        } else {
            onShowMessage("Weekly auto-clean scan enabled")
        }
    }

    val createBackupZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null && pendingBackupFolders.isNotEmpty()) {
            viewModel.runBackupToUri(pendingBackupFolders, uri, onShowMessage)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            item(key = "settings_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.onSurface
                    )
                    JellySurface(
                        shape = FrostRadii.Pill,
                        elevation = 6.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = prefs.theme.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                    }
                }
            }

            // Appearance Mode Selector (Dark / Light / Auto)
            item(key = "appearance_mode") {
                val activeContent = if (colors.isDark) colors.onAccent else Color.White
                JellySurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FrostRadii.ExtraLarge,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onSurface
                            )
                            Text(
                                text = prefs.appearanceMode.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.accent
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FrostAppearanceMode.entries.forEach { mode ->
                                val selected = prefs.appearanceMode == mode
                                val icon = when (mode) {
                                    FrostAppearanceMode.DARK -> Icons.Rounded.DarkMode
                                    FrostAppearanceMode.LIGHT -> Icons.Rounded.LightMode
                                    FrostAppearanceMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                }
                                if (selected) {
                                    JellyAccentSurface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(FrostRadii.Pill)
                                            .jellyClick { viewModel.setAppearanceMode(mode) }
                                            .testTag("appearance_${mode.id}"),
                                        shape = FrostRadii.Pill,
                                        elevation = 6.dp,
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = mode.label,
                                                tint = activeContent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = activeContent
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(FrostRadii.Pill)
                                            .background(colors.surfaceHigh.copy(alpha = 0.65f))
                                            .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), FrostRadii.Pill)
                                            .jellyClick { viewModel.setAppearanceMode(mode) }
                                            .testTag("appearance_${mode.id}")
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = mode.label,
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7-Swatch Jelly Theme Picker
            item(key = "theme_picker") {
                JellySurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FrostRadii.ExtraLarge,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${prefs.theme.displayName} Jelly Theme",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onSurface
                            )
                            Text(
                                text = "7 presets",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FrostThemePreset.entries.forEach { preset ->
                                val isSelected = preset == prefs.theme
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("theme_swatch_${preset.id}")
                                            .clip(CircleShape)
                                            .then(
                                                if (isSelected) {
                                                    Modifier
                                                        .border(2.dp, colors.onSurface, CircleShape)
                                                        .padding(3.dp)
                                                } else {
                                                    Modifier.padding(2.dp)
                                                }
                                            )
                                            .shadow(
                                                elevation = if (isSelected) 10.dp else 4.dp,
                                                shape = CircleShape,
                                                spotColor = preset.accent.copy(alpha = 0.6f),
                                                ambientColor = preset.accent.copy(alpha = 0.6f)
                                            )
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(preset.accentLight, preset.accent, preset.accentDark)
                                                )
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                            .jellyClick {
                                                viewModel.selectTheme(preset)
                                            }
                                    )
                                    Text(
                                        text = preset.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Four Jelly Toggles
            item(key = "settings_toggles") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsTogglePill(
                        label = "Show hidden files",
                        icon = Icons.Rounded.Visibility,
                        checked = prefs.showHiddenFiles,
                        onCheckedChange = viewModel::setShowHidden,
                        testTag = "toggle_show_hidden"
                    )
                    SettingsTogglePill(
                        label = "Glass blur",
                        icon = Icons.Rounded.BlurOn,
                        checked = prefs.glassBlurEnabled,
                        onCheckedChange = viewModel::setGlassBlur,
                        testTag = "toggle_glass_blur"
                    )
                    SettingsTogglePill(
                        label = "Jelly haptics",
                        icon = Icons.Rounded.Vibration,
                        checked = prefs.hapticsEnabled,
                        onCheckedChange = viewModel::setHaptics,
                        testTag = "toggle_haptics"
                    )
                    SettingsTogglePill(
                        label = "Auto-clean weekly",
                        icon = Icons.Rounded.Schedule,
                        checked = prefs.autoCleanWeekly,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.setAutoCleanWeekly(enable)
                                onShowMessage(if (enable) "Weekly auto-clean scan enabled" else "Weekly auto-clean disabled")
                            }
                        },
                        testTag = "toggle_auto_clean"
                    )
                }
            }

            // Backup progress card if active
            if (state.isBackingUp) {
                item(key = "backup_progress") {
                    JellySurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = FrostRadii.ExtraLarge,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = colors.accent
                            )
                            Text(
                                text = state.backupStatus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Backup & Reset Action Buttons (matches settings.html)
            item(key = "data_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    JellyButton(
                        onClick = { showBackupSheet = true },
                        style = JellyButtonStyle.Accent,
                        enabled = !state.isBackingUp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_backup_button")
                    ) {
                        val activeContent = if (colors.isDark) colors.onAccent else Color.White
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = activeContent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Backup",
                            style = MaterialTheme.typography.labelLarge,
                            color = activeContent
                        )
                    }

                    JellyButton(
                        onClick = { showResetDialog = true },
                        style = JellyButtonStyle.Glass,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }

    // Backup Folder Selector Sheet -> SAF ZIP location picker
    if (showBackupSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val availableFolders = remember {
            listOf(
                "Downloads" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath,
                "Documents" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).absolutePath,
                "Pictures" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath,
                "Music" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC).absolutePath,
                "Videos" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).absolutePath
            )
        }
        var chosen by remember { mutableStateOf(viewModel.getDefaultBackupFolders()) }

        ModalBottomSheet(
            onDismissRequest = { showBackupSheet = false },
            sheetState = sheetState,
            containerColor = colors.surfaceLow,
            contentColor = colors.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Backup folders to ZIP",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                Text(
                    text = "Select folders to archive, then choose where to save the backup ZIP via Android storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )

                availableFolders.forEach { (label, path) ->
                    val checked = path in chosen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        JellyToggle(
                            checked = checked,
                            onCheckedChange = { on ->
                                chosen = if (on) chosen + path else chosen - path
                            },
                            contentDescription = "Include $label in backup"
                        )
                    }
                }

                JellyButton(
                    onClick = {
                        pendingBackupFolders = chosen
                        showBackupSheet = false
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        createBackupZipLauncher.launch("FrostFiles_Backup_$stamp.zip")
                    },
                    style = JellyButtonStyle.Accent,
                    enabled = chosen.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Choose backup location",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (colors.isDark) colors.onAccent else Color.White
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Reset Settings Only Confirmation Dialog
    if (showResetDialog) {
        JellyDialog(
            title = "Reset settings?",
            highlightedLead = "Theme and preferences",
            bodyText = "will return to Frost defaults. Your device files and Private Vault are never touched.",
            confirmLabel = "Reset",
            cancelLabel = "Cancel",
            icon = Icons.Rounded.RestartAlt,
            onDismiss = { showResetDialog = false },
            onConfirm = {
                showResetDialog = false
                viewModel.resetSettings {
                    onShowMessage("Frost Files settings restored to defaults")
                }
            }
        )
    }
}

@Composable
private fun SettingsTogglePill(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = LocalFrostColors.current
    JellySurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FrostRadii.Pill)
            .jellyClick { onCheckedChange(!checked) }
            .testTag(testTag),
        shape = FrostRadii.Pill,
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
            }
            JellyToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                contentDescription = label
            )
        }
    }
}

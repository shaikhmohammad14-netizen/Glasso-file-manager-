package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors

enum class FrostTab(
    val route: String,
    val label: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    FILES("files", "Files", Icons.Rounded.Folder, Icons.Outlined.Folder),
    CLEAN("clean", "Clean", Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh),
    VAULT("vault", "Vault", Icons.Rounded.Lock, Icons.Outlined.Lock),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

/**
 * Floating liquid jelly pill navigation bar anchored above system navigation bars.
 * Active tab expands into an accent jelly pill showing filled icon + label.
 */
@Composable
fun PillNavBar(
    currentTab: FrostTab,
    onSelectTab: (FrostTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        JellySurface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            shape = FrostRadii.Pill,
            useBlur = true,
            elevation = 14.dp,
            contentPadding = PaddingValues(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val itemModifier = Modifier
                        .testTag("nav_${tab.route}")
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )

                    if (selected) {
                        JellyAccentSurface(
                            modifier = itemModifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(FrostRadii.Pill)
                                .jellyClick { onSelectTab(tab) },
                            shape = FrostRadii.Pill,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val activeContent = if (colors.isDark) colors.onAccent else Color.White
                                Icon(
                                    imageVector = tab.filledIcon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(20.dp),
                                    tint = activeContent
                                )
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn() + expandHorizontally(),
                                    exit = fadeOut() + shrinkHorizontally()
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = activeContent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = itemModifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .jellyClick { onSelectTab(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.outlinedIcon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp),
                                tint = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Frosted pill search bar with optional whole-storage search toggle.
 */
@Composable
fun GlassSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search files, APKs, folders...",
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    searchAllStorage: Boolean? = null,
    onToggleSearchAll: (() -> Unit)? = null
) {
    val colors = LocalFrostColors.current

    JellySurface(
        modifier = modifier.fillMaxWidth(),
        shape = FrostRadii.Pill,
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .jellyClick { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (searchAllStorage != null && onToggleSearchAll != null) {
                val scopeLabel = if (searchAllStorage) "All" else "Folder"
                val activeContent = if (colors.isDark) colors.onAccent else Color.White
                if (searchAllStorage) {
                    JellyAccentSurface(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .jellyClick(onClick = onToggleSearchAll)
                            .testTag("search_scope_toggle"),
                        shape = FrostRadii.Pill,
                        elevation = 4.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = scopeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = activeContent
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .background(colors.surfaceHigh.copy(alpha = 0.72f))
                            .border(1.dp, colors.outlineVariant.copy(alpha = 0.6f), FrostRadii.Pill)
                            .jellyClick(onClick = onToggleSearchAll)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("search_scope_toggle")
                    ) {
                        Text(
                            text = scopeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

data class BreadcrumbSegment(
    val label: String,
    val path: String
)

@Composable
fun BreadcrumbBar(
    segments: List<BreadcrumbSegment>,
    onSegmentClick: (BreadcrumbSegment) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    val scrollState = rememberScrollState()

    LaunchedEffect(segments) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        segments.forEachIndexed { index, segment ->
            val isLast = index == segments.lastIndex
            val activeContent = if (colors.isDark) colors.onAccent else Color.White
            if (isLast) {
                JellyAccentSurface(
                    modifier = Modifier
                        .clip(FrostRadii.Pill)
                        .jellyClick { onSegmentClick(segment) },
                    shape = FrostRadii.Pill,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (index == 0) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = activeContent
                            )
                        }
                        Text(
                            text = segment.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = activeContent,
                            maxLines = 1
                        )
                    }
                }
            } else {
                JellySurface(
                    modifier = Modifier
                        .clip(FrostRadii.Pill)
                        .jellyClick { onSegmentClick(segment) },
                    shape = FrostRadii.Pill,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (index == 0) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = segment.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!isLast) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.outline
                )
            }
        }
    }
}

/**
 * Centered Liquid Jelly Glass confirmation dialog matching delete_dialog.html.
 */
@Composable
fun JellyDialog(
    title: String,
    highlightedLead: String? = null,
    bodyText: String,
    confirmLabel: String = "Delete",
    cancelLabel: String = "Cancel",
    icon: ImageVector = Icons.Rounded.DeleteForever,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalFrostColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            JellySurface(
                modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
                shape = FrostRadii.ExtraLarge,
                useBlur = true,
                elevation = 20.dp,
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.20f))
                            .border(1.dp, colors.accent.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = colors.accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = buildAnnotatedString {
                            if (!highlightedLead.isNullOrEmpty()) {
                                withStyle(
                                    SpanStyle(
                                        color = colors.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                ) {
                                    append(highlightedLead)
                                }
                                append(" ")
                            }
                            append(bodyText)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JellyButton(
                            onClick = onDismiss,
                            style = JellyButtonStyle.Glass,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dialog_cancel_button")
                        ) {
                            Text(
                                text = cancelLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                        }
                        JellyButton(
                            onClick = onConfirm,
                            style = JellyButtonStyle.Accent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dialog_confirm_button")
                        ) {
                            Text(
                                text = confirmLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (colors.isDark) colors.onAccent else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

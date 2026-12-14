package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors

/**
 * On-theme liquid jelly glass explainer shown before directing the user to
 * Android 11+ All Files Access settings or Android 8-10 runtime storage prompt.
 */
@Composable
fun StoragePermissionScreen(
    onGrantAccess: () -> Unit,
    onContinueLimited: () -> Unit
) {
    val colors = LocalFrostColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        JellySurface(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(),
            shape = FrostRadii.ExtraLarge,
            useBlur = true,
            elevation = 20.dp,
            contentPadding = PaddingValues(28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.20f))
                        .border(1.dp, colors.accent.copy(alpha = 0.42f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.permission_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.permission_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                JellyButton(
                    onClick = onGrantAccess,
                    style = JellyButtonStyle.Accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("permission_grant_button")
                ) {
                    Text(
                        text = stringResource(R.string.permission_cta),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (colors.isDark) colors.onAccent else Color.White
                    )
                }

                JellyButton(
                    onClick = onContinueLimited,
                    style = JellyButtonStyle.Glass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("permission_later_button")
                ) {
                    Text(
                        text = stringResource(R.string.permission_later),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface
                    )
                }
            }
        }
    }
}

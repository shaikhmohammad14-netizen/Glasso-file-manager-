package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.chrisbanes.haze.HazeState

@Immutable
data class FrostColors(
    val preset: FrostThemePreset,
    val accent: Color,
    val accentLight: Color,
    val accentDark: Color,
    val onAccent: Color,
    val base: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceHigh: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val glassBaseTint: Color,
    val glowTop: Color,
    val glowLeft: Color,
    val glowBottomRight: Color,
    val mint: Color,
    val onMint: Color,
    val error: Color,
    val cardGradient: List<Color>,
    val sdCardGradient: List<Color>,
    val cloudCardGradient: List<Color>
)

@Immutable
data class FrostUiConfig(
    val glassBlurEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val hazeState: HazeState = HazeState()
)

val LocalFrostColors = compositionLocalOf<FrostColors> {
    error("No FrostColors provided")
}

val LocalFrostConfig = compositionLocalOf { FrostUiConfig() }

@Composable
fun FrostTheme(
    preset: FrostThemePreset = FrostThemePreset.AMBER,
    glassBlurEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }

    val animDuration = if (reducedMotion) 0 else 400
    val animSpec = tween<Color>(durationMillis = animDuration)

    val accent by animateColorAsState(preset.accent, animSpec, label = "accent")
    val accentLight by animateColorAsState(preset.accentLight, animSpec, label = "accentLight")
    val accentDark by animateColorAsState(preset.accentDark, animSpec, label = "accentDark")
    val onAccent by animateColorAsState(preset.onAccent, animSpec, label = "onAccent")
    val base by animateColorAsState(preset.base, animSpec, label = "base")
    val surfaceLow by animateColorAsState(preset.surfaceLow, animSpec, label = "surfaceLow")
    val surfaceContainer by animateColorAsState(preset.surfaceContainer, animSpec, label = "surfaceContainer")
    val surfaceHigh by animateColorAsState(preset.surfaceHigh, animSpec, label = "surfaceHigh")
    val glassBaseTint by animateColorAsState(preset.glassBaseTint, animSpec, label = "glassTint")
    val glowTop by animateColorAsState(preset.glowTop, animSpec, label = "glowTop")
    val glowLeft by animateColorAsState(preset.glowLeft, animSpec, label = "glowLeft")
    val glowBottomRight by animateColorAsState(preset.glowBottomRight, animSpec, label = "glowBR")

    val cardGrad0 by animateColorAsState(preset.cardGradient[0], animSpec, label = "cg0")
    val cardGrad1 by animateColorAsState(preset.cardGradient[1], animSpec, label = "cg1")
    val cardGrad2 by animateColorAsState(preset.cardGradient[2], animSpec, label = "cg2")

    val hazeState = remember { HazeState() }

    val frostColors = FrostColors(
        preset = preset,
        accent = accent,
        accentLight = accentLight,
        accentDark = accentDark,
        onAccent = onAccent,
        base = base,
        surfaceLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceHigh = surfaceHigh,
        onSurface = OnSurfaceWhite,
        onSurfaceVariant = OnSurfaceVariantWarm,
        outline = OutlineWarm,
        outlineVariant = OutlineVariantWarm,
        glassBaseTint = glassBaseTint,
        glowTop = glowTop,
        glowLeft = glowLeft,
        glowBottomRight = glowBottomRight,
        mint = FrostMint,
        onMint = OnFrostMint,
        error = FrostError,
        cardGradient = listOf(cardGrad0, cardGrad1, cardGrad2),
        sdCardGradient = preset.sdCardGradient,
        cloudCardGradient = preset.cloudCardGradient
    )

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentDark,
        onPrimaryContainer = OnSurfaceWhite,
        secondary = FrostMint,
        onSecondary = OnFrostMint,
        background = base,
        onBackground = OnSurfaceWhite,
        surface = base,
        onSurface = OnSurfaceWhite,
        surfaceVariant = surfaceContainer,
        onSurfaceVariant = OnSurfaceVariantWarm,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceHigh,
        outline = OutlineWarm,
        outlineVariant = OutlineVariantWarm,
        error = FrostError,
        onError = OnFrostError
    )

    val uiConfig = remember(glassBlurEnabled, hapticsEnabled, reducedMotion, hazeState) {
        FrostUiConfig(
            glassBlurEnabled = glassBlurEnabled,
            hapticsEnabled = hapticsEnabled,
            reducedMotion = reducedMotion,
            hazeState = hazeState
        )
    }

    CompositionLocalProvider(
        LocalFrostColors provides frostColors,
        LocalFrostConfig provides uiConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FrostTypography,
            shapes = FrostShapes,
            content = content
        )
    }
}

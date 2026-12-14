package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
    val isDark: Boolean,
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
    val glassBorder: Color,
    val glassSheenTop: Color,
    val glassSheenMid: Color,
    val glassBottomShadow: Color,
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
    appearanceMode: FrostAppearanceMode = FrostAppearanceMode.DARK,
    glassBlurEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearanceMode) {
        FrostAppearanceMode.DARK -> true
        FrostAppearanceMode.LIGHT -> false
        FrostAppearanceMode.SYSTEM -> systemDark
    }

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

    val animDuration = if (reducedMotion) 0 else 320
    val animSpec = tween<Color>(durationMillis = animDuration)

    val accent by animateColorAsState(preset.accent, animSpec, label = "accent")
    val accentLight by animateColorAsState(preset.accentLight, animSpec, label = "accentLight")
    val accentDark by animateColorAsState(preset.accentDark, animSpec, label = "accentDark")
    val onAccent by animateColorAsState(preset.onAccent, animSpec, label = "onAccent")

    val base by animateColorAsState(if (isDark) preset.darkBase else preset.lightBase, animSpec, label = "base")
    val surfaceLow by animateColorAsState(if (isDark) preset.darkSurfaceLow else preset.lightSurfaceLow, animSpec, label = "surfaceLow")
    val surfaceContainer by animateColorAsState(if (isDark) preset.darkSurfaceContainer else preset.lightSurfaceContainer, animSpec, label = "surfaceContainer")
    val surfaceHigh by animateColorAsState(if (isDark) preset.darkSurfaceHigh else preset.lightSurfaceHigh, animSpec, label = "surfaceHigh")
    val glassBaseTint by animateColorAsState(if (isDark) preset.darkGlassTint else preset.lightGlassTint, animSpec, label = "glassTint")
    val glowTop by animateColorAsState(if (isDark) preset.darkGlowTop else preset.lightGlowTop, animSpec, label = "glowTop")
    val glowLeft by animateColorAsState(if (isDark) preset.darkGlowLeft else preset.lightGlowLeft, animSpec, label = "glowLeft")
    val glowBottomRight by animateColorAsState(if (isDark) preset.darkGlowBottomRight else preset.lightGlowBottomRight, animSpec, label = "glowBR")

    val onSurface by animateColorAsState(if (isDark) Color(0xFFFFFFFF) else Color(0xFF18120F), animSpec, label = "onSurface")
    val onSurfaceVariant by animateColorAsState(if (isDark) Color(0xFFDAD0CB) else Color(0xFF5D534D), animSpec, label = "onSurfaceVar")
    val outline by animateColorAsState(if (isDark) Color(0xFF9C928D) else Color(0xFF8C817A), animSpec, label = "outline")
    val outlineVariant by animateColorAsState(if (isDark) Color(0xFF4A413D) else Color(0xFFD8CFC8), animSpec, label = "outlineVar")

    val cardGrad0 by animateColorAsState(preset.cardGradient[0], animSpec, label = "cg0")
    val cardGrad1 by animateColorAsState(preset.cardGradient[1], animSpec, label = "cg1")
    val cardGrad2 by animateColorAsState(preset.cardGradient[2], animSpec, label = "cg2")

    val hazeState = remember { HazeState() }

    val frostColors = FrostColors(
        preset = preset,
        isDark = isDark,
        accent = accent,
        accentLight = accentLight,
        accentDark = accentDark,
        onAccent = onAccent,
        base = base,
        surfaceLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceHigh = surfaceHigh,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        glassBaseTint = glassBaseTint,
        glassBorder = if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.85f),
        glassSheenTop = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f),
        glassSheenMid = if (isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.25f),
        glassBottomShadow = if (isDark) Color.Black.copy(alpha = 0.18f) else Color(0xFF1A1410).copy(alpha = 0.06f),
        glowTop = glowTop,
        glowLeft = glowLeft,
        glowBottomRight = glowBottomRight,
        mint = if (isDark) FrostMint else Color(0xFF0FA874),
        onMint = OnFrostMint,
        error = FrostError,
        cardGradient = listOf(cardGrad0, cardGrad1, cardGrad2),
        sdCardGradient = preset.sdCardGradient,
        cloudCardGradient = preset.cloudCardGradient
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentDark,
            onPrimaryContainer = Color.White,
            secondary = FrostMint,
            onSecondary = OnFrostMint,
            background = base,
            onBackground = onSurface,
            surface = base,
            onSurface = onSurface,
            surfaceVariant = surfaceContainer,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            outline = outline,
            outlineVariant = outlineVariant,
            error = FrostError,
            onError = OnFrostError
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accentLight,
            onPrimaryContainer = onAccent,
            secondary = Color(0xFF0FA874),
            onSecondary = Color.White,
            background = base,
            onBackground = onSurface,
            surface = base,
            onSurface = onSurface,
            surfaceVariant = surfaceContainer,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            outline = outline,
            outlineVariant = outlineVariant,
            error = FrostError,
            onError = OnFrostError
        )
    }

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

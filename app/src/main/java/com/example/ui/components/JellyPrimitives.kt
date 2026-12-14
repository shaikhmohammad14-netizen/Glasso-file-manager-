package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FrostMint
import com.example.ui.theme.FrostMintDark
import com.example.ui.theme.FrostMintLight
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors
import com.example.ui.theme.LocalFrostConfig
import com.example.ui.theme.OnFrostMint
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

/**
 * Full-bleed adaptive Light/Dark background with cached ambient radial glows,
 * registered as Haze backdrop source for floating chrome overlays.
 */
@Composable
fun FrostAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalFrostColors.current
    val config = LocalFrostConfig.current

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = config.hazeState)
                .background(colors.base)
                .drawWithCache {
                    val alphaScale = if (colors.isDark) 0.36f else 0.55f
                    val topCenter = Offset(size.width * 0.28f, size.height * 0.04f)
                    val topRadius = size.width * 0.88f
                    val topBrush = Brush.radialGradient(
                        colors = listOf(colors.glowTop.copy(alpha = alphaScale), Color.Transparent),
                        center = topCenter,
                        radius = topRadius
                    )

                    val leftCenter = Offset(size.width * 0.04f, size.height * 0.45f)
                    val leftRadius = size.width * 0.72f
                    val leftBrush = Brush.radialGradient(
                        colors = listOf(colors.glowLeft.copy(alpha = alphaScale * 0.65f), Color.Transparent),
                        center = leftCenter,
                        radius = leftRadius
                    )

                    val brCenter = Offset(size.width * 0.94f, size.height * 0.88f)
                    val brRadius = size.width * 0.80f
                    val brBrush = Brush.radialGradient(
                        colors = listOf(colors.glowBottomRight.copy(alpha = alphaScale * 0.72f), Color.Transparent),
                        center = brCenter,
                        radius = brRadius
                    )

                    onDrawWithContent {
                        drawContent()
                        drawCircle(brush = topBrush, radius = topRadius, center = topCenter)
                        drawCircle(brush = leftBrush, radius = leftRadius, center = leftCenter)
                        drawCircle(brush = brBrush, radius = brRadius, center = brCenter)
                    }
                }
        )
        content()
    }
}

/**
 * Tactile spring squash-and-overshoot modifier with optional haptic feedback
 * and automatic prefers-reduced-motion compliance.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.jellyClick(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val config = LocalFrostConfig.current
    val colors = LocalFrostColors.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !config.reducedMotion) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.50f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "jellyScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .combinedClickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(
                color = if (colors.isDark) Color.White.copy(alpha = 0.22f) else colors.accent.copy(alpha = 0.18f)
            ),
            onClick = {
                if (config.hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            },
            onLongClick = onLongClick?.let { longAction ->
                {
                    if (config.hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                    longAction()
                }
            }
        )
}

/**
 * High-performance Liquid Jelly Glass surface adapted for both Dark & Light modes.
 *
 * Performance note: live Haze RenderEffect blur (`useBlur = true`) is reserved for floating
 * overlays (bottom nav bar, dialogs, selection toolbar) while scrolling list items default to
 * `useBlur = false` so LazyColumn & HorizontalPager stay locked at 60/120 Hz with zero frame drops.
 */
@Composable
fun JellySurface(
    modifier: Modifier = Modifier,
    shape: Shape = FrostRadii.ExtraLarge,
    selected: Boolean = false,
    useBlur: Boolean = false,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalFrostColors.current
    val config = LocalFrostConfig.current
    val blurActive = useBlur && config.glassBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseFill = when {
        selected -> colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.16f)
        blurActive -> colors.glassBaseTint.copy(alpha = if (colors.isDark) 0.42f else 0.72f)
        else -> if (colors.isDark) {
            colors.surfaceContainer.copy(alpha = 0.76f)
        } else {
            colors.surfaceLow.copy(alpha = 0.84f)
        }
    }

    val borderColor = when {
        selected -> colors.accent.copy(alpha = 0.78f)
        colors.isDark -> colors.glassBorder
        else -> colors.outlineVariant.copy(alpha = 0.70f)
    }

    val hazeModifier = if (blurActive) {
        Modifier.hazeChild(
            state = config.hazeState,
            style = HazeStyle(
                backgroundColor = colors.base,
                tints = listOf(HazeTint(baseFill)),
                blurRadius = 20.dp,
                noiseFactor = 0.015f
            )
        )
    } else {
        Modifier.background(baseFill)
    }

    val shadowMod = if (elevation > 0.dp) {
        val shadowTint = when {
            selected -> colors.accent.copy(alpha = 0.40f)
            colors.isDark -> Color.Black.copy(alpha = 0.50f)
            else -> Color(0xFF1A1410).copy(alpha = 0.14f)
        }
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = shadowTint,
            spotColor = shadowTint
        )
    } else {
        Modifier
    }

    val sheenTop = colors.glassSheenTop
    val sheenMid = colors.glassSheenMid
    val bottomShadow = colors.glassBottomShadow

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .then(hazeModifier)
            .drawWithCache {
                val fillBrush = Brush.verticalGradient(
                    0.0f to sheenTop,
                    0.46f to sheenMid,
                    1.0f to bottomShadow
                )
                val glossHeight = (size.height * 0.30f).coerceAtLeast(10.dp.toPx())
                val glossBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.55f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = glossHeight
                )
                val cornerPx = 22.dp.toPx()
                val insetPx = 1.dp.toPx()

                onDrawWithContent {
                    drawRect(brush = fillBrush)
                    drawContent()
                    drawRoundRect(
                        brush = glossBrush,
                        topLeft = Offset(insetPx, insetPx),
                        size = Size((size.width - insetPx * 2f).coerceAtLeast(0f), glossHeight),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                }
            }
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Accent liquid jelly pill/surface with active theme gradient, white sheen,
 * and diffused accent glow.
 */
@Composable
fun JellyAccentSurface(
    modifier: Modifier = Modifier,
    shape: Shape = FrostRadii.Pill,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalFrostColors.current
    val contentTint = if (colors.isDark) colors.onAccent else Color.White

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = colors.accent.copy(alpha = 0.42f),
                spotColor = colors.accent.copy(alpha = 0.42f)
            )
            .clip(shape)
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    0.0f to colors.accentLight,
                    0.55f to colors.accent,
                    1.0f to colors.accentDark
                )
                val glossH = (size.height * 0.38f).coerceAtLeast(8.dp.toPx())
                val glossBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                    startY = 0f,
                    endY = glossH
                )
                onDrawWithContent {
                    drawRect(bgBrush)
                    drawContent()
                    drawRect(glossBrush, size = Size(size.width, glossH))
                }
            }
            .border(1.dp, Color.White.copy(alpha = 0.36f), shape)
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides contentTint) {
            content()
        }
    }
}

/**
 * Mint positive liquid jelly surface (used consistently across themes for "Create vault").
 */
@Composable
fun JellyMintSurface(
    modifier: Modifier = Modifier,
    shape: Shape = FrostRadii.Pill,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = FrostMint.copy(alpha = 0.38f),
                spotColor = FrostMint.copy(alpha = 0.38f)
            )
            .clip(shape)
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    0.0f to FrostMintLight,
                    0.55f to FrostMint,
                    1.0f to FrostMintDark
                )
                val glossH = (size.height * 0.38f).coerceAtLeast(8.dp.toPx())
                val glossBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                    startY = 0f,
                    endY = glossH
                )
                onDrawWithContent {
                    drawRect(bgBrush)
                    drawContent()
                    drawRect(glossBrush, size = Size(size.width, glossH))
                }
            }
            .border(1.dp, Color.White.copy(alpha = 0.38f), shape)
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides OnFrostMint) {
            content()
        }
    }
}

enum class JellyButtonStyle { Accent, Glass, Mint }

@Composable
fun JellyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: JellyButtonStyle = JellyButtonStyle.Accent,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val alpha = if (enabled) 1f else 0.45f
    val clickMod = modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .graphicsLayer { this.alpha = alpha }
        .clip(FrostRadii.Pill)
        .jellyClick(enabled = enabled, onClick = onClick)

    val rowContent: @Composable BoxScope.() -> Unit = {
        Row(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }

    when (style) {
        JellyButtonStyle.Accent -> JellyAccentSurface(
            modifier = clickMod,
            shape = FrostRadii.Pill,
            contentPadding = contentPadding,
            content = rowContent
        )
        JellyButtonStyle.Mint -> JellyMintSurface(
            modifier = clickMod,
            shape = FrostRadii.Pill,
            contentPadding = contentPadding,
            content = rowContent
        )
        JellyButtonStyle.Glass -> JellySurface(
            modifier = clickMod,
            shape = FrostRadii.Pill,
            elevation = 4.dp,
            contentPadding = contentPadding,
            content = rowContent
        )
    }
}

@Composable
fun JellyIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    accent: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val baseMod = modifier
        .size(size)
        .semantics {
            this.contentDescription = contentDescription
            this.role = Role.Button
        }
        .clip(CircleShape)
        .jellyClick(onClick = onClick)

    if (accent) {
        JellyAccentSurface(
            modifier = baseMod,
            shape = CircleShape,
            elevation = 8.dp
        ) {
            Box(modifier = Modifier.align(Alignment.Center), content = content)
        }
    } else {
        JellySurface(
            modifier = baseMod,
            shape = CircleShape,
            elevation = 4.dp
        ) {
            Box(modifier = Modifier.align(Alignment.Center), content = content)
        }
    }
}

/**
 * Liquid jelly switch whose thumb slides with spring overshoot.
 */
@Composable
fun JellyToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalFrostColors.current
    val config = LocalFrostConfig.current

    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else if (colors.isDark) Color.White.copy(alpha = 0.14f) else colors.surfaceHigh,
        label = "toggleTrack"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = if (config.reducedMotion) {
            spring(dampingRatio = 1f, stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium)
        },
        label = "toggleThumb"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.role = Role.Switch
                this.stateDescription = if (checked) "On" else "Off"
            }
            .jellyClick(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(
                    if (checked) {
                        Brush.verticalGradient(listOf(colors.accentLight, colors.accent))
                    } else {
                        Brush.verticalGradient(listOf(trackColor, trackColor))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (checked) Color.White.copy(alpha = 0.36f) else colors.outlineVariant.copy(alpha = 0.6f),
                    shape = CircleShape
                )
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(22.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

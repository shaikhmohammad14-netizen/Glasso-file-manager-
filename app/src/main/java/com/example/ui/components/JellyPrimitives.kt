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
import androidx.compose.ui.draw.drawWithContent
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
 * Full-bleed dark tinted background with three soft ambient radial glows
 * matching the active Frost theme preset, registered as Haze blur source.
 */
@Composable
fun FrostAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalFrostColors.current
    val config = LocalFrostConfig.current

    Box(modifier = modifier.fillMaxSize()) {
        // Ambient glow canvas behind everything, registered as the Haze backdrop source
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = config.hazeState)
                .background(colors.base)
                .drawWithContent {
                    drawContent()
                    // Top center / top-left ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.glowTop.copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(size.width * 0.32f, size.height * 0.04f),
                            radius = size.width * 0.85f
                        ),
                        radius = size.width * 0.85f,
                        center = Offset(size.width * 0.32f, size.height * 0.04f)
                    )
                    // Mid-left warm glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.glowLeft.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(size.width * 0.05f, size.height * 0.44f),
                            radius = size.width * 0.72f
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width * 0.05f, size.height * 0.44f)
                    )
                    // Bottom-right secondary glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.glowBottomRight.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.86f),
                            radius = size.width * 0.80f
                        ),
                        radius = size.width * 0.80f,
                        center = Offset(size.width * 0.92f, size.height * 0.86f)
                    )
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
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !config.reducedMotion) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.45f,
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
            indication = ripple(color = Color.White.copy(alpha = 0.24f)),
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
 * Core Liquid Jelly Glass surface:
 * 1. Real Haze backdrop blur (~20dp) on API 31+ when glassBlurEnabled is on; translucent fallback on API 24-30
 * 2. Tinted translucent base + vertical gloss gradient (white 16% -> white 4% -> black 10%)
 * 3. Crisp 1dp top-lit specular border (white 20% or accent when selected)
 * 4. Top 30% rounded specular highlight sheen
 * 5. Inner bottom dark rim + soft outer shadow
 */
@Composable
fun JellySurface(
    modifier: Modifier = Modifier,
    shape: Shape = FrostRadii.ExtraLarge,
    selected: Boolean = false,
    useBlur: Boolean = true,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalFrostColors.current
    val config = LocalFrostConfig.current
    val blurActive = useBlur && config.glassBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseFill = if (selected) {
        colors.accent.copy(alpha = if (blurActive) 0.20f else 0.28f)
    } else {
        colors.glassBaseTint.copy(alpha = if (blurActive) 0.34f else 0.56f)
    }

    val borderColor = if (selected) {
        colors.accent.copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.20f)
    }

    val hazeModifier = if (blurActive) {
        Modifier.hazeChild(
            state = config.hazeState,
            style = HazeStyle(
                backgroundColor = colors.base,
                tints = listOf(HazeTint(baseFill)),
                blurRadius = 20.dp,
                noiseFactor = 0.02f
            )
        )
    } else {
        Modifier.background(baseFill)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (selected) colors.accent.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.65f),
                spotColor = if (selected) colors.accent.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.65f)
            )
            .clip(shape)
            .then(hazeModifier)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = if (selected) 0.20f else 0.16f),
                    0.48f to Color.White.copy(alpha = 0.04f),
                    1.0f to Color.Black.copy(alpha = 0.12f)
                )
            )
            .drawWithContent {
                drawContent()
                // Top 30% specular liquid highlight strip
                val glossHeight = (size.height * 0.32f).coerceAtLeast(10.dp.toPx())
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = glossHeight
                    ),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), glossHeight),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                )
                // Subtle bottom inner dark shadow rim
                val bottomRim = 6.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)),
                        startY = size.height - bottomRim,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, size.height - bottomRim),
                    size = Size(size.width, bottomRim)
                )
            }
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Accent liquid jelly pill/surface with active theme gradient, white sheen,
 * and diffused accent glow (used for active tab, primary CTAs, size badges).
 */
@Composable
fun JellyAccentSurface(
    modifier: Modifier = Modifier,
    shape: Shape = FrostRadii.Pill,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalFrostColors.current

    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = colors.accent.copy(alpha = 0.48f),
                spotColor = colors.accent.copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0.0f to colors.accentLight,
                    0.55f to colors.accent,
                    1.0f to colors.accentDark
                )
            )
            .drawWithContent {
                drawContent()
                val glossHeight = (size.height * 0.38f).coerceAtLeast(8.dp.toPx())
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                        startY = 0f,
                        endY = glossHeight
                    ),
                    size = Size(size.width, glossHeight)
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.36f), shape)
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onAccent) {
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
                elevation = 12.dp,
                shape = shape,
                ambientColor = FrostMint.copy(alpha = 0.42f),
                spotColor = FrostMint.copy(alpha = 0.42f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0.0f to FrostMintLight,
                    0.55f to FrostMint,
                    1.0f to FrostMintDark
                )
            )
            .drawWithContent {
                drawContent()
                val glossHeight = (size.height * 0.38f).coerceAtLeast(8.dp.toPx())
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                        startY = 0f,
                        endY = glossHeight
                    ),
                    size = Size(size.width, glossHeight)
                )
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
            shape = CircleShape
        ) {
            Box(modifier = Modifier.align(Alignment.Center), content = content)
        }
    } else {
        JellySurface(
            modifier = baseMod,
            shape = CircleShape,
            elevation = 8.dp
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
        targetValue = if (checked) colors.accent else Color.White.copy(alpha = 0.14f),
        label = "toggleTrack"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = if (config.reducedMotion) {
            spring(dampingRatio = 1f, stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)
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
                .shadow(
                    elevation = if (checked) 8.dp else 0.dp,
                    shape = CircleShape,
                    spotColor = colors.accent.copy(alpha = 0.5f),
                    ambientColor = colors.accent.copy(alpha = 0.5f)
                )
                .clip(CircleShape)
                .background(
                    if (checked) {
                        Brush.verticalGradient(listOf(colors.accentLight, colors.accent))
                    } else {
                        Brush.verticalGradient(listOf(trackColor, Color.Black.copy(alpha = 0.25f)))
                    }
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (checked) 0.36f else 0.18f),
                    shape = CircleShape
                )
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(22.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

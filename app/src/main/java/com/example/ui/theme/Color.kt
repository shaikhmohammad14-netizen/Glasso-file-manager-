package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class FrostAppearanceMode(val id: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "Auto");

    companion object {
        fun fromId(id: String?): FrostAppearanceMode =
            entries.firstOrNull { it.id == id } ?: DARK
    }
}

// Secondary positive mint (consistent across all 7 themes)
val FrostMint = Color(0xFF1FD69A)
val FrostMintLight = Color(0xFF52FEBC)
val FrostMintDark = Color(0xFF00A86F)
val OnFrostMint = Color(0xFF002114)
val FrostError = Color(0xFFE0423B)
val OnFrostError = Color(0xFFFFFFFF)

// Category donut chart colors
val CategoryAmber = Color(0xFFFF7A1A)
val CategoryGold = Color(0xFFF59E0B)
val CategoryMint = Color(0xFF1FD69A)
val CategoryOcean = Color(0xFF2CB8FF)
val CategoryLavender = Color(0xFFA78BFA)
val CategoryGraphite = Color(0xFF94A3B8)

enum class FrostThemePreset(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val accent: Color,
    val accentLight: Color,
    val accentDark: Color,
    val onAccent: Color,
    // Refined Dark mode tokens
    val darkBase: Color,
    val darkSurfaceLow: Color,
    val darkSurfaceContainer: Color,
    val darkSurfaceHigh: Color,
    val darkGlassTint: Color,
    val darkGlowTop: Color,
    val darkGlowLeft: Color,
    val darkGlowBottomRight: Color,
    // Refined Light mode tokens
    val lightBase: Color,
    val lightSurfaceLow: Color,
    val lightSurfaceContainer: Color,
    val lightSurfaceHigh: Color,
    val lightGlassTint: Color,
    val lightGlowTop: Color,
    val lightGlowLeft: Color,
    val lightGlowBottomRight: Color,
    // Storage card gradients
    val cardGradient: List<Color>,
    val sdCardGradient: List<Color>,
    val cloudCardGradient: List<Color>
) {
    AMBER(
        id = "amber",
        displayName = "Amber",
        shortLabel = "Amber",
        accent = Color(0xFFFF7A1A),
        accentLight = Color(0xFFFF9A4D),
        accentDark = Color(0xFFD95800),
        onAccent = Color(0xFF180E08),
        darkBase = Color(0xFF100C0A),
        darkSurfaceLow = Color(0xFF1C1613),
        darkSurfaceContainer = Color(0xFF261F1B),
        darkSurfaceHigh = Color(0xFF342B26),
        darkGlassTint = Color(0x3D4C3E36),
        darkGlowTop = Color(0x99FF7A1A),
        darkGlowLeft = Color(0x52FF8F3F),
        darkGlowBottomRight = Color(0x7A0D9488),
        lightBase = Color(0xFFFBF6F1),
        lightSurfaceLow = Color(0xFFFFFFFF),
        lightSurfaceContainer = Color(0xFFF4EAE2),
        lightSurfaceHigh = Color(0xFFE9DBD0),
        lightGlassTint = Color(0xD6FFFFFF),
        lightGlowTop = Color(0x55FF9447),
        lightGlowLeft = Color(0x38FFB870),
        lightGlowBottomRight = Color(0x362DD4BF),
        cardGradient = listOf(Color(0xFFFFD23F), Color(0xFFFF8A1F), Color(0xFFE8321E)),
        sdCardGradient = listOf(Color(0xFF9A3412), Color(0xFF7C2D12), Color(0xFF431407)),
        cloudCardGradient = listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFC2410C))
    ),
    MINT(
        id = "mint",
        displayName = "Mint",
        shortLabel = "Mint",
        accent = Color(0xFF1EDFA0),
        accentLight = Color(0xFF5BF5BF),
        accentDark = Color(0xFF00AA72),
        onAccent = Color(0xFF042016),
        darkBase = Color(0xFF081210),
        darkSurfaceLow = Color(0xFF10201C),
        darkSurfaceContainer = Color(0xFF172C27),
        darkSurfaceHigh = Color(0xFF213C36),
        darkGlassTint = Color(0x3D2E544A),
        darkGlowTop = Color(0x8C2EE6A6),
        darkGlowLeft = Color(0x472EE6A6),
        darkGlowBottomRight = Color(0x7A2563EB),
        lightBase = Color(0xFFF1FBF7),
        lightSurfaceLow = Color(0xFFFFFFFF),
        lightSurfaceContainer = Color(0xFFE2F5EE),
        lightSurfaceHigh = Color(0xFFCEEBE0),
        lightGlassTint = Color(0xD6FFFFFF),
        lightGlowTop = Color(0x4F2EE6A6),
        lightGlowLeft = Color(0x336EE7B7),
        lightGlowBottomRight = Color(0x3338BDF8),
        cardGradient = listOf(Color(0xFFB8F5E0), Color(0xFF2FC9A0), Color(0xFF0F6B6B)),
        sdCardGradient = listOf(Color(0xFF115E59), Color(0xFF134E4A), Color(0xFF042F2E)),
        cloudCardGradient = listOf(Color(0xFF99F6E4), Color(0xFF14B8A6), Color(0xFF0F766E))
    ),
    LAVENDER(
        id = "lavender",
        displayName = "Lavender",
        shortLabel = "Laven",
        accent = Color(0xFF9B7BFF),
        accentLight = Color(0xFFC4B5FD),
        accentDark = Color(0xFF6D28D9),
        onAccent = Color(0xFF130B24),
        darkBase = Color(0xFF0D0A17),
        darkSurfaceLow = Color(0xFF171326),
        darkSurfaceContainer = Color(0xFF211B35),
        darkSurfaceHigh = Color(0xFF2E2648),
        darkGlassTint = Color(0x3D493D6B),
        darkGlowTop = Color(0x94A78BFA),
        darkGlowLeft = Color(0x4DA78BFA),
        darkGlowBottomRight = Color(0x807E22CE),
        lightBase = Color(0xFFF6F3FE),
        lightSurfaceLow = Color(0xFFFFFFFF),
        lightSurfaceContainer = Color(0xFFEBE5FC),
        lightSurfaceHigh = Color(0xFFDDD4F7),
        lightGlassTint = Color(0xD6FFFFFF),
        lightGlowTop = Color(0x52A78BFA),
        lightGlowLeft = Color(0x38C4B5FD),
        lightGlowBottomRight = Color(0x36C084FC),
        cardGradient = listOf(Color(0xFFE0D4FF), Color(0xFF8D6DF5), Color(0xFF3D1F9E)),
        sdCardGradient = listOf(Color(0xFF5B21B6), Color(0xFF4C1D95), Color(0xFF2E1065)),
        cloudCardGradient = listOf(Color(0xFFDDD6FE), Color(0xFF8B5CF6), Color(0xFF5B21B6))
    ),
    ROSE(
        id = "rose",
        displayName = "Rose",
        shortLabel = "Rose",
        accent = Color(0xFFFF4D8D),
        accentLight = Color(0xFFFF80AD),
        accentDark = Color(0xFFC81E5D),
        onAccent = Color(0xFF1F0710),
        darkBase = Color(0xFF140A0E),
        darkSurfaceLow = Color(0xFF221218),
        darkSurfaceContainer = Color(0xFF2F1A22),
        darkSurfaceHigh = Color(0xFF3F232E),
        darkGlassTint = Color(0x3D633A4A),
        darkGlowTop = Color(0x94FF4D8D),
        darkGlowLeft = Color(0x47FF4D8D),
        darkGlowBottomRight = Color(0x80A21CAF),
        lightBase = Color(0xFFFFF3F7),
        lightSurfaceLow = Color(0xFFFFFFFF),
        lightSurfaceContainer = Color(0xFFFCE4EC),
        lightSurfaceHigh = Color(0xFFF7D0DE),
        lightGlassTint = Color(0xD6FFFFFF),
        lightGlowTop = Color(0x4FFF6B9D),
        lightGlowLeft = Color(0x33FDA4AF),
        lightGlowBottomRight = Color(0x33E879F9),
        cardGradient = listOf(Color(0xFFFFD1C9), Color(0xFFFF6B81), Color(0xFFB5174A)),
        sdCardGradient = listOf(Color(0xFF9D174D), Color(0xFF831843), Color(0xFF500724)),
        cloudCardGradient = listOf(Color(0xFFFBCFE8), Color(0xFFEC4899), Color(0xFF9D174D))
    ),
    OCEAN(
        id = "ocean",
        displayName = "Ocean",
        shortLabel = "Ocean",
        accent = Color(0xFF2CB8FF),
        accentLight = Color(0xFF6CD0FF),
        accentDark = Color(0xFF0284C7),
        onAccent = Color(0xFF051524),
        darkBase = Color(0xFF080F1C),
        darkSurfaceLow = Color(0xFF101B2E),
        darkSurfaceContainer = Color(0xFF182740),
        darkSurfaceHigh = Color(0xFF223656),
        darkGlassTint = Color(0x3D344E6E),
        darkGlowTop = Color(0x942CB8FF),
        darkGlowLeft = Color(0x472CB8FF),
        darkGlowBottomRight = Color(0x8C1E3A8A),
        lightBase = Color(0xFFF1F8FF),
        lightSurfaceLow = Color(0xFFFFFFFF),
        lightSurfaceContainer = Color(0xFFE1F0FE),
        lightSurfaceHigh = Color(0xFFCCE3FA),
        lightGlassTint = Color(0xD6FFFFFF),
        lightGlowTop = Color(0x4F38BDF8),
        lightGlowLeft = Color(0x367DD3FC),
        lightGlowBottomRight = Color(0x36818CF8),
        cardGradient = listOf(Color(0xFFA9E3FF), Color(0xFF2F9BFF), Color(0xFF1236A8)),
        sdCardGradient = listOf(Color(0xFF1E40AF), Color(0xFF1E3A8A), Color(0xFF172554)),
        cloudCardGradient = listOf(Color(0xFFBAE6FD), Color(0xFF0EA5E9), Color(0xFF0369A1))
    ),
    CRIMSON(
        id = "crimson",
        displayName = "Crimson",
        shortLabel = "Crims",
        accent = Color(0xFFFF3B5C),
        accentLight = Color(0xFFFF6E87),
        accentDark = Color(0xFFBE123C),
        onAccent = Color(0xFF1E060A),
        darkBase = Color(0xFF130809),
        darkSurfaceLow = Color(0xFF211011),
        darkSurfaceContainer = Color(0xFF2E1718),
        darkSurfaceHigh = Color(0xFF3E2022),
        darkGlassTint = Color(0x3D61373A),
        darkGlowTop = Color(0x8CFF3B5C),
        darkGlowLeft = Color(0x47FF3B5C),
        darkGlowBottomRight = Color(0x8C7F1D1D),
        lightBase = Color(0xFFFFF3F4),
        lightSurfaceLow = Color(0xFFFFFFFF),
        lightSurfaceContainer = Color(0xFFFCE4E6),
        lightSurfaceHigh = Color(0xFFF7CFD3),
        lightGlassTint = Color(0xD6FFFFFF),
        lightGlowTop = Color(0x4FFB7185),
        lightGlowLeft = Color(0x33FCA5A5),
        lightGlowBottomRight = Color(0x33FB923C),
        cardGradient = listOf(Color(0xFFFFB199), Color(0xFFEF3B36), Color(0xFF6E0F1A)),
        sdCardGradient = listOf(Color(0xFF991B1B), Color(0xFF7F1D1D), Color(0xFF450A0A)),
        cloudCardGradient = listOf(Color(0xFFFECACA), Color(0xFFEF4444), Color(0xFF991B1B))
    ),
    GRAPHITE(
        id = "graphite",
        displayName = "Graphite",
        shortLabel = "Graph",
        accent = Color(0xFF8B9BB0),
        accentLight = Color(0xFFC2CFDF),
        accentDark = Color(0xFF56657A),
        onAccent = Color(0xFF0C0E12),
        darkBase = Color(0xFF0C0D11),
        darkSurfaceLow = Color(0xFF16181F),
        darkSurfaceContainer = Color(0xFF20232D),
        darkSurfaceHigh = Color(0xFF2C313E),
        darkGlassTint = Color(0x3D495061),
        darkGlowTop = Color(0x6694A3B8),
        darkGlowLeft = Color(0x3894A3B8),
        darkGlowBottomRight = Color(0x73334155),
        lightBase = Color(0xFFF4F6F9),
        lightSurfaceLow = Color(0xFFFFFFFF),
        lightSurfaceContainer = Color(0xFFE7ECF2),
        lightSurfaceHigh = Color(0xFFD7DFE8),
        lightGlassTint = Color(0xDBFFFFFF),
        lightGlowTop = Color(0x4794A3B8),
        lightGlowLeft = Color(0x30CBD5E1),
        lightGlowBottomRight = Color(0x3064748B),
        cardGradient = listOf(Color(0xFFF2F3F7), Color(0xFF9AA0B3), Color(0xFF3B4054)),
        sdCardGradient = listOf(Color(0xFF475569), Color(0xFF334155), Color(0xFF1E293B)),
        cloudCardGradient = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF475569))
    );

    fun next(): FrostThemePreset {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    companion object {
        fun fromId(id: String?): FrostThemePreset =
            entries.firstOrNull { it.id == id } ?: AMBER
    }
}

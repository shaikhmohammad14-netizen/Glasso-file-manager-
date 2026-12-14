package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core surface & neutral tokens from Frost Files design system
val SurfaceAmber = Color(0xFF15100D)
val SurfaceContainerLow = Color(0xFF201A17)
val SurfaceContainer = Color(0xFF2A221E)
val SurfaceContainerHigh = Color(0xFF352F2C)
val OnSurfaceWhite = Color(0xFFFFFFFF)
val OnSurfaceVariantWarm = Color(0xFFCFC4BF)
val OutlineWarm = Color(0xFF988F8A)
val OutlineVariantWarm = Color(0xFF4D4541)
val FrostError = Color(0xFFE0423B)
val OnFrostError = Color(0xFF070707)

// Secondary positive mint (consistent across all 7 themes)
val FrostMint = Color(0xFF2EE6A6)
val FrostMintLight = Color(0xFF52FEBC)
val FrostMintDark = Color(0xFF00B87A)
val OnFrostMint = Color(0xFF002114)

// Category donut chart colors
val CategoryAmber = Color(0xFFFF7A1A)
val CategoryGold = Color(0xFFFBBF24)
val CategoryMint = Color(0xFF2EE6A6)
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
    val base: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceHigh: Color,
    val glassBaseTint: Color,
    val glowTop: Color,
    val glowLeft: Color,
    val glowBottomRight: Color,
    val cardGradient: List<Color>,
    val sdCardGradient: List<Color>,
    val cloudCardGradient: List<Color>
) {
    AMBER(
        id = "amber",
        displayName = "Amber",
        shortLabel = "Amber",
        accent = Color(0xFFFF7A1A),
        accentLight = Color(0xFFFF9447),
        accentDark = Color(0xFFD95B00),
        onAccent = Color(0xFF15100D),
        base = Color(0xFF15100D),
        surfaceLow = Color(0xFF201A17),
        surfaceContainer = Color(0xFF2A221E),
        surfaceHigh = Color(0xFF352F2C),
        glassBaseTint = Color(0x5C6E5C52),
        glowTop = Color(0x80FF7A1A),
        glowLeft = Color(0x47FF7A1A),
        glowBottomRight = Color(0x8C0D9488),
        cardGradient = listOf(Color(0xFFFFD23F), Color(0xFFFF8A1F), Color(0xFFE8321E)),
        sdCardGradient = listOf(Color(0xFF9A3412), Color(0xFF7C2D12), Color(0xFF431407)),
        cloudCardGradient = listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFC2410C))
    ),
    MINT(
        id = "mint",
        displayName = "Mint",
        shortLabel = "Mint",
        accent = Color(0xFF2EE6A6),
        accentLight = Color(0xFF5BF5BF),
        accentDark = Color(0xFF00B87A),
        onAccent = Color(0xFF042016),
        base = Color(0xFF0B1513),
        surfaceLow = Color(0xFF12211E),
        surfaceContainer = Color(0xFF192C28),
        surfaceHigh = Color(0xFF233A35),
        glassBaseTint = Color(0x5C3F6B60),
        glowTop = Color(0x732EE6A6),
        glowLeft = Color(0x402EE6A6),
        glowBottomRight = Color(0x8C1D4ED8),
        cardGradient = listOf(Color(0xFFB8F5E0), Color(0xFF2FC9A0), Color(0xFF0F6B6B)),
        sdCardGradient = listOf(Color(0xFF115E59), Color(0xFF134E4A), Color(0xFF042F2E)),
        cloudCardGradient = listOf(Color(0xFF99F6E4), Color(0xFF14B8A6), Color(0xFF0F766E))
    ),
    LAVENDER(
        id = "lavender",
        displayName = "Lavender",
        shortLabel = "Laven",
        accent = Color(0xFFA78BFA),
        accentLight = Color(0xFFC4B5FD),
        accentDark = Color(0xFF7C3AED),
        onAccent = Color(0xFF140D24),
        base = Color(0xFF110E1C),
        surfaceLow = Color(0xFF1A1629),
        surfaceContainer = Color(0xFF241E36),
        surfaceHigh = Color(0xFF302847),
        glassBaseTint = Color(0x5C5B4E7A),
        glowTop = Color(0x80A78BFA),
        glowLeft = Color(0x47A78BFA),
        glowBottomRight = Color(0x8C7E22CE),
        cardGradient = listOf(Color(0xFFE0D4FF), Color(0xFF8D6DF5), Color(0xFF3D1F9E)),
        sdCardGradient = listOf(Color(0xFF5B21B6), Color(0xFF4C1D95), Color(0xFF2E1065)),
        cloudCardGradient = listOf(Color(0xFFDDD6FE), Color(0xFF8B5CF6), Color(0xFF5B21B6))
    ),
    ROSE(
        id = "rose",
        displayName = "Rose",
        shortLabel = "Rose",
        accent = Color(0xFFFF4D8D),
        accentLight = Color(0xFFFF7AA9),
        accentDark = Color(0xFFC81E5D),
        onAccent = Color(0xFF1E0810),
        base = Color(0xFF1A0E12),
        surfaceLow = Color(0xFF26151B),
        surfaceContainer = Color(0xFF331D25),
        surfaceHigh = Color(0xFF422731),
        glassBaseTint = Color(0x5C7A4D5E),
        glowTop = Color(0x80FF4D8D),
        glowLeft = Color(0x40FF4D8D),
        glowBottomRight = Color(0x8CA21CAF),
        cardGradient = listOf(Color(0xFFFFD1C9), Color(0xFFFF6B81), Color(0xFFB5174A)),
        sdCardGradient = listOf(Color(0xFF9D174D), Color(0xFF831843), Color(0xFF500724)),
        cloudCardGradient = listOf(Color(0xFFFBCFE8), Color(0xFFEC4899), Color(0xFF9D174D))
    ),
    OCEAN(
        id = "ocean",
        displayName = "Ocean",
        shortLabel = "Ocean",
        accent = Color(0xFF2CB8FF),
        accentLight = Color(0xFF66CEFF),
        accentDark = Color(0xFF0284C7),
        onAccent = Color(0xFF061626),
        base = Color(0xFF0B1220),
        surfaceLow = Color(0xFF121C30),
        surfaceContainer = Color(0xFF1A2740),
        surfaceHigh = Color(0xFF233452),
        glassBaseTint = Color(0x5C425E7D),
        glowTop = Color(0x802CB8FF),
        glowLeft = Color(0x402CB8FF),
        glowBottomRight = Color(0x991E3A8A),
        cardGradient = listOf(Color(0xFFA9E3FF), Color(0xFF2F9BFF), Color(0xFF1236A8)),
        sdCardGradient = listOf(Color(0xFF1E40AF), Color(0xFF1E3A8A), Color(0xFF172554)),
        cloudCardGradient = listOf(Color(0xFFBAE6FD), Color(0xFF0EA5E9), Color(0xFF0369A1))
    ),
    CRIMSON(
        id = "crimson",
        displayName = "Crimson",
        shortLabel = "Crims",
        accent = Color(0xFFFF3B5C),
        accentLight = Color(0xFFFF6B84),
        accentDark = Color(0xFFBE123C),
        onAccent = Color(0xFF1D070B),
        base = Color(0xFF170B0B),
        surfaceLow = Color(0xFF241212),
        surfaceContainer = Color(0xFF301A1A),
        surfaceHigh = Color(0xFF402323),
        glassBaseTint = Color(0x5C784747),
        glowTop = Color(0x73FF3B5C),
        glowLeft = Color(0x40FF3B5C),
        glowBottomRight = Color(0x997F1D1D),
        cardGradient = listOf(Color(0xFFFFB199), Color(0xFFEF3B36), Color(0xFF6E0F1A)),
        sdCardGradient = listOf(Color(0xFF991B1B), Color(0xFF7F1D1D), Color(0xFF450A0A)),
        cloudCardGradient = listOf(Color(0xFFFECACA), Color(0xFFEF4444), Color(0xFF991B1B))
    ),
    GRAPHITE(
        id = "graphite",
        displayName = "Graphite",
        shortLabel = "Graph",
        accent = Color(0xFF94A3B8),
        accentLight = Color(0xFFCBD5E1),
        accentDark = Color(0xFF64748B),
        onAccent = Color(0xFF0E0F13),
        base = Color(0xFF0E0F13),
        surfaceLow = Color(0xFF181A20),
        surfaceContainer = Color(0xFF22252E),
        surfaceHigh = Color(0xFF2E323E),
        glassBaseTint = Color(0x5C5A6070),
        glowTop = Color(0x4D94A3B8),
        glowLeft = Color(0x2E94A3B8),
        glowBottomRight = Color(0x80334155),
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

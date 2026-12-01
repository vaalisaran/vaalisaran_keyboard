package com.neonglass.keyboard.themes

/**
 * Core Neon Glassmorphism color tokens specified by the design system.
 */
object NeonPalette {
    const val DEEP_NAVY: Long = 0xFF05051FL
    const val DARK_BLUE: Long = 0xFF08112DL
    const val SECONDARY_SURFACE: Long = 0xFF101044L
    const val DARK_GLASS: Long = 0xFF0B1635L

    const val NEON_BLUE: Long = 0xFF1677FFL
    const val NEON_CYAN: Long = 0xFF00D9FFL
    const val NEON_PURPLE: Long = 0xFF8B35FFL
    const val NEON_VIOLET: Long = 0xFFA855F7L
    const val NEON_PINK: Long = 0xFFFF35C8L
    const val NEON_GREEN: Long = 0xFF20E6A0L

    const val TEXT_PRIMARY: Long = 0xFFFFFFFFL
    const val TEXT_SECONDARY: Long = 0xFFB9C5E8L
    const val TEXT_MUTED: Long = 0xFF8494BCL
}

enum class KeyAppearanceStyle(val displayName: String) {
    GLASS("Glass"),
    GLOW("Neon Glow"),
    GRADIENT("Gradient"),
    OUTLINED("Outlined"),
    ROUNDED("Rounded"),
    SQUARE("Square"),
    SOLID("Solid"),
    FLAT_MINIMAL("Flat Minimal")
}

enum class BackgroundType(val displayName: String) {
    GRADIENT("Neon Gradient"),
    SOLID("Solid"),
    ABSTRACT_NEON_WAVE("Abstract Neon Wave"),
    ABSTRACT_CYBER_GRID("Abstract Cyber Grid"),
    CUSTOM_IMAGE("Custom Image")
}

enum class KeyFontStyle(val displayName: String) {
    MODERN_SANS("Modern Sans"),
    ROUNDED("Rounded"),
    MONO_TECH("Tech Mono"),
    BOLD_DISPLAY("Bold Display")
}

data class KeyboardTheme(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = true,
    val backgroundStartColor: Long = NeonPalette.DEEP_NAVY,
    val backgroundEndColor: Long = NeonPalette.DARK_BLUE,
    val surfaceColor: Long = NeonPalette.DARK_GLASS,
    val keyBackgroundColor: Long = NeonPalette.SECONDARY_SURFACE,
    val specialKeyBackgroundColor: Long = 0xFF131D4FL,
    val shiftKeyBackgroundColor: Long = 0xFF131D4FL,
    val enterKeyBackgroundColor: Long = NeonPalette.NEON_BLUE,
    val backspaceKeyBackgroundColor: Long = 0xFF131D4FL,
    val spacebarBackgroundColor: Long = NeonPalette.DARK_GLASS,
    val keyPressedColor: Long = 0xFF1E3270L,
    val keyTextColor: Long = NeonPalette.TEXT_PRIMARY,
    val numberKeyTextColor: Long = NeonPalette.TEXT_PRIMARY,
    val symbolKeyTextColor: Long = NeonPalette.TEXT_SECONDARY,
    val keySecondaryTextColor: Long = NeonPalette.TEXT_SECONDARY,
    val keyMutedTextColor: Long = NeonPalette.TEXT_MUTED,
    val suggestionBarBackgroundColor: Long = NeonPalette.DEEP_NAVY,
    val suggestionTextColor: Long = NeonPalette.TEXT_PRIMARY,
    val popupBackgroundColor: Long = 0xFF131D4FL,
    val keyBorderColor: Long = NeonPalette.NEON_BLUE,
    val accentColor: Long = NeonPalette.NEON_BLUE,
    val secondaryAccentColor: Long = NeonPalette.NEON_PURPLE,
    val shadowColor: Long = NeonPalette.NEON_CYAN,
    val keyGradientStartColor: Long = 0xFF131D4FL,
    val keyGradientEndColor: Long = 0xFF0B1635L,
    val keyTransparency: Float = 0.78f,
    val keyboardTransparency: Float = 0.92f,
    val glowIntensity: Float = 0.45f,
    val borderIntensity: Float = 0.65f,
    val keyBorderThicknessDp: Float = 1.0f,
    val keyShadowIntensity: Float = 0.35f,
    val blurIntensity: Float = 0.50f,
    val cornerRadiusDp: Float = 11f,
    val keyAppearanceStyle: KeyAppearanceStyle = KeyAppearanceStyle.GLASS,
    val backgroundType: BackgroundType = BackgroundType.GRADIENT,
    val customBackgroundUri: String? = null
)

object BuiltInThemes {
    val gboardDark = KeyboardTheme(
        id = "gboard_dark",
        name = "Classic Dark (Black & Grey)",
        accentColor = 0xFFE3E3E3L,
        secondaryAccentColor = 0xFFC4C7C5L,
        keyBorderColor = 0xFF2E2F33L,
        shadowColor = 0xFF000000L,
        enterKeyBackgroundColor = 0xFFE3E3E3L,
        backgroundStartColor = 0xFF121315L,
        backgroundEndColor = 0xFF121315L,
        surfaceColor = 0xFF121315L,
        keyBackgroundColor = 0xFF2E2F33L,
        specialKeyBackgroundColor = 0xFF222327L,
        shiftKeyBackgroundColor = 0xFF222327L,
        backspaceKeyBackgroundColor = 0xFF222327L,
        spacebarBackgroundColor = 0xFF2E2F33L,
        suggestionBarBackgroundColor = 0xFF121315L,
        popupBackgroundColor = 0xFF3C3E44L,
        keyPressedColor = 0xFF4A4C54L,
        keyTextColor = 0xFFE8E8EAL,
        numberKeyTextColor = 0xFFE8E8EAL,
        symbolKeyTextColor = 0xFFE8E8EAL,
        keySecondaryTextColor = 0xFFDADCE0L,
        keyMutedTextColor = 0xFF9AA0A6L,
        suggestionTextColor = 0xFFE8E8EAL,
        keyTransparency = 1.0f,
        keyboardTransparency = 1.0f,
        glowIntensity = 0.0f,
        borderIntensity = 0.0f,
        keyBorderThicknessDp = 0f,
        keyShadowIntensity = 0.20f,
        cornerRadiusDp = 7f,
        keyAppearanceStyle = KeyAppearanceStyle.SOLID,
        backgroundType = BackgroundType.SOLID
    )

    val cyberGlass = KeyboardTheme(
        id = "cyber_glass",
        name = "Cyber Cyan-Purple Glass",
        accentColor = NeonPalette.NEON_CYAN,
        secondaryAccentColor = NeonPalette.NEON_PURPLE,
        keyBorderColor = NeonPalette.NEON_CYAN,
        shadowColor = NeonPalette.NEON_PURPLE,
        enterKeyBackgroundColor = NeonPalette.NEON_PURPLE,
        backgroundStartColor = NeonPalette.DEEP_NAVY,
        backgroundEndColor = 0xFF120836L,
        keyBackgroundColor = NeonPalette.DARK_GLASS,
        specialKeyBackgroundColor = 0xFF151247L,
        shiftKeyBackgroundColor = 0xFF191654L,
        backspaceKeyBackgroundColor = 0xFF191654L,
        spacebarBackgroundColor = 0xFF0D1B3EL,
        suggestionBarBackgroundColor = 0xFF060824L,
        keyPressedColor = 0xFF281C6EL,
        keyGradientStartColor = 0xFF122354L,
        keyGradientEndColor = 0xFF160B38L,
        glowIntensity = 0.55f,
        keyAppearanceStyle = KeyAppearanceStyle.GLASS,
        backgroundType = BackgroundType.ABSTRACT_NEON_WAVE
    )

    val blueNeon = KeyboardTheme(
        id = "blue_neon",
        name = "Blue Neon",
        accentColor = NeonPalette.NEON_BLUE,
        secondaryAccentColor = NeonPalette.NEON_CYAN,
        keyBorderColor = NeonPalette.NEON_BLUE,
        enterKeyBackgroundColor = NeonPalette.NEON_BLUE,
        backgroundStartColor = NeonPalette.DEEP_NAVY,
        backgroundEndColor = NeonPalette.DARK_BLUE,
        keyBackgroundColor = NeonPalette.DARK_GLASS,
        specialKeyBackgroundColor = 0xFF112352L,
        keyPressedColor = 0xFF164799L,
        keyGradientStartColor = 0xFF112255L,
        keyGradientEndColor = 0xFF08112DL,
        keyAppearanceStyle = KeyAppearanceStyle.GLASS,
        backgroundType = BackgroundType.GRADIENT
    )

    val cyanNeon = KeyboardTheme(
        id = "cyan_neon",
        name = "Cyan Neon",
        accentColor = NeonPalette.NEON_CYAN,
        secondaryAccentColor = NeonPalette.NEON_BLUE,
        keyBorderColor = NeonPalette.NEON_CYAN,
        enterKeyBackgroundColor = NeonPalette.NEON_CYAN,
        backgroundStartColor = 0xFF040D22L,
        backgroundEndColor = 0xFF071A38L,
        keyBackgroundColor = 0xFF0A1E3DL,
        specialKeyBackgroundColor = 0xFF0D2B52L,
        keyPressedColor = 0xFF006B8FL,
        keyGradientStartColor = 0xFF0C264CL,
        keyGradientEndColor = 0xFF071630L,
        keyAppearanceStyle = KeyAppearanceStyle.GLOW,
        backgroundType = BackgroundType.ABSTRACT_NEON_WAVE
    )

    val purpleNeon = KeyboardTheme(
        id = "purple_neon",
        name = "Purple Neon",
        accentColor = NeonPalette.NEON_PURPLE,
        secondaryAccentColor = NeonPalette.NEON_VIOLET,
        keyBorderColor = NeonPalette.NEON_VIOLET,
        enterKeyBackgroundColor = NeonPalette.NEON_PURPLE,
        backgroundStartColor = 0xFF0B0524L,
        backgroundEndColor = 0xFF180A3DL,
        keyBackgroundColor = 0xFF150D38L,
        specialKeyBackgroundColor = 0xFF231357L,
        keyPressedColor = 0xFF551FA8L,
        keyGradientStartColor = 0xFF20124DL,
        keyGradientEndColor = 0xFF10082EL,
        keyAppearanceStyle = KeyAppearanceStyle.GRADIENT,
        backgroundType = BackgroundType.GRADIENT
    )

    val pinkNeon = KeyboardTheme(
        id = "pink_neon",
        name = "Pink Neon",
        accentColor = NeonPalette.NEON_PINK,
        secondaryAccentColor = NeonPalette.NEON_PURPLE,
        keyBorderColor = NeonPalette.NEON_PINK,
        enterKeyBackgroundColor = NeonPalette.NEON_PINK,
        backgroundStartColor = 0xFF120420L,
        backgroundEndColor = 0xFF240938L,
        keyBackgroundColor = 0xFF1C0C33L,
        specialKeyBackgroundColor = 0xFF2F124DL,
        keyPressedColor = 0xFF991B77L,
        keyGradientStartColor = 0xFF2B1045L,
        keyGradientEndColor = 0xFF140724L,
        keyAppearanceStyle = KeyAppearanceStyle.GLOW,
        backgroundType = BackgroundType.ABSTRACT_CYBER_GRID
    )

    val greenNeon = KeyboardTheme(
        id = "green_neon",
        name = "Green Neon",
        accentColor = NeonPalette.NEON_GREEN,
        secondaryAccentColor = NeonPalette.NEON_CYAN,
        keyBorderColor = NeonPalette.NEON_GREEN,
        enterKeyBackgroundColor = NeonPalette.NEON_GREEN,
        backgroundStartColor = 0xFF041418L,
        backgroundEndColor = 0xFF072429L,
        keyBackgroundColor = 0xFF0B2229L,
        specialKeyBackgroundColor = 0xFF11353DL,
        keyPressedColor = 0xFF107A56L,
        keyGradientStartColor = 0xFF0F2F36L,
        keyGradientEndColor = 0xFF06181DL,
        keyAppearanceStyle = KeyAppearanceStyle.OUTLINED,
        backgroundType = BackgroundType.GRADIENT
    )

    val amoledBlack = KeyboardTheme(
        id = "amoled_black",
        name = "AMOLED Black",
        accentColor = NeonPalette.NEON_CYAN,
        secondaryAccentColor = NeonPalette.NEON_PURPLE,
        keyBorderColor = 0xFF1F2937L,
        enterKeyBackgroundColor = NeonPalette.NEON_BLUE,
        backgroundStartColor = 0xFF000000L,
        backgroundEndColor = 0xFF000000L,
        surfaceColor = 0xFF050505L,
        keyBackgroundColor = 0xFF0C0D12L,
        specialKeyBackgroundColor = 0xFF14161FL,
        shiftKeyBackgroundColor = 0xFF14161FL,
        backspaceKeyBackgroundColor = 0xFF14161FL,
        spacebarBackgroundColor = 0xFF0E1017L,
        suggestionBarBackgroundColor = 0xFF000000L,
        keyPressedColor = 0xFF1F2433L,
        glowIntensity = 0.12f,
        borderIntensity = 0.45f,
        keyAppearanceStyle = KeyAppearanceStyle.ROUNDED,
        backgroundType = BackgroundType.SOLID
    )

    val lightGlass = KeyboardTheme(
        id = "light_glass",
        name = "Frost Light",
        accentColor = NeonPalette.NEON_BLUE,
        secondaryAccentColor = NeonPalette.NEON_PURPLE,
        keyBorderColor = 0xFFB8C7E0L,
        enterKeyBackgroundColor = NeonPalette.NEON_BLUE,
        backgroundStartColor = 0xFFEBF1FAL,
        backgroundEndColor = 0xFFDCE6F7L,
        surfaceColor = 0xFFF5F8FFL,
        keyBackgroundColor = 0xFFFFFFFFL,
        specialKeyBackgroundColor = 0xFFD4E0F5L,
        shiftKeyBackgroundColor = 0xFFD4E0F5L,
        backspaceKeyBackgroundColor = 0xFFD4E0F5L,
        spacebarBackgroundColor = 0xFFFFFFFFL,
        suggestionBarBackgroundColor = 0xFFE3ECFAL,
        popupBackgroundColor = 0xFFFFFFFFL,
        keyPressedColor = 0xFFB5CCF5L,
        keyTextColor = 0xFF0E172AL,
        numberKeyTextColor = 0xFF1E293BL,
        symbolKeyTextColor = 0xFF334155L,
        keySecondaryTextColor = 0xFF334155L,
        keyMutedTextColor = 0xFF64748BL,
        suggestionTextColor = 0xFF0E172AL,
        keyTransparency = 0.90f,
        keyboardTransparency = 0.96f,
        glowIntensity = 0.10f,
        borderIntensity = 0.65f,
        keyAppearanceStyle = KeyAppearanceStyle.ROUNDED,
        backgroundType = BackgroundType.GRADIENT
    )

    val transparentGlass = KeyboardTheme(
        id = "transparent_glass",
        name = "Transparent Frost",
        accentColor = NeonPalette.NEON_CYAN,
        secondaryAccentColor = NeonPalette.NEON_PURPLE,
        keyBorderColor = NeonPalette.NEON_CYAN,
        enterKeyBackgroundColor = NeonPalette.NEON_CYAN,
        backgroundStartColor = 0xFF050817L,
        backgroundEndColor = 0xFF091026L,
        keyBackgroundColor = 0xFF0F1B3DL,
        specialKeyBackgroundColor = 0xFF182957L,
        keyTransparency = 0.42f,
        keyboardTransparency = 0.55f,
        glowIntensity = 0.35f,
        borderIntensity = 0.75f,
        keyAppearanceStyle = KeyAppearanceStyle.OUTLINED,
        backgroundType = BackgroundType.SOLID
    )

    val minimalDark = KeyboardTheme(
        id = "minimal_dark",
        name = "Minimal Dark",
        accentColor = NeonPalette.NEON_CYAN,
        secondaryAccentColor = NeonPalette.TEXT_MUTED,
        keyBorderColor = 0xFF222A44L,
        enterKeyBackgroundColor = NeonPalette.NEON_CYAN,
        backgroundStartColor = 0xFF050712L,
        backgroundEndColor = 0xFF050712L,
        keyBackgroundColor = 0xFF0D1124L,
        specialKeyBackgroundColor = 0xFF141B36L,
        keyPressedColor = 0xFF1F2A52L,
        glowIntensity = 0.08f,
        borderIntensity = 0.25f,
        cornerRadiusDp = 8f,
        keyAppearanceStyle = KeyAppearanceStyle.FLAT_MINIMAL,
        backgroundType = BackgroundType.SOLID
    )

    val all: List<KeyboardTheme> = listOf(
        gboardDark,
        lightGlass
    )

    fun findById(id: String): KeyboardTheme =
        all.firstOrNull { it.id == id } ?: gboardDark
}

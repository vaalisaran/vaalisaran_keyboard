package com.neonglass.keyboard.settings

import com.neonglass.keyboard.privacy.PrivacyModeConfig
import com.neonglass.keyboard.themes.BuiltInThemes
import com.neonglass.keyboard.themes.KeyFontStyle
import com.neonglass.keyboard.themes.KeyboardTheme

enum class HapticStrength(val displayName: String, val durationMs: Long, val amplitude: Int) {
    OFF("Off", 0L, 0),
    LIGHT("Light", 10L, 65),
    MEDIUM("Medium", 18L, 140),
    STRONG("Strong", 28L, 220),
    CUSTOM("Custom", 14L, 110)
}

enum class SoundTheme(val displayName: String) {
    NEON_CLICK("Neon Click"),
    SOFT_GLASS("Soft Glass"),
    CYBER_TAP("Cyber Tap"),
    SYSTEM_DEFAULT("System Default")
}

enum class EnterKeyBehavior(val displayName: String) {
    CONTEXT_ACTION("Context Action (Send/Search/Next)"),
    ALWAYS_NEWLINE("Always Newline")
}

enum class KeyboardPosition(val displayName: String) {
    CENTER("Standard Full Width"),
    LEFT("One-Handed Left"),
    RIGHT("One-Handed Right"),
    FLOATING("Floating Compact"),
    SPLIT("Split (Tablet/Wide)")
}

enum class EnglishLayoutType(val displayName: String) {
    QWERTY("QWERTY"),
    QWERTZ("QWERTZ"),
    AZERTY("AZERTY")
}

enum class TamilInputMode(val displayName: String) {
    PHONETIC("Phonetic (Transliteration)"),
    NATIVE_TAMIL99("Native Tamil 99")
}

enum class ToolbarItemType(val displayName: String, val icon: String) {
    PRIVACY("Privacy Mode", "🛡"),
    EMOJI("Emoji & Kaomoji", "⊞"),
    CLIPBOARD("Clipboard", "📋"),
    CURSOR_TOOLS("Text & Cursor Tools", "↔"),
    VOICE("Voice Input", "🎤"),
    THEME("Theme Switch", "🎨"),
    LANGUAGE("Language Switch", "🌐"),
    SETTINGS("Settings", "⚙")
}

data class KeyboardSettings(
    // Onboarding
    val onboardingCompleted: Boolean = false,

    // Typing settings
    val autocorrectEnabled: Boolean = false,
    val suggestionsEnabled: Boolean = false,
    val nextWordPredictionEnabled: Boolean = false,
    val emojiSuggestionsEnabled: Boolean = false,
    val showSuggestionStrip: Boolean = false,
    val autoCapitalizationEnabled: Boolean = true,
    val autoPunctuationEnabled: Boolean = false,
    val autoSpacingAfterPunctuation: Boolean = false,
    val doubleSpacePeriodEnabled: Boolean = true,
    val smartQuotesEnabled: Boolean = true,
    val keyRepeatEnabled: Boolean = true,
    val longPressDelayMs: Int = 340,
    val backspaceRepeatSpeedMs: Int = 45,
    val gestureTypingEnabled: Boolean = true,
    val spacebarCursorControlEnabled: Boolean = true,
    val showNumberRow: Boolean = true,
    val showEmojiKey: Boolean = false,
    val showLanguageKey: Boolean = false,
    val showVoiceKey: Boolean = true,
    val showCommaKey: Boolean = true,
    val showPeriodKey: Boolean = true,
    val enterKeyBehavior: EnterKeyBehavior = EnterKeyBehavior.CONTEXT_ACTION,

    // Toolbar customization (5 evenly-spaced Gboard-style icons by default)
    val toolbarOrder: List<ToolbarItemType> = listOf(
        ToolbarItemType.EMOJI,
        ToolbarItemType.SETTINGS,
        ToolbarItemType.LANGUAGE,
        ToolbarItemType.THEME,
        ToolbarItemType.VOICE,
        ToolbarItemType.CLIPBOARD,
        ToolbarItemType.CURSOR_TOOLS,
        ToolbarItemType.PRIVACY
    ),
    val hiddenToolbarItems: Set<ToolbarItemType> = ToolbarItemType.entries.toSet(),

    // Appearance settings
    val activeThemeId: String = BuiltInThemes.gboardDark.id,
    val settingsLightTheme: Boolean = false,
    val keyboardHeightPercent: Int = 100, // 75..130
    val keyboardWidthPercent: Int = 100,  // 75..100
    val keySpacingDp: Float = 5.5f,
    val rowSpacingDp: Float = 9f,
    val bottomPaddingDp: Float = 8f,
    val topPaddingDp: Float = 8f,
    val keyFontStyle: KeyFontStyle = KeyFontStyle.MODERN_SANS,
    val keyLabelSizeSp: Float = 22f,
    val animationIntensity: Float = 0.8f,
    val reducedMotion: Boolean = false,
    val highContrastKeys: Boolean = false,
    val keyboardPosition: KeyboardPosition = KeyboardPosition.CENTER,

    // Sound & Haptics (sound OFF by default)
    val hapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.LIGHT,
    val vibrationDurationMs: Int = 12,
    val vibrationIntensity: Int = 90,
    val vibrateNormalKeys: Boolean = true,
    val vibrateSpacebar: Boolean = true,
    val vibrateBackspace: Boolean = true,
    val vibrateSpecialKeys: Boolean = true,
    val vibrateOnLongPress: Boolean = true,
    val vibrateOnKeyRelease: Boolean = false,
    val specialKeyHapticsDistinct: Boolean = true,

    val soundEnabled: Boolean = false,
    val quietMode: Boolean = false,
    val soundVolume: Float = 0.35f,
    val soundTheme: SoundTheme = SoundTheme.NEON_CLICK,
    val soundNormalKeys: Boolean = true,
    val soundSpacebar: Boolean = true,
    val soundBackspace: Boolean = true,
    val soundEnter: Boolean = true,

    // Language settings
    val englishEnabled: Boolean = true,
    val tamilEnabled: Boolean = false,
    val activeLanguageCode: String = "en",
    val englishLayout: EnglishLayoutType = EnglishLayoutType.QWERTY,
    val tamilInputMode: TamilInputMode = TamilInputMode.PHONETIC,
    val mixedTamilEnglishEnabled: Boolean = true,

    // Clipboard settings (OFF by default; single-item zero-history when enabled)
    val clipboardEnabled: Boolean = false,
    val clipboardConsentGiven: Boolean = false,
    val clipboardHistoryEnabled: Boolean = false,
    val clipboardMaxEntries: Int = 1,
    val clipboardExpirationMinutes: Int = 5,

    // Privacy & Security
    val privacyModeEnabled: Boolean = false,
    val suggestionsInSensitiveFields: Boolean = false,
    val autocorrectInSensitiveFields: Boolean = false,
    val personalizedLearningEnabled: Boolean = false,
    val disablePersonalDictInPrivacyMode: Boolean = true,
    val disableEmojiRecentsInPrivacyMode: Boolean = true
) {
    fun toPrivacyModeConfig(): PrivacyModeConfig = PrivacyModeConfig(
        privacyModeEnabled = privacyModeEnabled,
        allowSuggestionsInSensitiveFields = suggestionsInSensitiveFields,
        allowAutocorrectInSensitiveFields = autocorrectInSensitiveFields,
        disablePersonalDictionaryInPrivacyMode = disablePersonalDictInPrivacyMode,
        disableEmojiRecentsInPrivacyMode = disableEmojiRecentsInPrivacyMode,
        personalizedLearningEnabled = personalizedLearningEnabled
    )

    fun resolveTheme(customThemes: List<KeyboardTheme>): KeyboardTheme {
        return customThemes.firstOrNull { it.id == activeThemeId }
            ?: BuiltInThemes.findById(activeThemeId)
    }

    fun visibleToolbarItems(): List<ToolbarItemType> =
        toolbarOrder.filterNot { it in hiddenToolbarItems }
}

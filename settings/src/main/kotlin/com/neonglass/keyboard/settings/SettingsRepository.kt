package com.neonglass.keyboard.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.neonglass.keyboard.themes.BuiltInThemes
import com.neonglass.keyboard.themes.KeyFontStyle
import com.neonglass.keyboard.themes.KeyboardTheme
import com.neonglass.keyboard.themes.ThemeSerializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "neonglass_keyboard_settings"
)

/**
 * Reactive settings repository backed by Jetpack DataStore Preferences.
 * Also manages local custom themes (stored in app-private filesDir, never external storage).
 */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val customThemesDir = File(appContext.filesDir, "custom_themes").apply { mkdirs() }

    private val _settings = MutableStateFlow(KeyboardSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val _customThemes = MutableStateFlow<List<KeyboardTheme>>(emptyList())
    val customThemes: StateFlow<List<KeyboardTheme>> = _customThemes.asStateFlow()

    init {
        loadCustomThemes()
        scope.launch {
            appContext.settingsDataStore.edit { prefs ->
                if ((prefs[Keys.SCHEMA_VERSION] ?: 0) < CURRENT_SCHEMA_VERSION) {
                    prefs[Keys.ACTIVE_THEME_ID] = BuiltInThemes.gboardDark.id
                    prefs[Keys.AUTOCORRECT] = false
                    prefs[Keys.SUGGESTIONS] = false
                    prefs[Keys.NEXT_WORD] = false
                    prefs[Keys.EMOJI_SUGGESTIONS] = false
                    prefs[Keys.SUGGESTION_STRIP] = false
                    prefs[Keys.NUMBER_ROW] = true
                    prefs[Keys.EMOJI_KEY] = false
                    prefs[Keys.LANGUAGE_KEY] = false
                    prefs[Keys.KEY_SPACING] = 5.0f
                    prefs[Keys.ROW_SPACING] = 7.5f
                    prefs[Keys.LABEL_SIZE] = 22f
                    prefs[Keys.TOOLBAR_ORDER] = listOf(
                        ToolbarItemType.EMOJI,
                        ToolbarItemType.SETTINGS,
                        ToolbarItemType.LANGUAGE,
                        ToolbarItemType.THEME,
                        ToolbarItemType.VOICE,
                        ToolbarItemType.CLIPBOARD,
                        ToolbarItemType.CURSOR_TOOLS,
                        ToolbarItemType.PRIVACY
                    ).joinToString(",") { it.name }
                    prefs[Keys.HIDDEN_TOOLBAR] = ToolbarItemType.entries.joinToString(",") { it.name }
                    prefs[Keys.CLIPBOARD_HISTORY] = false
                    prefs[Keys.CLIPBOARD_MAX] = 1
                    prefs[Keys.TAMIL_ENABLED] = false
                    prefs[Keys.ACTIVE_LANGUAGE] = "en"
                    prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
                }
            }
            appContext.settingsDataStore.data
                .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
                .map { prefs -> mapPrefsToSettings(prefs) }
                .collect { mapped -> _settings.value = mapped }
        }
    }

    suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        appContext.settingsDataStore.edit { prefs ->
            writeSettingsToPrefs(prefs, next)
        }
    }

    fun updateAsync(transform: (KeyboardSettings) -> KeyboardSettings) {
        scope.launch { update(transform) }
    }

    suspend fun resetAllSettings() {
        val defaults = KeyboardSettings(onboardingCompleted = _settings.value.onboardingCompleted)
        _settings.value = defaults
        appContext.settingsDataStore.edit { prefs ->
            prefs.clear()
            writeSettingsToPrefs(prefs, defaults)
        }
    }

    suspend fun resetPrivacySettings() {
        update {
            it.copy(
                privacyModeEnabled = false,
                suggestionsInSensitiveFields = false,
                autocorrectInSensitiveFields = false,
                personalizedLearningEnabled = false,
                disablePersonalDictInPrivacyMode = true,
                disableEmojiRecentsInPrivacyMode = true,
                clipboardEnabled = false,
                clipboardHistoryEnabled = false
            )
        }
    }

    fun saveCustomTheme(theme: KeyboardTheme) {
        val cleanTheme = theme.copy(isBuiltIn = false)
        val file = File(customThemesDir, "${cleanTheme.id}.json")
        file.writeText(ThemeSerializer.exportToJson(cleanTheme))
        loadCustomThemes()
    }

    fun duplicateTheme(source: KeyboardTheme, newName: String): KeyboardTheme {
        val copy = source.copy(
            id = "custom_${System.currentTimeMillis()}",
            name = newName,
            isBuiltIn = false
        )
        saveCustomTheme(copy)
        return copy
    }

    fun deleteCustomTheme(themeId: String) {
        val file = File(customThemesDir, "$themeId.json")
        if (file.exists()) file.delete()
        loadCustomThemes()
        if (_settings.value.activeThemeId == themeId) {
            updateAsync { it.copy(activeThemeId = BuiltInThemes.blueNeon.id) }
        }
    }

    fun clearCustomThemes() {
        customThemesDir.listFiles()?.forEach { it.delete() }
        loadCustomThemes()
    }

    fun exportBackup(): String {
        val next = _settings.value
        return buildString {
            appendLine("# Vaalisaran Keyboard Local Backup")
            appendLine("activeThemeId=${next.activeThemeId}")
            appendLine("keyboardHeightPercent=${next.keyboardHeightPercent}")
            appendLine("keyboardWidthPercent=${next.keyboardWidthPercent}")
            appendLine("keyboardPosition=${next.keyboardPosition.name}")
            appendLine("englishLayout=${next.englishLayout.name}")
            appendLine("tamilInputMode=${next.tamilInputMode.name}")
            appendLine("autocorrectEnabled=${next.autocorrectEnabled}")
            appendLine("suggestionsEnabled=${next.suggestionsEnabled}")
            appendLine("hapticsEnabled=${next.hapticsEnabled}")
            appendLine("hapticStrength=${next.hapticStrength.name}")
            appendLine("soundEnabled=${next.soundEnabled}")
            appendLine("showNumberRow=${next.showNumberRow}")
            appendLine("settingsLightTheme=${next.settingsLightTheme}")
        }
    }

    suspend fun importBackup(raw: String): Boolean {
        return try {
            val map = raw.lineSequence()
                .map { it.trim() }
                .filter { it.contains("=") && !it.startsWith("#") }
                .associate {
                    val idx = it.indexOf("=")
                    it.substring(0, idx) to it.substring(idx + 1)
                }
            if (map.isEmpty()) return false
            update { s ->
                s.copy(
                    activeThemeId = map["activeThemeId"] ?: s.activeThemeId,
                    keyboardHeightPercent = map["keyboardHeightPercent"]?.toIntOrNull()?.coerceIn(75, 130) ?: s.keyboardHeightPercent,
                    keyboardWidthPercent = map["keyboardWidthPercent"]?.toIntOrNull()?.coerceIn(75, 100) ?: s.keyboardWidthPercent,
                    keyboardPosition = map["keyboardPosition"]?.let { runCatching { KeyboardPosition.valueOf(it) }.getOrNull() } ?: s.keyboardPosition,
                    englishLayout = map["englishLayout"]?.let { runCatching { EnglishLayoutType.valueOf(it) }.getOrNull() } ?: s.englishLayout,
                    tamilInputMode = map["tamilInputMode"]?.let { runCatching { TamilInputMode.valueOf(it) }.getOrNull() } ?: s.tamilInputMode,
                    autocorrectEnabled = map["autocorrectEnabled"]?.toBooleanStrictOrNull() ?: s.autocorrectEnabled,
                    suggestionsEnabled = map["suggestionsEnabled"]?.toBooleanStrictOrNull() ?: s.suggestionsEnabled,
                    hapticsEnabled = map["hapticsEnabled"]?.toBooleanStrictOrNull() ?: s.hapticsEnabled,
                    hapticStrength = map["hapticStrength"]?.let { runCatching { HapticStrength.valueOf(it) }.getOrNull() } ?: s.hapticStrength,
                    soundEnabled = map["soundEnabled"]?.toBooleanStrictOrNull() ?: s.soundEnabled,
                    showNumberRow = map["showNumberRow"]?.toBooleanStrictOrNull() ?: s.showNumberRow,
                    settingsLightTheme = map["settingsLightTheme"]?.toBooleanStrictOrNull() ?: s.settingsLightTheme
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun loadCustomThemes() {
        val loaded = customThemesDir.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                ThemeSerializer.importFromJson(file.readText())?.copy(
                    id = file.nameWithoutExtension,
                    isBuiltIn = false
                )
            }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
        _customThemes.value = loaded
    }

    private fun mapPrefsToSettings(prefs: Preferences): KeyboardSettings {
        return KeyboardSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            autocorrectEnabled = prefs[Keys.AUTOCORRECT] ?: false,
            suggestionsEnabled = prefs[Keys.SUGGESTIONS] ?: false,
            nextWordPredictionEnabled = prefs[Keys.NEXT_WORD] ?: false,
            emojiSuggestionsEnabled = prefs[Keys.EMOJI_SUGGESTIONS] ?: false,
            showSuggestionStrip = prefs[Keys.SUGGESTION_STRIP] ?: false,
            autoCapitalizationEnabled = prefs[Keys.AUTO_CAPS] ?: true,
            autoPunctuationEnabled = prefs[Keys.AUTO_PUNCT] ?: false,
            autoSpacingAfterPunctuation = prefs[Keys.AUTO_SPACING] ?: false,
            doubleSpacePeriodEnabled = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: true,
            smartQuotesEnabled = prefs[Keys.SMART_QUOTES] ?: true,
            keyRepeatEnabled = prefs[Keys.KEY_REPEAT] ?: true,
            longPressDelayMs = prefs[Keys.LONG_PRESS_DELAY] ?: 340,
            backspaceRepeatSpeedMs = prefs[Keys.BACKSPACE_SPEED] ?: 45,
            gestureTypingEnabled = prefs[Keys.GESTURE_TYPING] ?: true,
            spacebarCursorControlEnabled = prefs[Keys.SPACEBAR_CURSOR] ?: true,
            showNumberRow = prefs[Keys.NUMBER_ROW] ?: false,
            showEmojiKey = prefs[Keys.EMOJI_KEY] ?: true,
            showLanguageKey = prefs[Keys.LANGUAGE_KEY] ?: true,
            showVoiceKey = prefs[Keys.VOICE_KEY] ?: true,
            showCommaKey = prefs[Keys.COMMA_KEY] ?: true,
            showPeriodKey = prefs[Keys.PERIOD_KEY] ?: true,
            enterKeyBehavior = prefs[Keys.ENTER_BEHAVIOR]?.let {
                runCatching { EnterKeyBehavior.valueOf(it) }.getOrNull()
            } ?: EnterKeyBehavior.CONTEXT_ACTION,
            toolbarOrder = prefs[Keys.TOOLBAR_ORDER]?.split(",")
                ?.mapNotNull { runCatching { ToolbarItemType.valueOf(it) }.getOrNull() }
                ?.takeIf { it.size == ToolbarItemType.entries.size }
                ?: ToolbarItemType.entries,
            hiddenToolbarItems = prefs[Keys.HIDDEN_TOOLBAR]?.split(",")
                ?.mapNotNull { runCatching { ToolbarItemType.valueOf(it) }.getOrNull() }
                ?.toSet() ?: ToolbarItemType.entries.toSet(),
            activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: BuiltInThemes.gboardDark.id,
            settingsLightTheme = prefs[Keys.SETTINGS_LIGHT] ?: false,
            keyboardHeightPercent = prefs[Keys.HEIGHT_PERCENT] ?: 100,
            keyboardWidthPercent = prefs[Keys.WIDTH_PERCENT] ?: 100,
            keySpacingDp = prefs[Keys.KEY_SPACING] ?: 4.5f,
            rowSpacingDp = prefs[Keys.ROW_SPACING] ?: 6f,
            bottomPaddingDp = prefs[Keys.BOTTOM_PADDING] ?: 6f,
            topPaddingDp = prefs[Keys.TOP_PADDING] ?: 4f,
            keyFontStyle = prefs[Keys.FONT_STYLE]?.let {
                runCatching { KeyFontStyle.valueOf(it) }.getOrNull()
            } ?: KeyFontStyle.MODERN_SANS,
            keyLabelSizeSp = prefs[Keys.LABEL_SIZE] ?: 22f,
            animationIntensity = prefs[Keys.ANIMATION_INTENSITY] ?: 0.8f,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            highContrastKeys = prefs[Keys.HIGH_CONTRAST] ?: false,
            keyboardPosition = prefs[Keys.POSITION]?.let {
                runCatching { KeyboardPosition.valueOf(it) }.getOrNull()
            } ?: KeyboardPosition.CENTER,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hapticStrength = prefs[Keys.HAPTIC_STRENGTH]?.let {
                runCatching { HapticStrength.valueOf(it) }.getOrNull()
            } ?: HapticStrength.LIGHT,
            vibrationDurationMs = prefs[Keys.VIB_DURATION] ?: 12,
            vibrationIntensity = prefs[Keys.VIB_INTENSITY] ?: 90,
            vibrateNormalKeys = prefs[Keys.VIB_NORMAL] ?: true,
            vibrateSpacebar = prefs[Keys.VIB_SPACE] ?: true,
            vibrateBackspace = prefs[Keys.VIB_BACKSPACE] ?: true,
            vibrateSpecialKeys = prefs[Keys.VIB_SPECIAL] ?: true,
            vibrateOnLongPress = prefs[Keys.VIB_LONG_PRESS] ?: true,
            vibrateOnKeyRelease = prefs[Keys.VIB_RELEASE] ?: false,
            specialKeyHapticsDistinct = prefs[Keys.SPECIAL_HAPTICS] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            quietMode = prefs[Keys.QUIET_MODE] ?: false,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.35f,
            soundTheme = prefs[Keys.SOUND_THEME]?.let {
                runCatching { SoundTheme.valueOf(it) }.getOrNull()
            } ?: SoundTheme.NEON_CLICK,
            soundNormalKeys = prefs[Keys.SND_NORMAL] ?: true,
            soundSpacebar = prefs[Keys.SND_SPACE] ?: true,
            soundBackspace = prefs[Keys.SND_BACKSPACE] ?: true,
            soundEnter = prefs[Keys.SND_ENTER] ?: true,
            englishEnabled = prefs[Keys.ENGLISH_ENABLED] ?: true,
            tamilEnabled = prefs[Keys.TAMIL_ENABLED] ?: false,
            activeLanguageCode = prefs[Keys.ACTIVE_LANGUAGE] ?: "en",
            englishLayout = prefs[Keys.ENGLISH_LAYOUT]?.let {
                runCatching { EnglishLayoutType.valueOf(it) }.getOrNull()
            } ?: EnglishLayoutType.QWERTY,
            tamilInputMode = prefs[Keys.TAMIL_MODE]?.let {
                runCatching { TamilInputMode.valueOf(it) }.getOrNull()
            } ?: TamilInputMode.PHONETIC,
            mixedTamilEnglishEnabled = prefs[Keys.MIXED_TAMIL_EN] ?: true,
            clipboardEnabled = prefs[Keys.CLIPBOARD_ENABLED] ?: false,
            clipboardConsentGiven = prefs[Keys.CLIPBOARD_CONSENT] ?: false,
            clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_HISTORY] ?: false,
            clipboardMaxEntries = prefs[Keys.CLIPBOARD_MAX] ?: 20,
            clipboardExpirationMinutes = prefs[Keys.CLIPBOARD_EXPIRY] ?: 60,
            privacyModeEnabled = prefs[Keys.PRIVACY_MODE] ?: false,
            suggestionsInSensitiveFields = prefs[Keys.SENSITIVE_SUGGESTIONS] ?: false,
            autocorrectInSensitiveFields = prefs[Keys.SENSITIVE_AUTOCORRECT] ?: false,
            personalizedLearningEnabled = prefs[Keys.PERSONALIZED_LEARNING] ?: false,
            disablePersonalDictInPrivacyMode = prefs[Keys.DISABLE_DICT_PRIVACY] ?: true,
            disableEmojiRecentsInPrivacyMode = prefs[Keys.DISABLE_EMOJI_PRIVACY] ?: true
        )
    }

    private fun writeSettingsToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        s: KeyboardSettings
    ) {
        prefs[Keys.ONBOARDING_COMPLETED] = s.onboardingCompleted
        prefs[Keys.AUTOCORRECT] = s.autocorrectEnabled
        prefs[Keys.SUGGESTIONS] = s.suggestionsEnabled
        prefs[Keys.NEXT_WORD] = s.nextWordPredictionEnabled
        prefs[Keys.EMOJI_SUGGESTIONS] = s.emojiSuggestionsEnabled
        prefs[Keys.SUGGESTION_STRIP] = s.showSuggestionStrip
        prefs[Keys.AUTO_CAPS] = s.autoCapitalizationEnabled
        prefs[Keys.AUTO_PUNCT] = s.autoPunctuationEnabled
        prefs[Keys.AUTO_SPACING] = s.autoSpacingAfterPunctuation
        prefs[Keys.DOUBLE_SPACE_PERIOD] = s.doubleSpacePeriodEnabled
        prefs[Keys.SMART_QUOTES] = s.smartQuotesEnabled
        prefs[Keys.KEY_REPEAT] = s.keyRepeatEnabled
        prefs[Keys.LONG_PRESS_DELAY] = s.longPressDelayMs
        prefs[Keys.BACKSPACE_SPEED] = s.backspaceRepeatSpeedMs
        prefs[Keys.GESTURE_TYPING] = s.gestureTypingEnabled
        prefs[Keys.SPACEBAR_CURSOR] = s.spacebarCursorControlEnabled
        prefs[Keys.NUMBER_ROW] = s.showNumberRow
        prefs[Keys.EMOJI_KEY] = s.showEmojiKey
        prefs[Keys.LANGUAGE_KEY] = s.showLanguageKey
        prefs[Keys.VOICE_KEY] = s.showVoiceKey
        prefs[Keys.COMMA_KEY] = s.showCommaKey
        prefs[Keys.PERIOD_KEY] = s.showPeriodKey
        prefs[Keys.ENTER_BEHAVIOR] = s.enterKeyBehavior.name
        prefs[Keys.TOOLBAR_ORDER] = s.toolbarOrder.joinToString(",") { it.name }
        prefs[Keys.HIDDEN_TOOLBAR] = s.hiddenToolbarItems.joinToString(",") { it.name }
        prefs[Keys.ACTIVE_THEME_ID] = s.activeThemeId
        prefs[Keys.SETTINGS_LIGHT] = s.settingsLightTheme
        prefs[Keys.HEIGHT_PERCENT] = s.keyboardHeightPercent
        prefs[Keys.WIDTH_PERCENT] = s.keyboardWidthPercent
        prefs[Keys.KEY_SPACING] = s.keySpacingDp
        prefs[Keys.ROW_SPACING] = s.rowSpacingDp
        prefs[Keys.BOTTOM_PADDING] = s.bottomPaddingDp
        prefs[Keys.TOP_PADDING] = s.topPaddingDp
        prefs[Keys.FONT_STYLE] = s.keyFontStyle.name
        prefs[Keys.LABEL_SIZE] = s.keyLabelSizeSp
        prefs[Keys.ANIMATION_INTENSITY] = s.animationIntensity
        prefs[Keys.REDUCED_MOTION] = s.reducedMotion
        prefs[Keys.HIGH_CONTRAST] = s.highContrastKeys
        prefs[Keys.POSITION] = s.keyboardPosition.name
        prefs[Keys.HAPTICS_ENABLED] = s.hapticsEnabled
        prefs[Keys.HAPTIC_STRENGTH] = s.hapticStrength.name
        prefs[Keys.VIB_DURATION] = s.vibrationDurationMs
        prefs[Keys.VIB_INTENSITY] = s.vibrationIntensity
        prefs[Keys.VIB_NORMAL] = s.vibrateNormalKeys
        prefs[Keys.VIB_SPACE] = s.vibrateSpacebar
        prefs[Keys.VIB_BACKSPACE] = s.vibrateBackspace
        prefs[Keys.VIB_SPECIAL] = s.vibrateSpecialKeys
        prefs[Keys.VIB_LONG_PRESS] = s.vibrateOnLongPress
        prefs[Keys.VIB_RELEASE] = s.vibrateOnKeyRelease
        prefs[Keys.SPECIAL_HAPTICS] = s.specialKeyHapticsDistinct
        prefs[Keys.SOUND_ENABLED] = s.soundEnabled
        prefs[Keys.QUIET_MODE] = s.quietMode
        prefs[Keys.SOUND_VOLUME] = s.soundVolume
        prefs[Keys.SOUND_THEME] = s.soundTheme.name
        prefs[Keys.SND_NORMAL] = s.soundNormalKeys
        prefs[Keys.SND_SPACE] = s.soundSpacebar
        prefs[Keys.SND_BACKSPACE] = s.soundBackspace
        prefs[Keys.SND_ENTER] = s.soundEnter
        prefs[Keys.ENGLISH_ENABLED] = s.englishEnabled
        prefs[Keys.TAMIL_ENABLED] = s.tamilEnabled
        prefs[Keys.ACTIVE_LANGUAGE] = s.activeLanguageCode
        prefs[Keys.ENGLISH_LAYOUT] = s.englishLayout.name
        prefs[Keys.TAMIL_MODE] = s.tamilInputMode.name
        prefs[Keys.MIXED_TAMIL_EN] = s.mixedTamilEnglishEnabled
        prefs[Keys.CLIPBOARD_ENABLED] = s.clipboardEnabled
        prefs[Keys.CLIPBOARD_CONSENT] = s.clipboardConsentGiven
        prefs[Keys.CLIPBOARD_HISTORY] = s.clipboardHistoryEnabled
        prefs[Keys.CLIPBOARD_MAX] = s.clipboardMaxEntries
        prefs[Keys.CLIPBOARD_EXPIRY] = s.clipboardExpirationMinutes
        prefs[Keys.PRIVACY_MODE] = s.privacyModeEnabled
        prefs[Keys.SENSITIVE_SUGGESTIONS] = s.suggestionsInSensitiveFields
        prefs[Keys.SENSITIVE_AUTOCORRECT] = s.autocorrectInSensitiveFields
        prefs[Keys.PERSONALIZED_LEARNING] = s.personalizedLearningEnabled
        prefs[Keys.DISABLE_DICT_PRIVACY] = s.disablePersonalDictInPrivacyMode
        prefs[Keys.DISABLE_EMOJI_PRIVACY] = s.disableEmojiRecentsInPrivacyMode
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val AUTOCORRECT = booleanPreferencesKey("autocorrect")
        val SUGGESTIONS = booleanPreferencesKey("suggestions")
        val NEXT_WORD = booleanPreferencesKey("next_word")
        val EMOJI_SUGGESTIONS = booleanPreferencesKey("emoji_suggestions")
        val SUGGESTION_STRIP = booleanPreferencesKey("suggestion_strip")
        val AUTO_CAPS = booleanPreferencesKey("auto_caps")
        val AUTO_PUNCT = booleanPreferencesKey("auto_punct")
        val AUTO_SPACING = booleanPreferencesKey("auto_spacing")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val SMART_QUOTES = booleanPreferencesKey("smart_quotes")
        val KEY_REPEAT = booleanPreferencesKey("key_repeat")
        val LONG_PRESS_DELAY = intPreferencesKey("long_press_delay")
        val BACKSPACE_SPEED = intPreferencesKey("backspace_speed")
        val GESTURE_TYPING = booleanPreferencesKey("gesture_typing")
        val SPACEBAR_CURSOR = booleanPreferencesKey("spacebar_cursor")
        val NUMBER_ROW = booleanPreferencesKey("number_row")
        val EMOJI_KEY = booleanPreferencesKey("emoji_key")
        val LANGUAGE_KEY = booleanPreferencesKey("language_key")
        val VOICE_KEY = booleanPreferencesKey("voice_key")
        val COMMA_KEY = booleanPreferencesKey("comma_key")
        val PERIOD_KEY = booleanPreferencesKey("period_key")
        val ENTER_BEHAVIOR = stringPreferencesKey("enter_behavior")
        val TOOLBAR_ORDER = stringPreferencesKey("toolbar_order")
        val HIDDEN_TOOLBAR = stringPreferencesKey("hidden_toolbar")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val SETTINGS_LIGHT = booleanPreferencesKey("settings_light")
        val VIB_DURATION = intPreferencesKey("vib_duration")
        val VIB_INTENSITY = intPreferencesKey("vib_intensity")
        val VIB_NORMAL = booleanPreferencesKey("vib_normal")
        val VIB_SPACE = booleanPreferencesKey("vib_space")
        val VIB_BACKSPACE = booleanPreferencesKey("vib_backspace")
        val VIB_SPECIAL = booleanPreferencesKey("vib_special")
        val VIB_LONG_PRESS = booleanPreferencesKey("vib_long_press")
        val VIB_RELEASE = booleanPreferencesKey("vib_release")
        val QUIET_MODE = booleanPreferencesKey("quiet_mode")
        val SND_NORMAL = booleanPreferencesKey("snd_normal")
        val SND_SPACE = booleanPreferencesKey("snd_space")
        val SND_BACKSPACE = booleanPreferencesKey("snd_backspace")
        val SND_ENTER = booleanPreferencesKey("snd_enter")
        val HEIGHT_PERCENT = intPreferencesKey("height_percent")
        val WIDTH_PERCENT = intPreferencesKey("width_percent")
        val KEY_SPACING = floatPreferencesKey("key_spacing")
        val ROW_SPACING = floatPreferencesKey("row_spacing")
        val BOTTOM_PADDING = floatPreferencesKey("bottom_padding")
        val TOP_PADDING = floatPreferencesKey("top_padding")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val LABEL_SIZE = floatPreferencesKey("label_size")
        val ANIMATION_INTENSITY = floatPreferencesKey("animation_intensity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val POSITION = stringPreferencesKey("position")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")
        val SPECIAL_HAPTICS = booleanPreferencesKey("special_haptics")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val SOUND_THEME = stringPreferencesKey("sound_theme")
        val ENGLISH_ENABLED = booleanPreferencesKey("english_enabled")
        val TAMIL_ENABLED = booleanPreferencesKey("tamil_enabled")
        val ACTIVE_LANGUAGE = stringPreferencesKey("active_language")
        val ENGLISH_LAYOUT = stringPreferencesKey("english_layout")
        val TAMIL_MODE = stringPreferencesKey("tamil_mode")
        val MIXED_TAMIL_EN = booleanPreferencesKey("mixed_tamil_en")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val CLIPBOARD_CONSENT = booleanPreferencesKey("clipboard_consent")
        val CLIPBOARD_HISTORY = booleanPreferencesKey("clipboard_history")
        val CLIPBOARD_MAX = intPreferencesKey("clipboard_max")
        val CLIPBOARD_EXPIRY = intPreferencesKey("clipboard_expiry")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val SENSITIVE_SUGGESTIONS = booleanPreferencesKey("sensitive_suggestions")
        val SENSITIVE_AUTOCORRECT = booleanPreferencesKey("sensitive_autocorrect")
        val PERSONALIZED_LEARNING = booleanPreferencesKey("personalized_learning")
        val DISABLE_DICT_PRIVACY = booleanPreferencesKey("disable_dict_privacy")
        val DISABLE_EMOJI_PRIVACY = booleanPreferencesKey("disable_emoji_privacy")
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
    }

    companion object {
        private const val CURRENT_SCHEMA_VERSION = 10
    }
}


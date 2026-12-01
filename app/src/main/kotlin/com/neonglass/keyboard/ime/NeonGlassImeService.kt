package com.neonglass.keyboard.ime

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import com.neonglass.keyboard.MainActivity
import com.neonglass.keyboard.NeonGlassApp
import com.neonglass.keyboard.engine.AndroidInputTarget
import com.neonglass.keyboard.engine.InputTarget
import com.neonglass.keyboard.engine.ShiftState
import com.neonglass.keyboard.engine.TypingEngine
import com.neonglass.keyboard.language.LanguageEngine
import com.neonglass.keyboard.language.LanguageId
import com.neonglass.keyboard.layouts.KeySpec
import com.neonglass.keyboard.layouts.KeyType
import com.neonglass.keyboard.layouts.KeyboardLayoutProvider
import com.neonglass.keyboard.layouts.LayoutMode
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import com.neonglass.keyboard.privacy.FieldPrivacyProfile
import com.neonglass.keyboard.privacy.SensitiveFieldDetector
import com.neonglass.keyboard.settings.HapticStrength
import com.neonglass.keyboard.settings.SoundTheme
import com.neonglass.keyboard.settings.TamilInputMode
import com.neonglass.keyboard.themes.BuiltInThemes
import com.neonglass.keyboard.ui.ActivePanel
import com.neonglass.keyboard.ui.KeyboardUiListener
import com.neonglass.keyboard.ui.NeonGlassKeyboardContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Production Android InputMethodService for NeonGlass Keyboard.
 * Offline-only, zero network permissions, cursor-aware InputConnection handling,
 * and automatic sensitive/password field protection.
 */
class NeonGlassImeService : InputMethodService(), KeyboardUiListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val typingEngine = TypingEngine()
    private val languageEngine = LanguageEngine()

    private lateinit var app: NeonGlassApp
    private var container: NeonGlassKeyboardContainer? = null
    private var currentFieldProfile = FieldPrivacyProfile()
    private var currentLayoutMode = LayoutMode.ALPHABET
    private var audioManager: AudioManager? = null
    private var vibrator: Vibrator? = null

    override fun onCreate() {
        super.onCreate()
        app = application as NeonGlassApp
        typingEngine.setShortcutLookup { app.textShortcutRepository.findExpansion(it) }
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        serviceScope.launch {
            app.settingsRepository.settings.collectLatest { renderCurrentState() }
        }
        serviceScope.launch {
            app.settingsRepository.customThemes.collectLatest { renderCurrentState() }
        }
        serviceScope.launch {
            typingEngine.shiftState.collectLatest { renderCurrentState() }
        }
        serviceScope.launch {
            typingEngine.suggestions.collectLatest { renderCurrentState() }
        }
    }

    override fun onCreateInputView(): View {
        val view = NeonGlassKeyboardContainer(
            context = this,
            emojiRepo = app.emojiRepository,
            clipboardController = app.clipboardController
        )
        view.keyCanvas.listener = this

        view.toolbar.onSuggestionClick = { item ->
            val settings = app.settingsRepository.settings.value
            val privacy = resolvePrivacy()
            typingEngine.onSuggestionSelected(
                suggestion = item,
                target = currentTarget(),
                editorInfo = currentInputEditorInfo,
                settings = settings,
                privacy = privacy,
                personalWords = app.personalDictionaryRepository.words.value,
                isTamilPhonetic = isTamilPhoneticActive()
            )
        }
        view.toolbar.onDismissSuggestions = { typingEngine.dismissSuggestions() }
        view.toolbar.onTogglePrivacyMode = {
            app.settingsRepository.updateAsync { it.copy(privacyModeEnabled = !it.privacyModeEnabled) }
        }
        view.toolbar.onOpenEmoji = {
            if (!resolvePrivacy().isPasswordField) {
                val next = if (view.currentPanel() == ActivePanel.EMOJI) ActivePanel.KEYBOARD else ActivePanel.EMOJI
                view.showPanel(next)
            }
        }
        view.toolbar.onOpenClipboard = {
            val next = if (view.currentPanel() == ActivePanel.CLIPBOARD) ActivePanel.KEYBOARD else ActivePanel.CLIPBOARD
            view.showPanel(next)
            renderCurrentState()
        }
        view.toolbar.onOpenCursorControl = {
            val next = if (view.currentPanel() == ActivePanel.CURSOR_CONTROL) ActivePanel.KEYBOARD else ActivePanel.CURSOR_CONTROL
            view.showPanel(next)
        }
        view.toolbar.onCycleTheme = {
            val allThemes = BuiltInThemes.all + app.settingsRepository.customThemes.value
            val currentId = app.settingsRepository.settings.value.activeThemeId
            val idx = allThemes.indexOfFirst { it.id == currentId }
            val next = allThemes[(idx + 1).coerceAtLeast(0) % allThemes.size]
            app.settingsRepository.updateAsync { it.copy(activeThemeId = next.id) }
        }
        view.toolbar.onSwitchLanguage = {
            val settings = app.settingsRepository.settings.value
            val currentLang = LanguageId.fromCode(settings.activeLanguageCode)
            val nextLang = languageEngine.getNextLanguage(
                current = currentLang,
                englishEnabled = settings.englishEnabled,
                tamilEnabled = settings.tamilEnabled
            )
            app.settingsRepository.updateAsync { it.copy(activeLanguageCode = nextLang.code) }
            currentLayoutMode = resolveAlphabetLayoutMode(nextLang.code)
            renderCurrentState()
        }
        view.toolbar.onVoiceInput = {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val switched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                switchToNextInputMethod(false)
            } else {
                @Suppress("DEPRECATION")
                imm?.switchToNextInputMethod(window?.window?.attributes?.token, false) ?: false
            }
            if (!switched) {
                Toast.makeText(this, "No system voice input IME available", Toast.LENGTH_SHORT).show()
            }
        }
        view.toolbar.onOpenSettings = { openSettingsActivity() }

        view.emojiPanel.onEmojiSelected = { emoji ->
            typingEngine.commitDirectText(
                text = emoji,
                target = currentTarget(),
                settings = app.settingsRepository.settings.value,
                privacy = resolvePrivacy(),
                personalWords = app.personalDictionaryRepository.words.value
            )
            onKeyFeedback(KeyType.CHARACTER)
        }
        view.emojiPanel.onBackspace = { onBackspaceRepeat() }
        view.emojiPanel.onClose = { view.showPanel(ActivePanel.KEYBOARD) }

        view.clipboardPanel.onInsertText = { clipText ->
            typingEngine.commitDirectText(
                text = clipText,
                target = currentTarget(),
                settings = app.settingsRepository.settings.value,
                privacy = resolvePrivacy(),
                personalWords = app.personalDictionaryRepository.words.value
            )
            view.showPanel(ActivePanel.KEYBOARD)
        }
        view.clipboardPanel.onGrantConsent = {
            app.settingsRepository.updateAsync {
                it.copy(clipboardEnabled = true, clipboardConsentGiven = true, clipboardHistoryEnabled = true)
            }
        }
        view.clipboardPanel.onClose = { view.showPanel(ActivePanel.KEYBOARD) }

        view.cursorPanel.onMoveCursor = { delta -> typingEngine.moveCursor(currentTarget(), delta) }
        view.cursorPanel.onSendKeyCode = { code -> currentTarget()?.sendKeyEvent(code) }
        view.cursorPanel.onTextAction = { id -> typingEngine.performTextAction(currentTarget(), id) }
        view.cursorPanel.onClose = { view.showPanel(ActivePanel.KEYBOARD) }

        container = view
        renderCurrentState()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentFieldProfile = SensitiveFieldDetector.analyze(info)
        val settings = app.settingsRepository.settings.value
        val privacy = resolvePrivacy()

        currentLayoutMode = resolveInitialLayoutMode(info, privacy)
        container?.showPanel(ActivePanel.KEYBOARD)

        typingEngine.resetForNewEditor(
            target = currentTarget(),
            editorInfo = info,
            settings = settings,
            privacy = privacy
        )
        renderCurrentState()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onFinishInput() {
        super.onFinishInput()
        typingEngine.finishComposing(currentTarget())
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onKeyTap(key: KeySpec) {
        val settings = app.settingsRepository.settings.value
        val privacy = resolvePrivacy()
        val target = currentTarget()

        when (key.type) {
            KeyType.SHIFT -> {
                typingEngine.onShiftTap()
                renderCurrentState()
            }
            KeyType.BACKSPACE -> {
                typingEngine.onBackspace(
                    target = target,
                    editorInfo = currentInputEditorInfo,
                    settings = settings,
                    privacy = privacy,
                    personalWords = app.personalDictionaryRepository.words.value,
                    isTamilPhonetic = isTamilPhoneticActive()
                )
            }
            KeyType.SPACE -> {
                typingEngine.onSpace(
                    target = target,
                    editorInfo = currentInputEditorInfo,
                    settings = settings,
                    privacy = privacy,
                    personalWords = app.personalDictionaryRepository.words.value,
                    isTamilPhonetic = isTamilPhoneticActive()
                )
            }
            KeyType.ENTER -> {
                typingEngine.onEnter(
                    target = target,
                    editorInfo = currentInputEditorInfo,
                    settings = settings,
                    privacy = privacy,
                    personalWords = app.personalDictionaryRepository.words.value,
                    isTamilPhonetic = isTamilPhoneticActive()
                )
            }
            KeyType.MODE_NUMBER_SYMBOLS -> {
                typingEngine.finishComposing(target)
                currentLayoutMode = if (currentFieldProfile.isNumericPassword ||
                    ((currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_NUMBER
                ) {
                    LayoutMode.NUMERIC
                } else {
                    LayoutMode.SYMBOLS
                }
                renderCurrentState()
            }
            KeyType.MODE_SECONDARY_SYMBOLS -> {
                typingEngine.finishComposing(target)
                currentLayoutMode = LayoutMode.SECONDARY_SYMBOLS
                renderCurrentState()
            }
            KeyType.MODE_NUMERIC_PAD -> {
                typingEngine.finishComposing(target)
                currentLayoutMode = LayoutMode.NUMERIC
                renderCurrentState()
            }
            KeyType.MODE_ALPHABET -> {
                typingEngine.finishComposing(target)
                currentLayoutMode = resolveAlphabetLayoutMode()
                renderCurrentState()
            }
            KeyType.EMOJI -> {
                if (!privacy.isPasswordField) {
                    container?.showPanel(ActivePanel.EMOJI)
                    renderCurrentState()
                }
            }
            KeyType.LANGUAGE -> {
                typingEngine.finishComposing(target)
                val currentLang = LanguageId.fromCode(settings.activeLanguageCode)
                val nextLang = languageEngine.getNextLanguage(
                    current = currentLang,
                    englishEnabled = settings.englishEnabled,
                    tamilEnabled = settings.tamilEnabled
                )
                app.settingsRepository.updateAsync { it.copy(activeLanguageCode = nextLang.code) }
                currentLayoutMode = resolveAlphabetLayoutMode(nextLang.code)
                renderCurrentState()
            }
            KeyType.TAB -> {
                typingEngine.commitDirectText(
                    text = "\t",
                    target = target,
                    settings = settings,
                    privacy = privacy,
                    personalWords = app.personalDictionaryRepository.words.value
                )
            }
            KeyType.CHARACTER -> {
                val shifted = typingEngine.shiftState.value != ShiftState.OFF
                val out = key.resolvedOutput(shifted)
                typingEngine.onCharacterInput(
                    rawChar = out,
                    target = target,
                    editorInfo = currentInputEditorInfo,
                    settings = settings,
                    privacy = privacy,
                    personalWords = app.personalDictionaryRepository.words.value,
                    isTamilPhonetic = isTamilPhoneticActive()
                )
            }
        }
    }

    override fun onAlternateSelected(text: String) {
        when (text) {
            "⚙" -> {
                openSettingsActivity()
                return
            }
            "☺" -> {
                if (!resolvePrivacy().isPasswordField) {
                    container?.showPanel(ActivePanel.EMOJI)
                    renderCurrentState()
                }
                return
            }
            "📋" -> {
                if (!resolvePrivacy().isPasswordField) {
                    app.settingsRepository.updateAsync { it.copy(clipboardEnabled = true) }
                    container?.showPanel(ActivePanel.CLIPBOARD)
                    renderCurrentState()
                }
                return
            }
            "🌐" -> {
                val settings = app.settingsRepository.settings.value
                val currentLang = LanguageId.fromCode(settings.activeLanguageCode)
                val nextLang = languageEngine.getNextLanguage(
                    current = currentLang,
                    englishEnabled = settings.englishEnabled,
                    tamilEnabled = settings.tamilEnabled
                )
                app.settingsRepository.updateAsync { it.copy(activeLanguageCode = nextLang.code) }
                currentLayoutMode = resolveAlphabetLayoutMode(nextLang.code)
                renderCurrentState()
                return
            }
            "🎨" -> {
                val allThemes = BuiltInThemes.all + app.settingsRepository.customThemes.value
                val currentId = app.settingsRepository.settings.value.activeThemeId
                val idx = allThemes.indexOfFirst { it.id == currentId }
                val next = allThemes[(idx + 1).coerceAtLeast(0) % allThemes.size]
                app.settingsRepository.updateAsync { it.copy(activeThemeId = next.id) }
                return
            }
        }
        val shifted = typingEngine.shiftState.value != ShiftState.OFF
        val out = if (shifted && text.length == 1) text.uppercase() else text
        typingEngine.onCharacterInput(
            rawChar = out,
            target = currentTarget(),
            editorInfo = currentInputEditorInfo,
            settings = app.settingsRepository.settings.value,
            privacy = resolvePrivacy(),
            personalWords = app.personalDictionaryRepository.words.value,
            isTamilPhonetic = isTamilPhoneticActive()
        )
    }

    override fun onBackspaceRepeat() {
        typingEngine.onBackspace(
            target = currentTarget(),
            editorInfo = currentInputEditorInfo,
            settings = app.settingsRepository.settings.value,
            privacy = resolvePrivacy(),
            personalWords = app.personalDictionaryRepository.words.value,
            isTamilPhonetic = isTamilPhoneticActive()
        )
    }

    override fun onLongPressSpaceOrLanguage() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    override fun onLongPressCommaSettings() {
        openSettingsActivity()
    }

    private fun openSettingsActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_OPEN_TAB, 2)
        }
        // Start Activity while IME window is still active (before hiding), so Android 14/15
        // does not block it as a background activity launch.
        runCatching {
            startActivity(intent)
        }.onFailure {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                val pi = PendingIntent.getActivity(
                    this,
                    1001,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    options.toBundle()
                )
                runCatching { pi.send() }
            }
        }
        requestHideSelf(0)
    }

    override fun onSpacebarCursorMove(deltaSteps: Int) {
        typingEngine.moveCursor(currentTarget(), deltaSteps)
    }

    override fun onGlideWordDecoded(word: String) {
        val settings = app.settingsRepository.settings.value
        val privacy = resolvePrivacy()
        if (privacy.isPasswordField) return
        val formatted = if (typingEngine.shiftState.value != ShiftState.OFF) {
            word.replaceFirstChar { it.uppercase() }
        } else word
        typingEngine.commitDirectText(
            text = "$formatted ",
            target = currentTarget(),
            settings = settings,
            privacy = privacy,
            personalWords = app.personalDictionaryRepository.words.value
        )
        if (typingEngine.shiftState.value == ShiftState.SHIFTED) {
            typingEngine.setShiftState(ShiftState.OFF)
        }
    }

    override fun onKeyFeedback(keyType: KeyType, isRelease: Boolean, isLongPress: Boolean) {
        val settings = app.settingsRepository.settings.value
        val isSpecial = keyType != KeyType.CHARACTER && keyType != KeyType.SPACE

        // Haptics
        val systemHapticsEnabled = runCatching {
            Settings.System.getInt(contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1
        }.getOrDefault(true)

        val shouldVibrateForEvent = when {
            isRelease -> settings.vibrateOnKeyRelease
            isLongPress -> settings.vibrateOnLongPress
            else -> true
        }
        val shouldVibrateForKey = when (keyType) {
            KeyType.CHARACTER -> settings.vibrateNormalKeys
            KeyType.SPACE -> settings.vibrateSpacebar
            KeyType.BACKSPACE -> settings.vibrateBackspace
            else -> settings.vibrateSpecialKeys
        }

        if (settings.hapticsEnabled &&
            systemHapticsEnabled &&
            settings.hapticStrength != HapticStrength.OFF &&
            shouldVibrateForEvent &&
            shouldVibrateForKey
        ) {
            val baseAmp = if (settings.hapticStrength == HapticStrength.CUSTOM) {
                settings.vibrationIntensity.coerceIn(1, 255)
            } else {
                settings.hapticStrength.amplitude
            }
            val strength = if (isSpecial && settings.specialKeyHapticsDistinct) {
                (baseAmp + 35).coerceAtMost(255)
            } else {
                baseAmp
            }
            val duration = if (settings.hapticStrength == HapticStrength.CUSTOM) {
                settings.vibrationDurationMs.toLong().coerceIn(5L, 60L)
            } else {
                settings.hapticStrength.durationMs
            }
            if (duration > 0L) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(duration, strength))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(duration)
                }
            }
        }

        // Sounds (never on release/long-press repeat, respect Quiet Mode & System Ringer Mode)
        if (isRelease || isLongPress) return
        val ringerNormal = audioManager?.ringerMode == AudioManager.RINGER_MODE_NORMAL
        val shouldPlayForKey = when (keyType) {
            KeyType.CHARACTER -> settings.soundNormalKeys
            KeyType.SPACE -> settings.soundSpacebar
            KeyType.BACKSPACE -> settings.soundBackspace
            KeyType.ENTER -> settings.soundEnter
            else -> true
        }
        if (settings.soundEnabled && !settings.quietMode && ringerNormal && shouldPlayForKey) {
            val effect = when (settings.soundTheme) {
                SoundTheme.NEON_CLICK -> when (keyType) {
                    KeyType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
                    KeyType.BACKSPACE -> AudioManager.FX_KEYPRESS_DELETE
                    KeyType.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                    else -> AudioManager.FX_KEYPRESS_STANDARD
                }
                SoundTheme.SOFT_GLASS -> AudioManager.FX_KEY_CLICK
                SoundTheme.CYBER_TAP -> if (isSpecial) AudioManager.FX_KEYPRESS_DELETE else AudioManager.FX_KEYPRESS_SPACEBAR
                SoundTheme.SYSTEM_DEFAULT -> AudioManager.FX_KEY_CLICK
            }
            audioManager?.playSoundEffect(effect, settings.soundVolume.coerceIn(0.05f, 1f))
        }
    }

    private fun renderCurrentState() {
        val host = container ?: return
        val settings = app.settingsRepository.settings.value
        val customThemes = app.settingsRepository.customThemes.value
        val theme = settings.resolveTheme(customThemes)
        val privacy = resolvePrivacy()

        val activeLang = LanguageId.fromCode(settings.activeLanguageCode)
        val spaceLabel = when {
            privacy.isPasswordField -> "Secure Input"
            activeLang == LanguageId.TAMIL -> {
                if (settings.tamilInputMode == TamilInputMode.PHONETIC) "தமிழ் Phonetic" else "தமிழ்"
            }
            else -> if (settings.englishLayout == com.neonglass.keyboard.settings.EnglishLayoutType.QWERTY) {
                "English"
            } else {
                "English (${settings.englishLayout.name})"
            }
        }

        val layout = KeyboardLayoutProvider.getLayout(
            mode = currentLayoutMode,
            variant = settings.englishLayout.name,
            languageCode = activeLang.code,
            showNumberRow = settings.showNumberRow,
            showEmojiKey = settings.showEmojiKey,
            showLanguageKey = settings.showLanguageKey,
            showCommaKey = settings.showCommaKey,
            showPeriodKey = settings.showPeriodKey,
            spacebarLabel = spaceLabel
        )

        host.render(
            layout = layout,
            theme = theme,
            settings = settings,
            privacy = privacy,
            shiftState = typingEngine.shiftState.value,
            suggestions = typingEngine.suggestions.value,
            enterActionLabel = resolveEnterLabel(currentInputEditorInfo)
        )
    }

    private fun resolveInitialLayoutMode(info: EditorInfo?, privacy: EffectivePrivacyState): LayoutMode {
        if (privacy.useMinimalSecureLayout) {
            return if (currentFieldProfile.isNumericPassword) LayoutMode.NUMERIC else LayoutMode.SECURE_PASSWORD
        }
        val klass = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        return if (klass == InputType.TYPE_CLASS_NUMBER || klass == InputType.TYPE_CLASS_PHONE) {
            LayoutMode.NUMERIC
        } else {
            resolveAlphabetLayoutMode()
        }
    }

    private fun resolveAlphabetLayoutMode(langCode: String = app.settingsRepository.settings.value.activeLanguageCode): LayoutMode {
        val settings = app.settingsRepository.settings.value
        return if (langCode == LanguageId.TAMIL.code && settings.tamilEnabled) {
            if (settings.tamilInputMode == TamilInputMode.PHONETIC) LayoutMode.TAMIL_PHONETIC
            else LayoutMode.TAMIL_NATIVE
        } else {
            LayoutMode.ALPHABET
        }
    }

    private fun isTamilPhoneticActive(): Boolean {
        val settings = app.settingsRepository.settings.value
        return currentLayoutMode == LayoutMode.TAMIL_PHONETIC &&
            settings.activeLanguageCode == LanguageId.TAMIL.code
    }

    private fun resolvePrivacy(): EffectivePrivacyState {
        val settings = app.settingsRepository.settings.value
        return SensitiveFieldDetector.resolveEffectiveState(
            config = settings.toPrivacyModeConfig(),
            field = currentFieldProfile,
            clipboardFeatureEnabledByUser = settings.clipboardEnabled
        )
    }

    private fun resolveEnterLabel(info: EditorInfo?): String {
        val settings = app.settingsRepository.settings.value
        val isMultiLine = ((info?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (isMultiLine || settings.enterKeyBehavior == com.neonglass.keyboard.settings.EnterKeyBehavior.ALWAYS_NEWLINE) {
            return "NEWLINE"
        }
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> "SEARCH"
            EditorInfo.IME_ACTION_SEND -> "SEND"
            EditorInfo.IME_ACTION_GO -> "GO"
            EditorInfo.IME_ACTION_NEXT -> "NEXT"
            EditorInfo.IME_ACTION_DONE -> "DONE"
            else -> "NEWLINE"
        }
    }

    private fun currentTarget(): InputTarget? {
        val ic = currentInputConnection ?: return null
        return AndroidInputTarget(ic)
    }
}


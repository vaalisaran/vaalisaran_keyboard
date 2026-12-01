package com.neonglass.keyboard.engine

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.neonglass.keyboard.language.LanguageId
import com.neonglass.keyboard.language.TamilTransliterator
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import com.neonglass.keyboard.settings.EnterKeyBehavior
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.suggestion.SuggestionEngine
import com.neonglass.keyboard.suggestion.SuggestionItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ShiftState {
    OFF,
    SHIFTED,
    CAPS_LOCK
}

interface InputTarget {
    fun commitText(text: String, newCursorPosition: Int = 1)
    fun setComposingText(text: String, newCursorPosition: Int = 1)
    fun finishComposingText()
    fun deleteSurroundingText(beforeLength: Int, afterLength: Int)
    fun getTextBeforeCursor(n: Int): CharSequence
    fun getTextAfterCursor(n: Int): CharSequence
    fun getSelectedText(): CharSequence?
    fun sendKeyEvent(keyCode: Int)
    fun performEditorAction(actionId: Int): Boolean
    fun performContextMenuAction(id: Int): Boolean = false
}

class AndroidInputTarget(
    private val ic: InputConnection
) : InputTarget {
    override fun commitText(text: String, newCursorPosition: Int) {
        ic.commitText(text, newCursorPosition)
    }

    override fun setComposingText(text: String, newCursorPosition: Int) {
        ic.setComposingText(text, newCursorPosition)
    }

    override fun finishComposingText() {
        ic.finishComposingText()
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) {
        ic.deleteSurroundingText(beforeLength, afterLength)
    }

    override fun getTextBeforeCursor(n: Int): CharSequence =
        ic.getTextBeforeCursor(n, 0) ?: ""

    override fun getTextAfterCursor(n: Int): CharSequence =
        ic.getTextAfterCursor(n, 0) ?: ""

    override fun getSelectedText(): CharSequence? =
        ic.getSelectedText(0)

    override fun sendKeyEvent(keyCode: Int) {
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    override fun performEditorAction(actionId: Int): Boolean =
        ic.performEditorAction(actionId)

    override fun performContextMenuAction(id: Int): Boolean =
        ic.performContextMenuAction(id)
}

private data class AutocorrectUndoRecord(
    val originalWord: String,
    val correctedWordWithSuffix: String
)

/**
 * Core cursor-aware typing engine.
 * Handles composing text, Tamil phonetic transliteration, autocorrect with undo,
 * double-tap Shift CapsLock, auto-capitalization, double-space period, and suggestions.
 */
class TypingEngine(
    private val suggestionEngine: SuggestionEngine = SuggestionEngine()
) {
    private val composingBuffer = StringBuilder()
    private var lastShiftTapTimeMs: Long = 0L
    private var lastSpaceTapTimeMs: Long = 0L
    private var lastAutocorrectUndo: AutocorrectUndoRecord? = null
    private var shortcutLookup: ((String) -> String?)? = null

    fun setShortcutLookup(lookup: (String) -> String?) {
        shortcutLookup = lookup
    }

    fun performTextAction(target: InputTarget?, actionId: Int) {
        if (target == null) return
        finishComposing(target)
        target.performContextMenuAction(actionId)
    }

    private val _shiftState = MutableStateFlow(ShiftState.OFF)
    val shiftState: StateFlow<ShiftState> = _shiftState.asStateFlow()

    private val _suggestions = MutableStateFlow<List<SuggestionItem>>(emptyList())
    val suggestions: StateFlow<List<SuggestionItem>> = _suggestions.asStateFlow()

    fun resetForNewEditor(
        target: InputTarget?,
        editorInfo: EditorInfo?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState
    ) {
        composingBuffer.clear()
        lastAutocorrectUndo = null
        updateAutoCapitalization(target, editorInfo, settings, privacy)
        refreshSuggestions(target, settings, privacy, emptyList())
    }

    fun onShiftTap() {
        val now = System.currentTimeMillis()
        _shiftState.value = when (_shiftState.value) {
            ShiftState.OFF -> {
                lastShiftTapTimeMs = now
                ShiftState.SHIFTED
            }
            ShiftState.SHIFTED -> {
                if (now - lastShiftTapTimeMs <= DOUBLE_TAP_THRESHOLD_MS) {
                    ShiftState.CAPS_LOCK
                } else {
                    ShiftState.OFF
                }
            }
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
    }

    fun setShiftState(state: ShiftState) {
        _shiftState.value = state
    }

    fun onCharacterInput(
        rawChar: String,
        target: InputTarget?,
        editorInfo: EditorInfo?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>,
        isTamilPhonetic: Boolean
    ) {
        if (target == null) return
        lastAutocorrectUndo = null

        val ch = resolveSmartCharacter(rawChar, target, settings, privacy)
        val isWordChar = ch.length == 1 && (ch[0].isLetter() || ch[0] == '\'')

        if (isWordChar && !privacy.isPasswordField && !privacy.useMinimalSecureLayout) {
            composingBuffer.append(ch)
            val displayText = if (isTamilPhonetic && settings.activeLanguageCode == LanguageId.TAMIL.code) {
                TamilTransliterator.transliterate(composingBuffer.toString())
            } else {
                composingBuffer.toString()
            }
            target.setComposingText(displayText, 1)
        } else {
            commitComposingWithOptionalAutocorrect(
                target = target,
                settings = settings,
                privacy = privacy,
                personalWords = personalWords,
                isTamilPhonetic = isTamilPhonetic,
                suffixAfterWord = ch
            )
        }

        if (_shiftState.value == ShiftState.SHIFTED) {
            _shiftState.value = ShiftState.OFF
        }
        if (!isWordChar) {
            updateAutoCapitalization(target, editorInfo, settings, privacy)
        }
        refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
    }

    fun onSpace(
        target: InputTarget?,
        editorInfo: EditorInfo?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>,
        isTamilPhonetic: Boolean
    ) {
        if (target == null) return
        val now = System.currentTimeMillis()

        // Double-space period check when composing buffer is empty
        if (composingBuffer.isEmpty() &&
            settings.doubleSpacePeriodEnabled &&
            !privacy.isPasswordField &&
            now - lastSpaceTapTimeMs <= DOUBLE_SPACE_THRESHOLD_MS
        ) {
            val before = target.getTextBeforeCursor(3)
            if (before.length >= 2 && before.last() == ' ' && before[before.length - 2].isLetterOrDigit()) {
                target.deleteSurroundingText(1, 0)
                target.commitText(". ", 1)
                lastSpaceTapTimeMs = 0L
                updateAutoCapitalization(target, editorInfo, settings, privacy)
                refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
                return
            }
        }

        lastSpaceTapTimeMs = now
        commitComposingWithOptionalAutocorrect(
            target = target,
            settings = settings,
            privacy = privacy,
            personalWords = personalWords,
            isTamilPhonetic = isTamilPhonetic,
            suffixAfterWord = " "
        )
        updateAutoCapitalization(target, editorInfo, settings, privacy)
        refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
    }

    fun onBackspace(
        target: InputTarget?,
        editorInfo: EditorInfo?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>,
        isTamilPhonetic: Boolean
    ) {
        if (target == null) return

        // Undo last autocorrect if user immediately presses backspace
        val undo = lastAutocorrectUndo
        if (undo != null && composingBuffer.isEmpty()) {
            val before = target.getTextBeforeCursor(undo.correctedWordWithSuffix.length)
            if (before.toString() == undo.correctedWordWithSuffix) {
                target.deleteSurroundingText(undo.correctedWordWithSuffix.length, 0)
                composingBuffer.clear()
                composingBuffer.append(undo.originalWord)
                target.setComposingText(undo.originalWord, 1)
                lastAutocorrectUndo = null
                refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
                return
            }
            lastAutocorrectUndo = null
        }

        // Delete selection if any
        val selected = target.getSelectedText()
        if (!selected.isNullOrEmpty()) {
            target.commitText("", 1)
            composingBuffer.clear()
            refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
            return
        }

        if (composingBuffer.isNotEmpty()) {
            composingBuffer.deleteCharAt(composingBuffer.length - 1)
            if (composingBuffer.isEmpty()) {
                target.commitText("", 1)
            } else {
                val displayText = if (isTamilPhonetic && settings.activeLanguageCode == LanguageId.TAMIL.code) {
                    TamilTransliterator.transliterate(composingBuffer.toString())
                } else {
                    composingBuffer.toString()
                }
                target.setComposingText(displayText, 1)
            }
        } else {
            // Surrogate-pair / emoji safe deletion
            val before = target.getTextBeforeCursor(2)
            if (before.isNotEmpty()) {
                val deleteCount = if (before.length >= 2 && Character.isLowSurrogate(before.last())) 2 else 1
                target.deleteSurroundingText(deleteCount, 0)
            }
        }

        updateAutoCapitalization(target, editorInfo, settings, privacy)
        refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
    }

    fun onEnter(
        target: InputTarget?,
        editorInfo: EditorInfo?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>,
        isTamilPhonetic: Boolean
    ) {
        if (target == null) return
        if (composingBuffer.isNotEmpty()) {
            commitComposingWithOptionalAutocorrect(
                target = target,
                settings = settings,
                privacy = privacy,
                personalWords = personalWords,
                isTamilPhonetic = isTamilPhonetic,
                suffixAfterWord = ""
            )
        }

        val action = (editorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val isMultiLine = ((editorInfo?.inputType ?: 0) and android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        if (settings.enterKeyBehavior == EnterKeyBehavior.CONTEXT_ACTION &&
            !isMultiLine &&
            action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            target.performEditorAction(action)
        } else {
            target.sendKeyEvent(KeyEvent.KEYCODE_ENTER)
        }
        updateAutoCapitalization(target, editorInfo, settings, privacy)
        refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
    }

    fun onSuggestionSelected(
        suggestion: SuggestionItem,
        target: InputTarget?,
        editorInfo: EditorInfo?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>,
        isTamilPhonetic: Boolean
    ) {
        if (target == null) return
        composingBuffer.clear()
        target.commitText(suggestion.text + " ", 1)
        lastAutocorrectUndo = null
        updateAutoCapitalization(target, editorInfo, settings, privacy)
        refreshSuggestions(target, settings, privacy, personalWords, isTamilPhonetic)
    }

    fun dismissSuggestions() {
        _suggestions.value = emptyList()
    }

    fun commitDirectText(
        text: String,
        target: InputTarget?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>
    ) {
        if (target == null) return
        if (composingBuffer.isNotEmpty()) {
            target.finishComposingText()
            composingBuffer.clear()
        }
        target.commitText(text, 1)
        refreshSuggestions(target, settings, privacy, personalWords)
    }

    fun moveCursor(target: InputTarget?, deltaSteps: Int) {
        if (target == null || deltaSteps == 0) return
        if (composingBuffer.isNotEmpty()) {
            target.finishComposingText()
            composingBuffer.clear()
        }
        val keyCode = if (deltaSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(deltaSteps)) {
            target.sendKeyEvent(keyCode)
        }
    }

    fun finishComposing(target: InputTarget?) {
        if (composingBuffer.isNotEmpty()) {
            target?.finishComposingText()
            composingBuffer.clear()
        }
    }

    private fun commitComposingWithOptionalAutocorrect(
        target: InputTarget,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>,
        isTamilPhonetic: Boolean,
        suffixAfterWord: String
    ) {
        if (composingBuffer.isEmpty()) {
            if (suffixAfterWord.isNotEmpty()) {
                target.commitText(suffixAfterWord, 1)
            }
            return
        }

        val rawWord = composingBuffer.toString()
        composingBuffer.clear()

        val shortcutExpansion = if (!privacy.isPasswordField && !privacy.privacyModeActive) {
            shortcutLookup?.invoke(rawWord)
        } else null
        if (shortcutExpansion != null) {
            val committed = shortcutExpansion + suffixAfterWord
            target.commitText(committed, 1)
            lastAutocorrectUndo = AutocorrectUndoRecord(rawWord, committed)
            return
        }

        if (isTamilPhonetic && settings.activeLanguageCode == LanguageId.TAMIL.code) {
            val tamilWord = TamilTransliterator.transliterate(rawWord)
            target.commitText(tamilWord + suffixAfterWord, 1)
            return
        }

        val correction = suggestionEngine.getAutocorrectReplacement(
            word = rawWord,
            language = LanguageId.fromCode(settings.activeLanguageCode),
            personalWords = personalWords,
            privacyState = privacy,
            autocorrectEnabled = settings.autocorrectEnabled
        )

        if (correction != null && correction != rawWord) {
            val committed = correction + suffixAfterWord
            target.commitText(committed, 1)
            lastAutocorrectUndo = AutocorrectUndoRecord(rawWord, committed)
        } else {
            target.commitText(rawWord + suffixAfterWord, 1)
        }
    }

    private fun resolveSmartCharacter(
        rawChar: String,
        target: InputTarget,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState
    ): String {
        if (!settings.smartQuotesEnabled || privacy.isPasswordField) return rawChar
        if (rawChar == "\"") {
            val before = target.getTextBeforeCursor(1)
            return if (before.isEmpty() || before[0].isWhitespace() || before[0] in "([{") "“" else "”"
        }
        return rawChar
    }

    private fun updateAutoCapitalization(
        target: InputTarget?,
        editorInfo: EditorInfo?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState
    ) {
        if (_shiftState.value == ShiftState.CAPS_LOCK) return
        if (!settings.autoCapitalizationEnabled || privacy.isPasswordField || target == null) {
            _shiftState.value = ShiftState.OFF
            return
        }
        val inputType = editorInfo?.inputType ?: 0
        if ((inputType and android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0) {
            _shiftState.value = ShiftState.CAPS_LOCK
            return
        }
        val before = target.getTextBeforeCursor(4).toString()
        val shouldCap = before.isEmpty() ||
            before.endsWith("\n") ||
            Regex(".*[.!?]\\s+$").matches(before)
        _shiftState.value = if (shouldCap) ShiftState.SHIFTED else ShiftState.OFF
    }

    private fun refreshSuggestions(
        target: InputTarget?,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        personalWords: List<String>,
        isTamilPhonetic: Boolean = false
    ) {
        if (!settings.suggestionsEnabled || !settings.showSuggestionStrip || !privacy.suggestionsAllowed) {
            _suggestions.value = emptyList()
            return
        }
        val prevWord = if (composingBuffer.isEmpty() && target != null) {
            val before = target.getTextBeforeCursor(32).toString().trimEnd()
            before.split(Regex("\\s+")).lastOrNull()
        } else null

        var list = suggestionEngine.getSuggestions(
            composingWord = composingBuffer.toString(),
            previousWord = prevWord,
            language = LanguageId.fromCode(settings.activeLanguageCode),
            isTamilPhonetic = isTamilPhonetic,
            mixedTamilEnglish = settings.mixedTamilEnglishEnabled,
            personalWords = personalWords,
            privacyState = privacy,
            autocorrectEnabled = settings.autocorrectEnabled,
            nextWordEnabled = settings.nextWordPredictionEnabled
        )
        if (settings.emojiSuggestionsEnabled && composingBuffer.isNotEmpty() && list.size < 3) {
            val emojiMatch = emojiKeywords[composingBuffer.toString().lowercase()]
            if (emojiMatch != null) {
                list = (list.take(2) + SuggestionItem(emojiMatch)).take(3)
            }
        }
        _suggestions.value = list
    }

    private val emojiKeywords = mapOf(
        "happy" to "😊", "smile" to "😄", "love" to "❤️", "heart" to "💜",
        "fire" to "🔥", "lit" to "🔥", "coffee" to "☕", "tea" to "🍵",
        "thanks" to "🙏", "thank" to "🙏", "ok" to "👍", "yes" to "👍",
        "cool" to "😎", "party" to "🥳", "rocket" to "🚀", "sad" to "😢",
        "cry" to "😭", "laugh" to "😂", "lol" to "😂", "star" to "⭐",
        "sparkle" to "✨", "lock" to "🔒", "music" to "🎵"
    )

    companion object {
        private const val DOUBLE_TAP_THRESHOLD_MS = 320L
        private const val DOUBLE_SPACE_THRESHOLD_MS = 350L
    }
}


package com.neonglass.keyboard.engine

import android.view.KeyEvent
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import com.neonglass.keyboard.settings.KeyboardSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class FakeInputTarget(initialText: String = "", initialCursor: Int = initialText.length) : InputTarget {
    val buffer = StringBuilder(initialText)
    var cursor = initialCursor
    var composingStart = -1
    var composingEnd = -1

    override fun commitText(text: String, newCursorPosition: Int) {
        if (composingStart >= 0 && composingEnd >= composingStart) {
            buffer.replace(composingStart, composingEnd, text)
            cursor = composingStart + text.length
            composingStart = -1
            composingEnd = -1
        } else {
            buffer.insert(cursor, text)
            cursor += text.length
        }
    }

    override fun setComposingText(text: String, newCursorPosition: Int) {
        if (composingStart >= 0 && composingEnd >= composingStart) {
            buffer.replace(composingStart, composingEnd, text)
            composingEnd = composingStart + text.length
            cursor = composingEnd
        } else {
            composingStart = cursor
            buffer.insert(cursor, text)
            composingEnd = composingStart + text.length
            cursor = composingEnd
        }
    }

    override fun finishComposingText() {
        composingStart = -1
        composingEnd = -1
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) {
        val start = (cursor - beforeLength).coerceAtLeast(0)
        buffer.delete(start, cursor)
        cursor = start
    }

    override fun getTextBeforeCursor(n: Int): CharSequence =
        buffer.substring((cursor - n).coerceAtLeast(0), cursor)

    override fun getTextAfterCursor(n: Int): CharSequence =
        buffer.substring(cursor, (cursor + n).coerceAtMost(buffer.length))

    override fun getSelectedText(): CharSequence? = null

    override fun sendKeyEvent(keyCode: Int) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && cursor > 0) cursor--
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && cursor < buffer.length) cursor++
    }

    override fun performEditorAction(actionId: Int): Boolean = true
}

class TypingEngineTest {

    private val normalPrivacy = EffectivePrivacyState(
        privacyModeActive = false,
        restrictedFieldActive = false,
        isPasswordField = false,
        suggestionsAllowed = true,
        autocorrectAllowed = true,
        nextWordPredictionAllowed = true,
        personalDictionarySuggestionsAllowed = true,
        dictionaryLearningAllowed = false,
        clipboardAllowed = false,
        emojiRecentsAllowed = true,
        useMinimalSecureLayout = false
    )

    @Test
    fun `inserts text accurately in middle of existing text`() {
        val target = FakeInputTarget("hello world", initialCursor = 5)
        val engine = TypingEngine()
        val settings = KeyboardSettings(autoCapitalizationEnabled = false, autocorrectEnabled = true)

        engine.onCharacterInput("!", target, null, settings, normalPrivacy, emptyList(), false)
        assertEquals("hello! world", target.buffer.toString())
        assertEquals(6, target.cursor)
    }

    @Test
    fun `double tap shift activates caps lock`() {
        val engine = TypingEngine()
        engine.onShiftTap()
        assertEquals(ShiftState.SHIFTED, engine.shiftState.value)
        engine.onShiftTap()
        assertEquals(ShiftState.CAPS_LOCK, engine.shiftState.value)
        engine.onShiftTap()
        assertEquals(ShiftState.OFF, engine.shiftState.value)
    }

    @Test
    fun `autocorrects teh to the on space and undoes on immediate backspace`() {
        val target = FakeInputTarget()
        val engine = TypingEngine()
        val settings = KeyboardSettings(autoCapitalizationEnabled = false, autocorrectEnabled = true)

        listOf("t", "e", "h").forEach {
            engine.onCharacterInput(it, target, null, settings, normalPrivacy, emptyList(), false)
        }
        engine.onSpace(target, null, settings, normalPrivacy, emptyList(), false)
        assertEquals("the ", target.buffer.toString())

        // Immediate backspace undoes autocorrect back to "teh"
        engine.onBackspace(target, null, settings, normalPrivacy, emptyList(), false)
        assertEquals("teh", target.buffer.toString())
    }
}


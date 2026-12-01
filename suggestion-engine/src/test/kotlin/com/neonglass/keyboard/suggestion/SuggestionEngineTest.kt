package com.neonglass.keyboard.suggestion

import com.neonglass.keyboard.language.LanguageId
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {

    private val engine = SuggestionEngine()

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

    private val restrictedPrivacy = normalPrivacy.copy(
        privacyModeActive = true,
        suggestionsAllowed = false,
        autocorrectAllowed = false,
        nextWordPredictionAllowed = false
    )

    @Test
    fun `returns empty suggestions in privacy mode`() {
        val res = engine.getSuggestions(
            composingWord = "hel",
            previousWord = null,
            language = LanguageId.ENGLISH,
            isTamilPhonetic = false,
            mixedTamilEnglish = true,
            personalWords = emptyList(),
            privacyState = restrictedPrivacy,
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(res.isEmpty())
    }

    @Test
    fun `autocorrects common typo and preserves technical camelCase`() {
        assertEquals(
            "the",
            engine.getAutocorrectReplacement("teh", LanguageId.ENGLISH, emptyList(), normalPrivacy, true)
        )
        assertNull(
            engine.getAutocorrectReplacement("StateFlow", LanguageId.ENGLISH, emptyList(), normalPrivacy, true)
        )
    }
}


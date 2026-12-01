package com.neonglass.keyboard.privacy

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * User-controlled Privacy Mode configuration.
 * Conservative defaults: no typing history, no network access, no automatic dictionary learning.
 */
data class PrivacyModeConfig(
    val privacyModeEnabled: Boolean = false,
    val allowSuggestionsInSensitiveFields: Boolean = false,
    val allowAutocorrectInSensitiveFields: Boolean = false,
    val disablePersonalDictionaryInPrivacyMode: Boolean = true,
    val disableEmojiRecentsInPrivacyMode: Boolean = true,
    val personalizedLearningEnabled: Boolean = false
)

/**
 * Privacy restrictions derived from the currently focused Android EditorInfo.
 */
data class FieldPrivacyProfile(
    val isPasswordField: Boolean = false,
    val isNumericPassword: Boolean = false,
    val isNoPersonalizedLearning: Boolean = false,
    val isSensitiveInputType: Boolean = false,
    val isStructuredNonProseField: Boolean = false
) {
    val requiresRestrictedMode: Boolean
        get() = isPasswordField || isNumericPassword || isNoPersonalizedLearning || isSensitiveInputType
}

/**
 * Combined effective privacy policy enforced by the typing engine, suggestion engine,
 * clipboard manager, and emoji recents at runtime.
 */
data class EffectivePrivacyState(
    val privacyModeActive: Boolean,
    val restrictedFieldActive: Boolean,
    val isPasswordField: Boolean,
    val suggestionsAllowed: Boolean,
    val autocorrectAllowed: Boolean,
    val nextWordPredictionAllowed: Boolean,
    val personalDictionarySuggestionsAllowed: Boolean,
    val dictionaryLearningAllowed: Boolean,
    val clipboardAllowed: Boolean,
    val emojiRecentsAllowed: Boolean,
    val useMinimalSecureLayout: Boolean
) {
    val indicatorLabel: String?
        get() = when {
            isPasswordField -> "Secure Field"
            privacyModeActive -> "Privacy Mode"
            restrictedFieldActive -> "Restricted"
            else -> null
        }
}

/**
 * Detects password, PIN, incognito, and sensitive text fields from Android's EditorInfo.
 * Never logs or stores field contents.
 */
object SensitiveFieldDetector {

    fun analyze(editorInfo: EditorInfo?): FieldPrivacyProfile {
        if (editorInfo == null) return FieldPrivacyProfile()

        val inputType = editorInfo.inputType
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val isTextPassword = klass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )

        val isNumericPassword = klass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD

        val isNoPersonalizedLearning =
            (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isStructuredNonProse = when (klass) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE,
            InputType.TYPE_CLASS_DATETIME -> true
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI ||
                variation == InputType.TYPE_TEXT_VARIATION_FILTER
            else -> false
        }

        val isSensitive = isTextPassword || isNumericPassword || isNoPersonalizedLearning

        return FieldPrivacyProfile(
            isPasswordField = isTextPassword || isNumericPassword,
            isNumericPassword = isNumericPassword,
            isNoPersonalizedLearning = isNoPersonalizedLearning,
            isSensitiveInputType = isSensitive,
            isStructuredNonProseField = isStructuredNonProse
        )
    }

    fun resolveEffectiveState(
        config: PrivacyModeConfig,
        field: FieldPrivacyProfile,
        clipboardFeatureEnabledByUser: Boolean
    ): EffectivePrivacyState {
        val privacyMode = config.privacyModeEnabled
        val isPassword = field.isPasswordField
        val restricted = field.requiresRestrictedMode

        // Password fields ALWAYS force full restriction regardless of toggles.
        val suggestionsAllowed = when {
            isPassword -> false
            privacyMode -> false
            restricted && !config.allowSuggestionsInSensitiveFields -> false
            field.isStructuredNonProseField -> false
            else -> true
        }

        val autocorrectAllowed = when {
            isPassword -> false
            privacyMode -> false
            restricted && !config.allowAutocorrectInSensitiveFields -> false
            field.isStructuredNonProseField -> false
            else -> true
        }

        val nextWordAllowed = suggestionsAllowed && !restricted && !privacyMode

        val personalDictAllowed = suggestionsAllowed &&
            (!privacyMode || !config.disablePersonalDictionaryInPrivacyMode) &&
            !restricted

        val learningAllowed = config.personalizedLearningEnabled &&
            !privacyMode &&
            !restricted &&
            !isPassword

        val clipboardAllowed = clipboardFeatureEnabledByUser &&
            !privacyMode &&
            !isPassword &&
            !restricted

        val emojiRecentsAllowed = !privacyMode || !config.disableEmojiRecentsInPrivacyMode

        return EffectivePrivacyState(
            privacyModeActive = privacyMode,
            restrictedFieldActive = restricted,
            isPasswordField = isPassword,
            suggestionsAllowed = suggestionsAllowed,
            autocorrectAllowed = autocorrectAllowed,
            nextWordPredictionAllowed = nextWordAllowed,
            personalDictionarySuggestionsAllowed = personalDictAllowed,
            dictionaryLearningAllowed = learningAllowed,
            clipboardAllowed = clipboardAllowed,
            emojiRecentsAllowed = emojiRecentsAllowed,
            useMinimalSecureLayout = isPassword
        )
    }
}


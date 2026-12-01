package com.neonglass.keyboard.suggestion

import com.neonglass.keyboard.dictionary.BuiltInDictionaries
import com.neonglass.keyboard.language.LanguageId
import com.neonglass.keyboard.language.TamilTransliterator
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import kotlin.math.abs
import kotlin.math.min

data class SuggestionItem(
    val text: String,
    val isAutocorrectCandidate: Boolean = false,
    val isFromPersonalDictionary: Boolean = false
)

/**
 * Offline suggestion, completion, autocorrect, and next-word prediction engine.
 * Respects Privacy Mode and sensitive/password field restrictions strictly.
 */
class SuggestionEngine {

    private val commonTypos = mapOf(
        "teh" to "the",
        "hte" to "the",
        "adn" to "and",
        "nad" to "and",
        "taht" to "that",
        "wiht" to "with",
        "wtih" to "with",
        "waht" to "what",
        "hwat" to "what",
        "yuo" to "you",
        "oyu" to "you",
        "recieve" to "receive",
        "seperate" to "separate",
        "occured" to "occurred",
        "untill" to "until",
        "definately" to "definitely",
        "becuase" to "because",
        "beacuse" to "because",
        "thier" to "their",
        "freind" to "friend",
        "mornign" to "morning",
        "tommorow" to "tomorrow",
        "tomorow" to "tomorrow",
        "im" to "I'm",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "isnt" to "isn't",
        "ive" to "I've",
        "id" to "I'd",
        "ill" to "I'll",
        "helol" to "hello",
        "helo" to "hello",
        "thnaks" to "thanks",
        "thx" to "thanks",
        "plz" to "please",
        "pls" to "please",
        "mesage" to "message",
        "keybord" to "keyboard",
        "keybaord" to "keyboard",
        "andriod" to "Android",
        "kotln" to "Kotlin"
    )

    fun getSuggestions(
        composingWord: String,
        previousWord: String?,
        language: LanguageId,
        isTamilPhonetic: Boolean,
        mixedTamilEnglish: Boolean,
        personalWords: List<String>,
        privacyState: EffectivePrivacyState,
        autocorrectEnabled: Boolean,
        nextWordEnabled: Boolean
    ): List<SuggestionItem> {
        if (!privacyState.suggestionsAllowed) return emptyList()

        val personalAllowed = privacyState.personalDictionarySuggestionsAllowed
        val activePersonal = if (personalAllowed) personalWords else emptyList()

        if (composingWord.isBlank()) {
            if (!nextWordEnabled || !privacyState.nextWordPredictionAllowed || previousWord.isNullOrBlank()) {
                return emptyList()
            }
            return nextWordSuggestions(previousWord, language)
        }

        if (language == LanguageId.TAMIL && isTamilPhonetic) {
            return tamilPhoneticSuggestions(
                roman = composingWord,
                mixedEnglish = mixedTamilEnglish,
                personalWords = activePersonal
            )
        }

        if (language == LanguageId.TAMIL) {
            return tamilNativeSuggestions(composingWord, activePersonal)
        }

        return englishSuggestions(
            composing = composingWord,
            personalWords = activePersonal,
            allowAutocorrect = autocorrectEnabled && privacyState.autocorrectAllowed
        )
    }

    fun getAutocorrectReplacement(
        word: String,
        language: LanguageId,
        personalWords: List<String>,
        privacyState: EffectivePrivacyState,
        autocorrectEnabled: Boolean
    ): String? {
        if (!autocorrectEnabled || !privacyState.autocorrectAllowed) return null
        if (language != LanguageId.ENGLISH) return null
        if (word.length < 2) return null

        // Avoid changing technical terms, CamelCase, ALL_CAPS, or alphanumeric tokens
        if (shouldPreserveToken(word)) return null

        val lower = word.lowercase()
        if (BuiltInDictionaries.englishWordSet.contains(lower)) return null
        if (privacyState.personalDictionarySuggestionsAllowed &&
            personalWords.any { it.equals(word, ignoreCase = true) }
        ) {
            return null
        }

        commonTypos[lower]?.let { correction ->
            return applyCase(word, correction)
        }

        if (word.length >= 3) {
            val best = findClosestWord(lower, BuiltInDictionaries.englishWords, maxDistance = 1)
                ?: if (word.length >= 5) findClosestWord(lower, BuiltInDictionaries.englishWords, maxDistance = 2) else null
            if (best != null) {
                return applyCase(word, best)
            }
        }
        return null
    }

    private fun englishSuggestions(
        composing: String,
        personalWords: List<String>,
        allowAutocorrect: Boolean
    ): List<SuggestionItem> {
        val lower = composing.lowercase()
        val results = mutableListOf<SuggestionItem>()
        val seen = HashSet<String>()

        fun addCandidate(text: String, isAuto: Boolean = false, isPersonal: Boolean = false) {
            val cased = applyCase(composing, text)
            if (seen.add(cased.lowercase())) {
                results.add(SuggestionItem(cased, isAuto, isPersonal))
            }
        }

        // Exact typo correction first if autocorrect is enabled
        if (allowAutocorrect && !shouldPreserveToken(composing)) {
            commonTypos[lower]?.let { addCandidate(it, isAuto = true) }
        }

        // Personal dictionary prefix matches
        personalWords
            .filter { it.lowercase().startsWith(lower) }
            .take(2)
            .forEach { addCandidate(it, isPersonal = true) }

        // Built-in English prefix matches
        BuiltInDictionaries.englishWords
            .asSequence()
            .filter { it.first.lowercase().startsWith(lower) }
            .sortedByDescending { it.second }
            .take(5)
            .forEach { addCandidate(it.first) }

        // Fuzzy fallback if fewer than 3 suggestions
        if (results.size < 3 && composing.length >= 3 && !shouldPreserveToken(composing)) {
            val fuzzy = findClosestWord(lower, BuiltInDictionaries.englishWords, maxDistance = 2)
            if (fuzzy != null) {
                addCandidate(fuzzy, isAuto = allowAutocorrect && results.isEmpty())
            }
        }

        return results.take(3)
    }

    private fun tamilPhoneticSuggestions(
        roman: String,
        mixedEnglish: Boolean,
        personalWords: List<String>
    ): List<SuggestionItem> {
        val transliterated = TamilTransliterator.transliterate(roman)
        val results = mutableListOf<SuggestionItem>()
        val seen = HashSet<String>()

        if (transliterated.isNotBlank() && seen.add(transliterated)) {
            results.add(SuggestionItem(transliterated, isAutocorrectCandidate = true))
        }

        personalWords
            .filter { it.startsWith(transliterated) || it.startsWith(roman, ignoreCase = true) }
            .take(2)
            .forEach {
                if (seen.add(it)) results.add(SuggestionItem(it, isFromPersonalDictionary = true))
            }

        BuiltInDictionaries.tamilWords
            .asSequence()
            .filter { it.first.startsWith(transliterated) }
            .sortedByDescending { it.second }
            .take(2)
            .forEach {
                if (seen.add(it.first)) results.add(SuggestionItem(it.first))
            }

        if (mixedEnglish && seen.add(roman)) {
            results.add(SuggestionItem(roman))
        }

        return results.take(3)
    }

    private fun tamilNativeSuggestions(
        prefix: String,
        personalWords: List<String>
    ): List<SuggestionItem> {
        val results = mutableListOf<SuggestionItem>()
        val seen = HashSet<String>()

        personalWords
            .filter { it.startsWith(prefix) }
            .take(2)
            .forEach {
                if (seen.add(it)) results.add(SuggestionItem(it, isFromPersonalDictionary = true))
            }

        BuiltInDictionaries.tamilWords
            .asSequence()
            .filter { it.first.startsWith(prefix) }
            .sortedByDescending { it.second }
            .take(3)
            .forEach {
                if (seen.add(it.first)) results.add(SuggestionItem(it.first))
            }

        return results.take(3)
    }

    private fun nextWordSuggestions(previousWord: String, language: LanguageId): List<SuggestionItem> {
        val clean = previousWord.trim().lowercase()
        val map = if (language == LanguageId.TAMIL) {
            BuiltInDictionaries.tamilBigrams
        } else {
            BuiltInDictionaries.englishBigrams
        }
        return map[clean]
            ?.take(3)
            ?.map { SuggestionItem(it) }
            ?: emptyList()
    }

    private fun shouldPreserveToken(word: String): Boolean {
        if (word.any { it.isDigit() || it == '_' || it == '/' || it == '@' }) return true
        // Preserve ALL CAPS acronyms (e.g. IME, API) or CamelCase identifiers (e.g. StateFlow)
        if (word.length >= 2 && word.all { it.isUpperCase() }) return true
        if (word.drop(1).any { it.isUpperCase() }) return true
        return false
    }

    private fun applyCase(template: String, replacement: String): String {
        if (replacement.firstOrNull()?.isUpperCase() == true && replacement.contains('\'')) {
            return replacement // e.g. I'm, Android, Kotlin
        }
        return when {
            template.length > 1 && template.all { it.isUpperCase() } -> replacement.uppercase()
            template.firstOrNull()?.isUpperCase() == true ->
                replacement.replaceFirstChar { it.uppercase() }
            else -> replacement
        }
    }

    private fun findClosestWord(
        target: String,
        candidates: List<Pair<String, Int>>,
        maxDistance: Int
    ): String? {
        var bestWord: String? = null
        var bestDist = Int.MAX_VALUE
        var bestFreq = -1

        for ((word, freq) in candidates) {
            val lower = word.lowercase()
            if (abs(lower.length - target.length) > maxDistance) continue
            val dist = levenshtein(target, lower, maxDistance)
            if (dist <= maxDistance) {
                if (dist < bestDist || (dist == bestDist && freq > bestFreq)) {
                    bestDist = dist
                    bestFreq = freq
                    bestWord = word
                }
            }
        }
        return bestWord
    }

    private fun levenshtein(a: String, b: String, limit: Int): Int {
        val m = a.length
        val n = b.length
        if (abs(m - n) > limit) return limit + 1
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > limit) return limit + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }
}


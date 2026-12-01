package com.neonglass.keyboard.language

enum class LanguageId(
    val code: String,
    val displayName: String,
    val shortCode: String
) {
    ENGLISH("en", "English", "EN"),
    TAMIL("ta", "தமிழ்", "TA");

    companion object {
        fun fromCode(code: String): LanguageId =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

/**
 * Pure-Kotlin offline Roman-to-Tamil phonetic transliterator.
 * Converts Romanized Tamil composing text (e.g. "vanakkam", "tamizh", "amma")
 * into Unicode Tamil script in real time.
 */
object TamilTransliterator {

    private val independentVowels = listOf(
        "aa" to "ஆ",
        "ee" to "ஈ",
        "ii" to "ஈ",
        "uu" to "ஊ",
        "oo" to "ஊ",
        "ae" to "ஏ",
        "ai" to "ஐ",
        "oa" to "ஓ",
        "au" to "ஔ",
        "ow" to "ஔ",
        "A" to "ஆ",
        "I" to "ஈ",
        "U" to "ஊ",
        "E" to "ஏ",
        "O" to "ஓ",
        "a" to "அ",
        "i" to "இ",
        "u" to "உ",
        "e" to "எ",
        "o" to "ஒ"
    )

    private val vowelSigns = listOf(
        "aa" to "ா",
        "ee" to "ீ",
        "ii" to "ீ",
        "uu" to "ூ",
        "oo" to "ூ",
        "ae" to "ே",
        "ai" to "ை",
        "oa" to "ோ",
        "au" to "ௌ",
        "ow" to "ௌ",
        "A" to "ா",
        "I" to "ீ",
        "U" to "ூ",
        "E" to "ே",
        "O" to "ோ",
        "a" to "",
        "i" to "ி",
        "u" to "ு",
        "e" to "ெ",
        "o" to "ொ"
    )

    // Ordered longest-first so multi-char clusters match before single chars
    private val consonants = listOf(
        "ksh" to "க்ஷ",
        "sri" to "ஶ்ரீ",
        "th" to "த",
        "dh" to "த",
        "sh" to "ஷ",
        "zh" to "ழ",
        "ch" to "ச",
        "ng" to "ங",
        "nj" to "ஞ",
        "nh" to "ன",
        "nd" to "ந்த",
        "N" to "ண",
        "L" to "ள",
        "R" to "ற",
        "S" to "ஸ",
        "k" to "க",
        "g" to "க",
        "c" to "ச",
        "s" to "ச",
        "j" to "ஜ",
        "t" to "ட",
        "d" to "ட",
        "n" to "ந",
        "p" to "ப",
        "b" to "ப",
        "m" to "ம",
        "y" to "ய",
        "r" to "ர",
        "l" to "ல",
        "v" to "வ",
        "w" to "வ",
        "z" to "ழ",
        "h" to "ஹ",
        "f" to "ஃப"
    )

    private val commonWordOverrides = mapOf(
        "vanakkam" to "வணக்கம்",
        "nandri" to "நன்றி",
        "tamil" to "தமிழ்",
        "tamizh" to "தமிழ்",
        "amma" to "அம்மா",
        "appa" to "அப்பா",
        "eppadi" to "எப்படி",
        "nalla" to "நல்ல",
        "nallathu" to "நல்லது",
        "romba" to "ரொம்ப",
        "kaalai" to "காலை",
        "maalai" to "மாலை",
        "iravu" to "இரவு",
        "veedu" to "வீடு",
        "palli" to "பள்ளி",
        "nanban" to "நண்பன்",
        "thozhi" to "தோழி",
        "kaadhal" to "காதல்",
        "anbu" to "அன்பு",
        "magizhchi" to "மகிழ்ச்சி",
        "vetri" to "வெற்றி"
    )

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        commonWordOverrides[input.lowercase()]?.let { return it }

        val out = StringBuilder()
        var idx = 0
        val len = input.length

        while (idx < len) {
            if (input[idx] == 'q') {
                out.append('ஃ')
                idx++
                continue
            }

            // Check special literal clusters
            if (input.startsWith("sri", idx, ignoreCase = true)) {
                out.append("ஶ்ரீ")
                idx += 3
                continue
            }

            val consMatch = consonants.firstOrNull { (roman, _) ->
                input.startsWith(roman, idx)
            }

            if (consMatch != null) {
                val (romanCons, tamilBase) = consMatch
                idx += romanCons.length

                // Check for a following vowel
                val vowelMatch = if (idx < len) {
                    vowelSigns.firstOrNull { (v, _) -> input.startsWith(v, idx) }
                } else null

                if (vowelMatch != null) {
                    out.append(tamilBase).append(vowelMatch.second)
                    idx += vowelMatch.first.length
                } else {
                    // Use pulli unless tamilBase already ends with pulli or is multi-syllable
                    if (tamilBase == "ந்த") {
                        out.append("ந்த்")
                    } else {
                        out.append(tamilBase).append('்')
                    }
                }
                continue
            }

            val indepVowel = independentVowels.firstOrNull { (v, _) ->
                input.startsWith(v, idx)
            }
            if (indepVowel != null) {
                out.append(indepVowel.second)
                idx += indepVowel.first.length
                continue
            }

            // Fallback: append literal char (digits, punctuation, etc.)
            out.append(input[idx])
            idx++
        }

        return out.toString()
    }
}

class LanguageEngine {
    fun getNextLanguage(
        current: LanguageId,
        englishEnabled: Boolean,
        tamilEnabled: Boolean
    ): LanguageId {
        val enabled = buildList {
            if (englishEnabled) add(LanguageId.ENGLISH)
            if (tamilEnabled) add(LanguageId.TAMIL)
        }
        if (enabled.isEmpty()) return LanguageId.ENGLISH
        if (enabled.size == 1) return enabled.first()
        val idx = enabled.indexOf(current)
        return enabled[(idx + 1) % enabled.size]
    }
}


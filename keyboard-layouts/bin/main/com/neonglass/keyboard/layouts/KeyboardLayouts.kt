package com.neonglass.keyboard.layouts

enum class LayoutMode {
    ALPHABET,
    NUMERIC,
    SYMBOLS,
    SECONDARY_SYMBOLS,
    TAMIL_NATIVE,
    TAMIL_PHONETIC,
    SECURE_PASSWORD
}

enum class KeyType {
    CHARACTER,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    MODE_NUMBER_SYMBOLS,
    MODE_SECONDARY_SYMBOLS,
    MODE_NUMERIC_PAD,
    MODE_ALPHABET,
    EMOJI,
    LANGUAGE,
    TAB
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val shiftLabel: String? = null,
    val shiftOutput: String? = null,
    val widthWeight: Float = 1f,
    val type: KeyType = KeyType.CHARACTER,
    val alternates: List<String> = emptyList(),
    val hintLabel: String? = null,
    val contentDescription: String = label
) {
    val isSpecialKey: Boolean
        get() = type != KeyType.CHARACTER && type != KeyType.SPACE

    fun resolvedLabel(shifted: Boolean): String =
        if (shifted && shiftLabel != null) shiftLabel
        else if (shifted && type == KeyType.CHARACTER && label.length == 1) label.uppercase()
        else label

    fun resolvedOutput(shifted: Boolean): String =
        if (shifted && shiftOutput != null) shiftOutput
        else if (shifted && type == KeyType.CHARACTER && output.length == 1) output.uppercase()
        else output
}

data class KeyboardRow(val keys: List<KeySpec>)

data class KeyboardLayout(
    val mode: LayoutMode,
    val rows: List<KeyboardRow>,
    val languageCode: String = "en"
)

object KeyboardLayoutProvider {

    private val numberRow = KeyboardRow(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { digit ->
            KeySpec(label = digit, output = digit, contentDescription = digit)
        }
    )

    private val letterAlternates: Map<String, List<String>> = mapOf(
        "q" to listOf("1", "q"),
        "w" to listOf("2", "w"),
        "e" to listOf("3", "é", "è", "ê", "ë", "€"),
        "r" to listOf("4", "r"),
        "t" to listOf("5", "þ"),
        "y" to listOf("6", "ý", "ÿ"),
        "u" to listOf("7", "ú", "ù", "û", "ü"),
        "i" to listOf("8", "í", "ì", "î", "ï"),
        "o" to listOf("9", "ó", "ò", "ô", "ö", "õ", "ø"),
        "p" to listOf("0", "p"),
        "a" to listOf("@", "á", "à", "â", "ä", "ã", "å", "æ"),
        "s" to listOf("#", "ß", "ś", "š"),
        "d" to listOf("$", "ð"),
        "f" to listOf("_"),
        "g" to listOf("&"),
        "h" to listOf("-"),
        "j" to listOf("+"),
        "k" to listOf("("),
        "l" to listOf(")"),
        "z" to listOf("*", "ž", "ź"),
        "x" to listOf("\""),
        "c" to listOf("'", "ç", "ć", "č"),
        "v" to listOf(":"),
        "b" to listOf(";"),
        "n" to listOf("!", "ñ", "ń"),
        "m" to listOf("?")
    )

    fun getLayout(
        mode: LayoutMode,
        variant: String = "QWERTY",
        languageCode: String = "en",
        showNumberRow: Boolean = false,
        showEmojiKey: Boolean = true,
        showLanguageKey: Boolean = true,
        showCommaKey: Boolean = true,
        showPeriodKey: Boolean = true,
        spacebarLabel: String = "English"
    ): KeyboardLayout {
        return when (mode) {
            LayoutMode.ALPHABET -> buildAlphabetLayout(
                variant = variant,
                languageCode = languageCode,
                showNumberRow = showNumberRow,
                showEmojiKey = showEmojiKey,
                showLanguageKey = showLanguageKey,
                showCommaKey = showCommaKey,
                showPeriodKey = showPeriodKey,
                spacebarLabel = spacebarLabel,
                secureMode = false
            )

            LayoutMode.SECURE_PASSWORD -> buildAlphabetLayout(
                variant = variant,
                languageCode = languageCode,
                showNumberRow = true,
                showEmojiKey = false,
                showLanguageKey = false,
                showCommaKey = true,
                showPeriodKey = true,
                spacebarLabel = "Secure Input",
                secureMode = true
            )

            LayoutMode.NUMERIC -> buildNumericLayout()
            LayoutMode.SYMBOLS -> buildSymbolsLayout(showEmojiKey, showLanguageKey, spacebarLabel)
            LayoutMode.SECONDARY_SYMBOLS -> buildSecondarySymbolsLayout(showEmojiKey, showLanguageKey, spacebarLabel)
            LayoutMode.TAMIL_NATIVE -> buildTamilNativeLayout(showNumberRow, showEmojiKey, showLanguageKey)
            LayoutMode.TAMIL_PHONETIC -> buildAlphabetLayout(
                variant = "QWERTY",
                languageCode = "ta",
                showNumberRow = showNumberRow,
                showEmojiKey = showEmojiKey,
                showLanguageKey = showLanguageKey,
                showCommaKey = showCommaKey,
                showPeriodKey = showPeriodKey,
                spacebarLabel = "தமிழ் Phonetic",
                secureMode = false,
                isTamilPhonetic = true
            )
        }
    }

    private fun buildAlphabetLayout(
        variant: String,
        languageCode: String,
        showNumberRow: Boolean,
        showEmojiKey: Boolean,
        showLanguageKey: Boolean,
        showCommaKey: Boolean,
        showPeriodKey: Boolean,
        spacebarLabel: String,
        secureMode: Boolean,
        isTamilPhonetic: Boolean = false
    ): KeyboardLayout {
        val (r1, r2, r3) = when (variant.uppercase()) {
            "QWERTZ" -> Triple(
                listOf("q", "w", "e", "r", "t", "z", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("y", "x", "c", "v", "b", "n", "m")
            )
            "AZERTY" -> Triple(
                listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
                listOf("w", "x", "c", "v", "b", "n")
            )
            else -> Triple(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("z", "x", "c", "v", "b", "n", "m")
            )
        }

        val tamilHints = if (isTamilPhonetic) {
            mapOf(
                "a" to "அ", "e" to "எ", "i" to "இ", "o" to "ஒ", "u" to "உ",
                "k" to "க", "g" to "ங", "c" to "ச", "j" to "ஜ", "t" to "ட",
                "n" to "ந", "p" to "ப", "m" to "ம", "y" to "ய", "r" to "ர",
                "l" to "ல", "v" to "வ", "z" to "ழ", "s" to "ஸ", "h" to "ஹ"
            )
        } else {
            emptyMap()
        }

        fun toKey(ch: String): KeySpec = KeySpec(
            label = ch,
            output = ch,
            shiftLabel = ch.uppercase(),
            shiftOutput = ch.uppercase(),
            alternates = if (secureMode) emptyList() else letterAlternates[ch].orEmpty(),
            hintLabel = tamilHints[ch] ?: letterAlternates[ch]?.firstOrNull()?.takeIf { it.firstOrNull()?.isDigit() == true },
            contentDescription = ch
        )

        val rows = mutableListOf<KeyboardRow>()
        if (showNumberRow) rows.add(numberRow)
        rows.add(KeyboardRow(r1.map(::toKey)))
        rows.add(KeyboardRow(r2.map(::toKey)))

        val row3Keys = mutableListOf<KeySpec>()
        row3Keys.add(
            KeySpec(
                label = "⇧",
                output = "",
                widthWeight = 1.45f,
                type = KeyType.SHIFT,
                contentDescription = "Shift"
            )
        )
        row3Keys.addAll(r3.map(::toKey))
        row3Keys.add(
            KeySpec(
                label = "⌫",
                output = "",
                widthWeight = 1.45f,
                type = KeyType.BACKSPACE,
                contentDescription = "Backspace"
            )
        )
        rows.add(KeyboardRow(row3Keys))

        rows.add(
            buildBottomRow(
                modeKeyLabel = "?123",
                modeKeyType = KeyType.MODE_NUMBER_SYMBOLS,
                showEmojiKey = showEmojiKey,
                showLanguageKey = showLanguageKey,
                showCommaKey = showCommaKey,
                showPeriodKey = showPeriodKey,
                spacebarLabel = spacebarLabel,
                secureMode = secureMode
            )
        )

        return KeyboardLayout(
            mode = if (secureMode) LayoutMode.SECURE_PASSWORD else if (isTamilPhonetic) LayoutMode.TAMIL_PHONETIC else LayoutMode.ALPHABET,
            rows = rows,
            languageCode = languageCode
        )
    }

    private fun buildNumericLayout(): KeyboardLayout {
        val rows = listOf(
            KeyboardRow(
                listOf(
                    KeySpec("+", "+", widthWeight = 0.85f, alternates = listOf("/")),
                    KeySpec("1", "1", widthWeight = 1.25f),
                    KeySpec("2", "2", widthWeight = 1.25f),
                    KeySpec("3", "3", widthWeight = 1.25f),
                    KeySpec("%", "%", widthWeight = 0.95f)
                )
            ),
            KeyboardRow(
                listOf(
                    KeySpec("-", "-", widthWeight = 0.85f),
                    KeySpec("4", "4", widthWeight = 1.25f),
                    KeySpec("5", "5", widthWeight = 1.25f),
                    KeySpec("6", "6", widthWeight = 1.25f),
                    KeySpec("␣", " ", widthWeight = 0.95f, type = KeyType.SPACE, contentDescription = "Space")
                )
            ),
            KeyboardRow(
                listOf(
                    KeySpec("*", "*", widthWeight = 0.85f, alternates = listOf("/")),
                    KeySpec("7", "7", widthWeight = 1.25f),
                    KeySpec("8", "8", widthWeight = 1.25f),
                    KeySpec("9", "9", widthWeight = 1.25f),
                    KeySpec("⌫", "", widthWeight = 0.95f, type = KeyType.BACKSPACE, contentDescription = "Backspace")
                )
            ),
            KeyboardRow(
                listOf(
                    KeySpec("ABC", "", widthWeight = 1.05f, type = KeyType.MODE_ALPHABET, contentDescription = "Letters"),
                    KeySpec(",", ",", widthWeight = 0.65f),
                    KeySpec("!?#", "", widthWeight = 0.85f, type = KeyType.MODE_NUMBER_SYMBOLS, contentDescription = "Symbols"),
                    KeySpec("0", "0", widthWeight = 1.25f, alternates = listOf("+")),
                    KeySpec("=", "=", widthWeight = 0.65f, alternates = listOf("/")),
                    KeySpec(".", ".", widthWeight = 0.65f),
                    KeySpec("→", "\n", widthWeight = 1.05f, type = KeyType.ENTER, contentDescription = "Enter")
                )
            )
        )
        return KeyboardLayout(LayoutMode.NUMERIC, rows)
    }

    private fun buildSymbolsLayout(
        showEmojiKey: Boolean,
        showLanguageKey: Boolean,
        spacebarLabel: String
    ): KeyboardLayout {
        val rows = listOf(
            numberRow,
            KeyboardRow(
                listOf("@", "#", "₹", "_", "&", "-", "+", "(", ")", "/").map {
                    KeySpec(it, it, alternates = when (it) {
                        "₹" -> listOf("$", "€", "£", "¥", "¢")
                        "-" -> listOf("–", "—", "•")
                        "+" -> listOf("±", "×", "÷")
                        else -> emptyList()
                    })
                }
            ),
            KeyboardRow(
                listOf(
                    KeySpec("=\\<", "", widthWeight = 1.45f, type = KeyType.MODE_SECONDARY_SYMBOLS, contentDescription = "More Symbols"),
                    KeySpec("*", "*"),
                    KeySpec("\"", "\"", alternates = listOf("“", "”")),
                    KeySpec("'", "'", alternates = listOf("‘", "’")),
                    KeySpec(":", ":"),
                    KeySpec(";", ";"),
                    KeySpec("!", "!", alternates = listOf("¡")),
                    KeySpec("?", "?", alternates = listOf("¿")),
                    KeySpec("⌫", "", widthWeight = 1.45f, type = KeyType.BACKSPACE, contentDescription = "Backspace")
                )
            ),
            KeyboardRow(
                listOf(
                    KeySpec("ABC", "", widthWeight = 1.35f, type = KeyType.MODE_ALPHABET, contentDescription = "Letters"),
                    KeySpec(",", ",", widthWeight = 0.85f),
                    KeySpec("1234", "", widthWeight = 0.95f, type = KeyType.MODE_NUMERIC_PAD, contentDescription = "Number Pad"),
                    KeySpec(spacebarLabel, " ", widthWeight = 4.0f, type = KeyType.SPACE, contentDescription = "Space"),
                    KeySpec(".", ".", widthWeight = 0.85f),
                    KeySpec("→", "\n", widthWeight = 1.45f, type = KeyType.ENTER, contentDescription = "Enter")
                )
            )
        )
        return KeyboardLayout(LayoutMode.SYMBOLS, rows)
    }

    private fun buildSecondarySymbolsLayout(
        showEmojiKey: Boolean,
        showLanguageKey: Boolean,
        spacebarLabel: String
    ): KeyboardLayout {
        val rows = listOf(
            KeyboardRow(listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "∆").map { KeySpec(it, it) }),
            KeyboardRow(listOf("₹", "£", "€", "¥", "¢", "^", "°", "=", "{", "}").map { KeySpec(it, it) }),
            KeyboardRow(
                listOf(
                    KeySpec("?123", "", widthWeight = 1.45f, type = KeyType.MODE_NUMBER_SYMBOLS, contentDescription = "Primary Symbols"),
                    KeySpec("\\", "\\"),
                    KeySpec("©", "©"),
                    KeySpec("®", "®"),
                    KeySpec("™", "™"),
                    KeySpec("→", "→", alternates = listOf("←", "↑", "↓", "↔")),
                    KeySpec("[", "["),
                    KeySpec("]", "]"),
                    KeySpec("⌫", "", widthWeight = 1.45f, type = KeyType.BACKSPACE, contentDescription = "Backspace")
                )
            ),
            buildBottomRow(
                modeKeyLabel = "ABC",
                modeKeyType = KeyType.MODE_ALPHABET,
                showEmojiKey = showEmojiKey,
                showLanguageKey = showLanguageKey,
                showCommaKey = true,
                showPeriodKey = true,
                spacebarLabel = spacebarLabel,
                secureMode = false
            )
        )
        return KeyboardLayout(LayoutMode.SECONDARY_SYMBOLS, rows)
    }

    private fun buildTamilNativeLayout(
        showNumberRow: Boolean,
        showEmojiKey: Boolean,
        showLanguageKey: Boolean
    ): KeyboardLayout {
        // Tamil99-inspired native layout with shift layer for vowels & grantha letters
        val r1 = listOf(
            KeySpec("ஆ", "ா", "ஆ", "ஆ"),
            KeySpec("ஈ", "ீ", "ஈ", "ஈ"),
            KeySpec("ஊ", "ூ", "ஊ", "ஊ"),
            KeySpec("ஐ", "ை", "ஐ", "ஐ"),
            KeySpec("ஏ", "ே", "ஏ", "ஏ"),
            KeySpec("ள", "ள", "ஸ", "ஸ"),
            KeySpec("ற", "ற", "ஷ", "ஷ"),
            KeySpec("ன", "ன", "ஜ", "ஜ"),
            KeySpec("ட", "ட", "ஹ", "ஹ"),
            KeySpec("ண", "ண", "க்ஷ", "க்ஷ")
        )
        val r2 = listOf(
            KeySpec("அ", "அ", "ஶ்ரீ", "ஶ்ரீ"),
            KeySpec("இ", "ி", "இ", "இ"),
            KeySpec("உ", "ு", "உ", "உ"),
            KeySpec("்", "்", "ஃ", "ஃ"),
            KeySpec("எ", "ெ", "எ", "எ"),
            KeySpec("க", "க", "க", "க"),
            KeySpec("ப", "ப", "ப", "ப"),
            KeySpec("ம", "ம", "ம", "ம"),
            KeySpec("த", "த", "த", "த"),
            KeySpec("ந", "ந", "ந", "ந")
        )
        val r3 = listOf(
            KeySpec("⇧", "", widthWeight = 1.25f, type = KeyType.SHIFT, contentDescription = "Shift"),
            KeySpec("ஒ", "ொ", "ஒ", "ஒ"),
            KeySpec("ஓ", "ோ", "ஓ", "ஓ"),
            KeySpec("ஔ", "ௌ", "ஔ", "ஔ"),
            KeySpec("ய", "ய", "ய", "ய"),
            KeySpec("ர", "ர", "ர", "ர"),
            KeySpec("ல", "ல", "ல", "ல"),
            KeySpec("வ", "வ", "வ", "வ"),
            KeySpec("ழ", "ழ", "ழ", "ழ"),
            KeySpec("ச", "ச", "ஞ", "ஞ"),
            KeySpec("⌫", "", widthWeight = 1.25f, type = KeyType.BACKSPACE, contentDescription = "Backspace")
        )

        val rows = mutableListOf<KeyboardRow>()
        if (showNumberRow) rows.add(numberRow)
        rows.add(KeyboardRow(r1))
        rows.add(KeyboardRow(r2))
        rows.add(KeyboardRow(r3))
        rows.add(
            buildBottomRow(
                modeKeyLabel = "?123",
                modeKeyType = KeyType.MODE_NUMBER_SYMBOLS,
                showEmojiKey = showEmojiKey,
                showLanguageKey = showLanguageKey,
                showCommaKey = true,
                showPeriodKey = true,
                spacebarLabel = "தமிழ்",
                secureMode = false
            )
        )
        return KeyboardLayout(LayoutMode.TAMIL_NATIVE, rows, languageCode = "ta")
    }

    private fun buildBottomRow(
        modeKeyLabel: String,
        modeKeyType: KeyType,
        showEmojiKey: Boolean,
        showLanguageKey: Boolean,
        showCommaKey: Boolean,
        showPeriodKey: Boolean,
        spacebarLabel: String,
        secureMode: Boolean
    ): KeyboardRow {
        val keys = mutableListOf<KeySpec>()
        keys.add(KeySpec(modeKeyLabel, "", widthWeight = 1.35f, type = modeKeyType, contentDescription = "Symbols"))
        if (showEmojiKey && !secureMode) {
            keys.add(KeySpec("☺", "", widthWeight = 1.0f, type = KeyType.EMOJI, contentDescription = "Emoji"))
        }
        if (showLanguageKey && !secureMode) {
            keys.add(KeySpec("🌐", "", widthWeight = 1.0f, type = KeyType.LANGUAGE, contentDescription = "Switch Language"))
        }
        if (showCommaKey) {
            keys.add(KeySpec(",", ",", widthWeight = 0.85f, alternates = listOf("⚙", "☺", "📋"), contentDescription = "Comma"))
        }
        keys.add(KeySpec(spacebarLabel, " ", widthWeight = 4.2f, type = KeyType.SPACE, contentDescription = "Space"))
        if (showPeriodKey) {
            keys.add(
                KeySpec(
                    ".",
                    ".",
                    widthWeight = 0.85f,
                    alternates = listOf("!", "?", ",", ":", ";", "\"", "'", "-"),
                    contentDescription = "Period"
                )
            )
        }
        keys.add(KeySpec("↵", "\n", widthWeight = 1.45f, type = KeyType.ENTER, contentDescription = "Enter"))
        return KeyboardRow(keys)
    }
}


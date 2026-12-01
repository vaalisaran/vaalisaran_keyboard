package com.neonglass.keyboard.language

import org.junit.Assert.assertEquals
import org.junit.Test

class TamilTransliteratorTest {

    @Test
    fun `transliterates common tamil words accurately`() {
        assertEquals("வணக்கம்", TamilTransliterator.transliterate("vanakkam"))
        assertEquals("தமிழ்", TamilTransliterator.transliterate("tamizh"))
        assertEquals("நன்றி", TamilTransliterator.transliterate("nandri"))
        assertEquals("அம்மா", TamilTransliterator.transliterate("amma"))
        assertEquals("எப்படி", TamilTransliterator.transliterate("eppadi"))
    }

    @Test
    fun `transliterates general consonant vowel combinations`() {
        assertEquals("க", TamilTransliterator.transliterate("ka"))
        assertEquals("கி", TamilTransliterator.transliterate("ki"))
        assertEquals("கு", TamilTransliterator.transliterate("ku"))
        assertEquals("க்", TamilTransliterator.transliterate("k"))
        assertEquals("அ", TamilTransliterator.transliterate("a"))
    }
}


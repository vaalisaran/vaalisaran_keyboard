package com.neonglass.keyboard.layouts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutProviderTest {

    @Test
    fun `qwerty layout has expected top row`() {
        val layout = KeyboardLayoutProvider.getLayout(LayoutMode.ALPHABET, variant = "QWERTY")
        assertEquals(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"), layout.rows[0].keys.map { it.label })
    }

    @Test
    fun `qwertz and azerty variants differ in row 1`() {
        val qwertz = KeyboardLayoutProvider.getLayout(LayoutMode.ALPHABET, variant = "QWERTZ")
        val azerty = KeyboardLayoutProvider.getLayout(LayoutMode.ALPHABET, variant = "AZERTY")
        assertEquals("z", qwertz.rows[0].keys[5].label)
        assertEquals("a", azerty.rows[0].keys[0].label)
    }

    @Test
    fun `secure password layout hides emoji and language keys`() {
        val secure = KeyboardLayoutProvider.getLayout(LayoutMode.SECURE_PASSWORD)
        val allTypes = secure.rows.flatMap { it.keys }.map { it.type }
        assertFalse(allTypes.contains(KeyType.EMOJI))
        assertFalse(allTypes.contains(KeyType.LANGUAGE))
        assertTrue(secure.rows[0].keys.size == 10) // includes number row
    }
}


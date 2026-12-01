package com.neonglass.keyboard.themes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ThemeSerializerTest {

    @Test
    fun `theme round trips through json serializer`() {
        val original = BuiltInThemes.cyanNeon
        val json = ThemeSerializer.exportToJson(original)
        val imported = ThemeSerializer.importFromJson(json)
        assertNotNull(imported)
        assertEquals(original.name, imported!!.name)
        assertEquals(original.accentColor, imported.accentColor)
        assertEquals(original.keyAppearanceStyle, imported.keyAppearanceStyle)
        assertEquals(original.backgroundType, imported.backgroundType)
    }
}


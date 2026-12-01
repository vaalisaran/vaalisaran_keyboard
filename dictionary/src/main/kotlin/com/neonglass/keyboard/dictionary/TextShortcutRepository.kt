package com.neonglass.keyboard.dictionary

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class TextShortcut(
    val abbreviation: String,
    val expansion: String
)

/**
 * Local-only Text Shortcuts / Custom Abbreviations repository.
 */
class TextShortcutRepository(context: Context) {

    private val file = File(context.applicationContext.filesDir, "text_shortcuts.txt")
    private val _shortcuts = MutableStateFlow<List<TextShortcut>>(emptyList())
    val shortcuts: StateFlow<List<TextShortcut>> = _shortcuts.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        if (!file.exists()) {
            _shortcuts.value = emptyList()
            return
        }
        _shortcuts.value = file.readLines().mapNotNull { line ->
            val parts = line.split("\t", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                TextShortcut(parts[0], parts[1])
            } else null
        }
    }

    fun addShortcut(abbreviation: String, expansion: String): Boolean {
        val abbr = abbreviation.trim().lowercase()
        val exp = expansion.trim()
        if (abbr.length < 2 || abbr.any(Char::isWhitespace) || exp.isEmpty()) return false
        val updated = _shortcuts.value.filterNot { it.abbreviation == abbr } + TextShortcut(abbr, exp)
        persist(updated)
        return true
    }

    fun removeShortcut(abbreviation: String) {
        persist(_shortcuts.value.filterNot { it.abbreviation == abbreviation })
    }

    fun findExpansion(token: String): String? =
        _shortcuts.value.firstOrNull { it.abbreviation.equals(token, ignoreCase = true) }?.expansion

    fun clearAll() {
        if (file.exists()) file.delete()
        _shortcuts.value = emptyList()
    }

    private fun persist(list: List<TextShortcut>) {
        val sorted = list.sortedBy { it.abbreviation }
        file.writeText(sorted.joinToString("\n") { "${it.abbreviation}\t${it.expansion.replace("\n", " ")}" })
        _shortcuts.value = sorted
    }
}


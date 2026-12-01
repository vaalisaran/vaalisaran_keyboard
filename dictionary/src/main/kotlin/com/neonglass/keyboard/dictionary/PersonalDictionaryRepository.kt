package com.neonglass.keyboard.dictionary

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Local-only Personal Dictionary repository.
 * - No network sync, no automatic background collection of typed words by default.
 * - Words are stored in app-private filesDir only when explicitly added by the user
 *   or when opt-in personalized learning is enabled.
 */
class PersonalDictionaryRepository(context: Context) {

    private val file = File(context.applicationContext.filesDir, "personal_dictionary.txt")
    private val _words = MutableStateFlow<List<String>>(emptyList())
    val words: StateFlow<List<String>> = _words.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        if (!file.exists()) {
            _words.value = emptyList()
            return
        }
        val loaded = file.readLines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
        _words.value = loaded
    }

    fun addWord(word: String): Boolean {
        val clean = word.trim()
        if (clean.length < 2 || clean.any { it.isWhitespace() }) return false
        val current = _words.value.toMutableList()
        if (current.any { it.equals(clean, ignoreCase = false) }) return false
        current.add(clean)
        persist(current)
        return true
    }

    fun removeWord(word: String) {
        val updated = _words.value.filterNot { it == word }
        persist(updated)
    }

    fun importWords(rawText: String): Int {
        val incoming = rawText.split(Regex("[\\r\\n,;]+"))
            .map { it.trim() }
            .filter { it.length >= 2 && !it.any(Char::isWhitespace) }
        val merged = (_words.value + incoming).distinct()
        val addedCount = merged.size - _words.value.size
        if (addedCount > 0) persist(merged)
        return addedCount
    }

    fun exportWords(): String = _words.value.joinToString(separator = "\n")

    fun clearAll() {
        if (file.exists()) file.delete()
        _words.value = emptyList()
    }

    private fun persist(list: List<String>) {
        val sorted = list.distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)
        file.writeText(sorted.joinToString("\n"))
        _words.value = sorted
    }
}


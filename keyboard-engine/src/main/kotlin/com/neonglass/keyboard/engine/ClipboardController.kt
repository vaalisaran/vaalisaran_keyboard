package com.neonglass.keyboard.engine

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class ClipboardEntry(
    val id: String,
    val text: String,
    val createdAtMs: Long,
    val pinned: Boolean = false
)

/**
 * Privacy-first, zero-history, single-item manual clipboard controller.
 * - Never writes clipboard data to disk (deletes any legacy history files on init).
 * - Never registers a background OnPrimaryClipChangedListener.
 * - Reads system clipboard ONLY on explicit user action when enabled and not in Privacy/Password mode.
 * - Keeps ONLY the latest 1 item in memory; previous items are immediately discarded.
 */
class ClipboardController(context: Context) {

    private val appContext = context.applicationContext
    private val encryptedHistoryFile = File(appContext.filesDir, "clipboard_history.enc")
    private val legacyPlainFile = File(appContext.filesDir, "clipboard_history.txt")

    private val _entries = MutableStateFlow<List<ClipboardEntry>>(emptyList())
    val entries: StateFlow<List<ClipboardEntry>> = _entries.asStateFlow()

    init {
        // Guarantee zero persisted clipboard history on disk
        if (encryptedHistoryFile.exists()) encryptedHistoryFile.delete()
        if (legacyPlainFile.exists()) legacyPlainFile.delete()
    }

    fun readCurrentClipboardManually(
        privacyState: EffectivePrivacyState,
        saveToHistory: Boolean,
        maxEntries: Int,
        expirationMinutes: Int
    ): String? {
        if (!privacyState.clipboardAllowed) return null
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null

        val isMarkedSensitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
        } else {
            false
        }

        val text = clip.getItemAt(0).coerceToText(appContext)?.toString()?.trim()
        if (text.isNullOrEmpty()) return null

        val isLikelyOtp = text.length in 4..8 && text.all(Char::isDigit)
        if (!isMarkedSensitive && !isLikelyOtp) {
            // Keep ONLY the single latest item in memory; discard all older items immediately
            _entries.value = listOf(
                ClipboardEntry(
                    id = "${System.currentTimeMillis()}",
                    text = text,
                    createdAtMs = System.currentTimeMillis(),
                    pinned = false
                )
            )
        } else {
            _entries.value = emptyList()
        }
        return text
    }

    fun clearSystemClipboard(): Boolean {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cm.clearPrimaryClip()
            } else {
                cm.setPrimaryClip(ClipData.newPlainText("", ""))
            }
            true
        }.getOrDefault(false)
    }

    fun pruneExpired(expirationMinutes: Int) {
        if (expirationMinutes <= 0) return
        val cutoff = System.currentTimeMillis() - expirationMinutes * 60_000L
        val filtered = _entries.value.filter { it.createdAtMs >= cutoff }
        if (filtered.size != _entries.value.size) {
            _entries.value = filtered
        }
    }

    fun togglePin(id: String) {
        // No-op: single-item zero-history mode never pins old items
    }

    fun deleteEntry(id: String) {
        _entries.value = _entries.value.filterNot { it.id == id }
    }

    fun clearAll() {
        _entries.value = emptyList()
        if (encryptedHistoryFile.exists()) encryptedHistoryFile.delete()
        if (legacyPlainFile.exists()) legacyPlainFile.delete()
    }
}

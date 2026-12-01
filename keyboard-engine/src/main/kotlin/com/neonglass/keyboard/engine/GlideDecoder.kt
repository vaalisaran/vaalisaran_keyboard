package com.neonglass.keyboard.engine

import com.neonglass.keyboard.dictionary.BuiltInDictionaries
import kotlin.math.hypot

data class KeyBounds(
    val label: String,
    val centerX: Float,
    val centerY: Float
)

data class GlidePoint(
    val x: Float,
    val y: Float
)

/**
 * Offline geometric glide/swipe typing decoder.
 * Matches swipe path start/end key proximity and intermediate key hits against the
 * built-in offline English dictionary.
 *
 * Implementation status: Modular geometric dictionary matcher (offline, no neural LM).
 */
class GlideDecoder {

    fun decodePath(
        points: List<GlidePoint>,
        keyBounds: List<KeyBounds>,
        maxResults: Int = 3
    ): List<String> {
        if (points.size < 4 || keyBounds.isEmpty()) return emptyList()

        // Map swipe trajectory to a deduplicated sequence of nearest keys
        val hitSequence = mutableListOf<String>()
        for (pt in points) {
            val nearest = keyBounds.minByOrNull { hypot(it.centerX - pt.x, it.centerY - pt.y) }
                ?: continue
            val ch = nearest.label.lowercase()
            if (ch.length == 1 && ch[0].isLetter() && hitSequence.lastOrNull() != ch) {
                hitSequence.add(ch)
            }
        }
        if (hitSequence.size < 2) return emptyList()

        val startKey = hitSequence.first()
        val endKey = hitSequence.last()
        val sequenceStr = hitSequence.joinToString("")

        return BuiltInDictionaries.englishWords
            .asSequence()
            .filter { (word, _) ->
                val lower = word.lowercase()
                lower.length >= 2 &&
                    lower.first().toString() == startKey &&
                    lower.last().toString() == endKey &&
                    isSubsequenceMatch(lower, sequenceStr)
            }
            .sortedByDescending { (word, freq) ->
                freq - kotlin.math.abs(word.length - sequenceStr.length) * 40
            }
            .map { it.first }
            .distinct()
            .take(maxResults)
            .toList()
    }

    private fun isSubsequenceMatch(word: String, path: String): Boolean {
        var pIdx = 0
        for (ch in word) {
            while (pIdx < path.length && path[pIdx] != ch) {
                pIdx++
            }
            if (pIdx >= path.length) return false
            pIdx++
        }
        return true
    }
}


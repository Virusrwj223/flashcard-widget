package com.example.hanziwallpaper.data

import java.text.Normalizer

private val spaces = Regex("\\s+")
internal fun normalized(text: String) =
    Normalizer.normalize(text.trim(), Normalizer.Form.NFC).replace(spaces, " ").lowercase()

private fun String.parts() = split(" · ").map { it.trim() }.filter { it.isNotEmpty() }

private fun mergeText(first: String, second: String): String =
    (first.parts() + second.parts()).distinctBy(::normalized).joinToString(" · ")

internal fun WordEntry.combine(incoming: WordEntry, replace: Boolean = false): WordEntry {
    val merged = mergeText(translation, incoming.translation)
    val unchanged = normalized(merged) == normalized(translation)
    return copy(
        translation = when {
            unchanged -> translation
            replace -> incoming.translation
            else -> merged
        },
        pronunciation = pronunciation.ifBlank { incoming.pronunciation },
    )
}

// Collapse pre-existing duplicates without discarding distinct translations or readings.
internal fun consolidate(words: List<WordEntry>): List<WordEntry> {
    val unique = linkedMapOf<Pair<String, String>, WordEntry>()
    for (word in words) {
        val old = unique[word.identity]
        unique[word.identity] = old?.combine(word)?.copy(
            pronunciation = mergeText(old.pronunciation, word.pronunciation),
            enabled = old.enabled || word.enabled,
        ) ?: word
    }
    return unique.values.toList()
}

internal data class CardChange(
    val incoming: WordEntry,
    val previous: WordEntry?,
    val result: WordEntry,
    val conflict: Boolean,
)

internal data class CardChanges(
    val words: List<WordEntry>,
    val changes: List<CardChange>,
    val added: Int,
    val duplicates: Int,
    val updated: Int,
)

internal fun planChanges(
    saved: List<WordEntry>,
    incoming: List<WordEntry>,
    replaceIds: Set<String> = emptySet(),
): CardChanges {
    val original = saved.associateBy { it.identity }
    val result = original.toMutableMap()
    val changes = mutableListOf<CardChange>()
    for (entry in incoming) {
        val previous = result[entry.identity]
        val merged = previous?.combine(entry) ?: entry
        if (merged == previous) continue
        val conflict = previous != null && merged.translation != previous.translation
        val next = if (previous != null && conflict && entry.id in replaceIds) {
            previous.combine(entry, replace = true)
        } else merged
        changes += CardChange(entry, previous, next, conflict)
        result[entry.identity] = next
    }
    return CardChanges(
        words = result.values.toList(),
        changes = changes,
        added = result.size - original.size,
        duplicates = incoming.size - changes.size,
        updated = original.count { (key, value) -> result[key] != value },
    )
}

// Editing into a different existing card consumes the edited row only after confirmation.
internal fun applyEdit(saved: List<WordEntry>, word: WordEntry, replace: Boolean): List<WordEntry> {
    val target = saved.find { it.id != word.id && it.identity == word.identity }
    if (target == null) return saved.map { if (it.id == word.id) word else it }
    return saved.filterNot { it.id == word.id }.map {
        if (it.id == target.id) it.combine(word, replace) else it
    }
}

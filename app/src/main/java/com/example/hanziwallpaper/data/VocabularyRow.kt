package com.example.hanziwallpaper.data

import java.util.UUID

internal data class VocabularyRow(
    val term: String,
    val translation: String,
    val pronunciation: String = "",
) {
    val incomplete get() = term.isBlank() || translation.isBlank()
    val empty get() = term.isBlank() && translation.isBlank()

    fun fill(generated: VocabularyRow) = copy(
        term = term.ifBlank { generated.term },
        translation = translation.ifBlank { generated.translation },
        pronunciation = pronunciation.ifBlank { generated.pronunciation },
    )
}

internal data class Suggestion(val card: WordEntry, val generated: List<String>)

internal fun prepareCards(
    rows: List<VocabularyRow>,
    languages: Languages,
    complete: (Map<Int, VocabularyRow>) -> Map<Int, VocabularyRow>,
): List<Suggestion> {
    val extracted = rows.filterNot { it.empty }.take(50)
    val needsHint = languages.hint != null
    val missing = extracted.withIndex().filter {
        it.value.incomplete || (needsHint && it.value.pronunciation.isBlank())
    }.associate { it.index to it.value }
    val replacements = if (missing.isEmpty()) emptyMap() else complete(missing)
    return extracted.mapIndexedNotNull { index, original ->
        val filled = replacements[index]?.let(original::fill) ?: original
        val row = if (needsHint) filled else filled.copy(pronunciation = original.pronunciation)
        if (row.incomplete) return@mapIndexedNotNull null
        val generated = buildList {
            if (original.pronunciation.isBlank() && row.pronunciation.isNotBlank()) add("pronunciation")
            if (original.term.isBlank()) add("word")
            if (original.translation.isBlank()) add("translation")
        }
        Suggestion(
            WordEntry(
                id = UUID.randomUUID().toString(),
                term = row.term,
                translation = row.translation,
                pronunciation = row.pronunciation,
                languages = languages,
            ),
            generated,
        )
    }.sortedBy { it.generated.size }
}

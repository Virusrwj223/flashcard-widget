package com.example.hanziwallpaper.data

import java.util.Locale

// Recognise stored names, native names and common regional variants.
private val codes by lazy {
    buildMap {
        for (code in Locale.getISOLanguages()) {
            val locale = Locale.forLanguageTag(code)
            put(locale.getDisplayLanguage(Locale.ENGLISH).lowercase(), locale.language)
            put(locale.getDisplayLanguage(locale).lowercase(), locale.language)
            put(code, locale.language)
        }
        putAll(mapOf(
            "mandarin" to "zh", "mandarin chinese" to "zh", "中文" to "zh", "汉语" to "zh",
            "simplified chinese" to "zh-CN", "chinese (simplified)" to "zh-CN",
            "traditional chinese" to "zh-TW", "chinese (traditional)" to "zh-TW",
            "cantonese" to "yue", "yue" to "yue", "filipino" to "fil", "fil" to "fil",
            "brazilian portuguese" to "pt-BR", "american english" to "en-US",
            "british english" to "en-GB", "farsi" to "fa",
            "portuguese (portugal)" to "pt-PT", "spanish (mexico)" to "es-MX",
            "french (canada)" to "fr-CA", "english (singapore)" to "en-SG",
        ))
    }
}

internal fun languageCode(name: String): String? {
    val value = name.trim().lowercase().replace('_', '-')
    codes[value]?.let { return it }
    val locale = Locale.forLanguageTag(value)
    if ('-' !in value || locale.language !in codes || locale.country.isEmpty() && locale.script.isEmpty()) return null
    return locale.toLanguageTag()
}

internal data class LanguageOption(val code: String, val name: String, val terms: List<String>) {
    val value get() = if (languageCode(name) == code) name else code
}

private val accents = Regex("\\p{Mn}+")
private fun searchKey(text: String) = java.text.Normalizer.normalize(
    text.lowercase().trim().replace('_', '-'), java.text.Normalizer.Form.NFD
).replace(accents, "")

private val options by lazy {
    codes.entries.groupBy({ it.value }, { it.key }).map { (code, aliases) ->
        val locale = Locale.forLanguageTag(code)
        val name = when (code) {
            "zh-TW" -> "Traditional Chinese"
            "zh-CN" -> "Simplified Chinese"
            "yue" -> "Cantonese"
            else -> locale.getDisplayName(Locale.ENGLISH)
        }
        LanguageOption(code, name, (aliases + name + code).map(::searchKey).distinct())
    }.sortedBy { it.name }
}

// Bounded Levenshtein distance. Never turn a search query into a saved value.
private fun distance(query: String, term: String, limit: Int): Int {
    if (kotlin.math.abs(query.length - term.length) > limit) return limit + 1
    val costs = IntArray(term.length + 1) { it }
    for (i in query.indices) {
        var diagonal = costs[0]
        costs[0] = i + 1
        for (j in term.indices) {
            val up = costs[j + 1]
            costs[j + 1] = minOf(up + 1, costs[j] + 1, diagonal + if (query[i] == term[j]) 0 else 1)
            diagonal = up
        }
        if (costs.minOrNull()!! > limit) return limit + 1
    }
    return costs.last()
}

internal fun searchLanguages(text: String): List<LanguageOption> {
    val query = searchKey(text)
    if (query.isEmpty()) return options
    val limit = when {
        query.length < 3 -> 0
        query.length < 5 -> 1
        else -> 2
    }
    return options.mapNotNull { option ->
        val rank = option.terms.minOf { term ->
            when {
                query == term -> 0
                term.startsWith(query) -> 1
                query in term -> 2
                limit == 0 -> 99
                else -> distance(query, term, limit).let { if (it <= limit) 2 + it else 99 }
            }
        }
        if (rank == 99) null else rank to option
    }.sortedBy { it.first }.map { it.second }
}

private val hints = mapOf(
    "zh" to "Pinyin with tone marks", "yue" to "Jyutping", "ja" to "Hepburn romaji",
    "ko" to "Revised Romanization", "ar" to "Arabic romanization with vowels",
    "ru" to "Russian romanization", "th" to "Thai romanization with tones",
    "hi" to "Hindi romanization", "el" to "Greek romanization", "he" to "Hebrew romanization",
    "fa" to "Persian romanization", "uk" to "Ukrainian romanization", "bn" to "Bengali romanization",
    "ta" to "Tamil romanization", "ur" to "Urdu romanization", "te" to "Telugu romanization",
    "my" to "Burmese romanization", "km" to "Khmer romanization", "lo" to "Lao romanization",
)

internal val Languages.hint: String?
    get() {
        val code = languageCode(from) ?: return null
        if ("-Latn" in code) return null
        return hints[code.substringBefore('-')]
    }

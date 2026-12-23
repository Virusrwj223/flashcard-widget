package com.example.hanziwallpaper.ui

import android.icu.text.Transliterator
import android.icu.util.ULocale
import android.os.Build
import com.example.hanziwallpaper.data.Languages
import com.example.hanziwallpaper.data.hint
import com.example.hanziwallpaper.data.languageCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun badge(name: String): String {
    val code = languageCode(name) ?: return "🌐 ${name.trim()}"
    val locale = ULocale.forLanguageTag(code)
    val region = locale.country.ifEmpty {
        when (code) {
            "zh-Hant" -> "TW"
            "en" -> "GB"
            "pt" -> "PT"
            "yue" -> "HK"
            else -> ULocale.addLikelySubtags(locale).country
        }
    }
    val flag = if (region.length == 2 && region.all { it in 'A'..'Z' }) {
        region.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
    } else "🌐"
    return "$flag ${code.uppercase()}"
}

internal val Languages.badges get() = "${badge(from)} → ${badge(to)}"

internal suspend fun offlineHint(pair: Languages, term: String): String {
    if (pair.hint == null || Build.VERSION.SDK_INT < 29) return ""
    val transform = when (languageCode(pair.from)?.substringBefore('-')) {
        "zh" -> "Han-Latin"
        "ja" -> "Hiragana-Katakana; Katakana-Latin"
        "ko" -> "Hangul-Latin"
        "yue" -> return "" // Han-Latin produces Mandarin readings.
        else -> "Any-Latin"
    }
    return withContext(Dispatchers.Default) {
        runCatching { Transliterator.getInstance(transform).transliterate(term).trim() }
            .getOrNull()?.takeIf { result ->
                result.isNotBlank() && result != term && result.none {
                    it.isLetter() && Character.UnicodeScript.of(it.code) != Character.UnicodeScript.LATIN
                }
            }.orEmpty()
    }
}

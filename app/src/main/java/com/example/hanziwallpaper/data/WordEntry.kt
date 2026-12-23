package com.example.hanziwallpaper.data

data class Languages(val from: String, val to: String) {
    internal val recognized get() = languageCode(from) != null && languageCode(to) != null
    val label get() = "$from → $to"
    internal val sourceKey = languageCode(from) ?: from.trim().lowercase()
    val key = sourceKey + "\n" + (languageCode(to) ?: to.trim().lowercase())

    companion object {
        val legacy = Languages("Chinese", "English")
    }
}

data class WordEntry(
    val id: String,
    val term: String,
    val pronunciation: String,
    val translation: String,
    val enabled: Boolean = true,
    val languages: Languages = Languages.legacy,
) {
    val identity = languages.key to normalized(term)
}

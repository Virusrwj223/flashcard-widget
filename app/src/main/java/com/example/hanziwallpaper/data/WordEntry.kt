package com.example.hanziwallpaper.data

data class WordEntry(
    val id: String,
    val hanzi: String,
    val pinyin: String,
    val meaning: String,
    val enabled: Boolean = true,
)

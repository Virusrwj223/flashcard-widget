package com.example.hanziwallpaper.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WordRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val _words = MutableStateFlow(loadWords(preferences))
    val words: StateFlow<List<WordEntry>> = _words.asStateFlow()

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == WORDS_KEY) {
                _words.value = loadWords(preferences)
            }
        }

    init {
        if (!preferences.contains(WORDS_KEY)) {
            saveWords(preferences, sampleWords())
        }
        _words.value = loadWords(preferences)
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

    fun add(hanzi: String, pinyin: String, meaning: String) {
        val newWord = WordEntry(
            id = UUID.randomUUID().toString(),
            hanzi = hanzi.trim(),
            pinyin = pinyin.trim(),
            meaning = meaning.trim(),
            enabled = true,
        )
        saveWords(preferences, _words.value + newWord)
    }

    fun update(word: WordEntry) {
        val updated = _words.value.map { existing ->
            if (existing.id == word.id) word else existing
        }
        saveWords(preferences, updated)
    }

    fun delete(wordId: String) {
        saveWords(preferences, _words.value.filterNot { it.id == wordId })
    }

    companion object {
        const val PREFERENCES_NAME = "hanzi_wallpaper_preferences"
        const val WORDS_KEY = "custom_words_json"

        fun loadEnabledWords(context: Context): List<WordEntry> {
            val preferences = context.applicationContext.getSharedPreferences(
                PREFERENCES_NAME,
                Context.MODE_PRIVATE,
            )
            return loadWords(preferences).filter { it.enabled }
        }

        private fun loadWords(preferences: SharedPreferences): List<WordEntry> {
            val rawJson = preferences.getString(WORDS_KEY, null) ?: return emptyList()
            return runCatching {
                val array = JSONArray(rawJson)
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.getJSONObject(index)
                        add(
                            WordEntry(
                                id = item.getString("id"),
                                hanzi = item.getString("hanzi"),
                                pinyin = item.getString("pinyin"),
                                meaning = item.getString("meaning"),
                                enabled = item.optBoolean("enabled", true),
                            )
                        )
                    }
                }
            }.getOrElse { emptyList() }
        }

        private fun saveWords(preferences: SharedPreferences, words: List<WordEntry>) {
            val array = JSONArray()
            words.forEach { word ->
                array.put(
                    JSONObject()
                        .put("id", word.id)
                        .put("hanzi", word.hanzi)
                        .put("pinyin", word.pinyin)
                        .put("meaning", word.meaning)
                        .put("enabled", word.enabled)
                )
            }
            preferences.edit().putString(WORDS_KEY, array.toString()).apply()
        }

        private fun sampleWords(): List<WordEntry> = listOf(
            WordEntry(
                id = UUID.randomUUID().toString(),
                hanzi = "认识",
                pinyin = "rènshi",
                meaning = "to know; to recognise",
            ),
            WordEntry(
                id = UUID.randomUUID().toString(),
                hanzi = "帮助",
                pinyin = "bāngzhù",
                meaning = "to help; assistance",
            ),
            WordEntry(
                id = UUID.randomUUID().toString(),
                hanzi = "需要",
                pinyin = "xūyào",
                meaning = "to need; to require",
            ),
            WordEntry(
                id = UUID.randomUUID().toString(),
                hanzi = "当然",
                pinyin = "dāngrán",
                meaning = "of course; certainly",
            ),
        )
    }
}

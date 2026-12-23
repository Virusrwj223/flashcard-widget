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

    private val _selection = MutableStateFlow(selectedKey(preferences))
    val selection = _selection.asStateFlow()

    fun select(pair: Languages?) {
        _selection.value = pair?.key
        preferences.edit().putString(PAIR_KEY, pair?.key).apply()
    }

    fun importWords(entries: List<WordEntry>, replaceIds: Set<String> = emptySet()) {
        val plan = planChanges(_words.value, entries, replaceIds)
        if (plan.words == _words.value) return
        saveWords(preferences, plan.words)
        select(entries.first().languages)
    }

    fun update(word: WordEntry, replace: Boolean = false) {
        saveWords(preferences, applyEdit(_words.value, word, replace))
        if (_selection.value != null) select(word.languages)
    }

    fun delete(wordId: String) {
        val remaining = _words.value.filterNot { it.id == wordId }
        saveWords(preferences, remaining)
        if (remaining.none { it.languages.key == _selection.value }) select(null)
    }

    companion object {
        const val PREFERENCES_NAME = "hanzi_wallpaper_preferences"
        const val PAIR_KEY = "selected_languages"
        const val WORDS_KEY = "custom_words_json"

        // Older selections used the two full names separated by a newline.
        private fun selectedKey(preferences: SharedPreferences): String? {
            val saved = preferences.getString(PAIR_KEY, null) ?: return null
            return Languages(saved.substringBefore('\n'), saved.substringAfter('\n')).key
        }

        fun loadEnabledWords(context: Context): List<WordEntry> {
            val preferences = context.applicationContext.getSharedPreferences(
                PREFERENCES_NAME,
                Context.MODE_PRIVATE,
            )
            val selected = selectedKey(preferences)
            return loadWords(preferences).filter {
                it.enabled && (selected == null || it.languages.key == selected)
            }
        }

        private fun loadWords(preferences: SharedPreferences): List<WordEntry> {
            val rawJson = preferences.getString(WORDS_KEY, null) ?: return emptyList()
            return runCatching {
                val array = JSONArray(rawJson)
                val stored = buildList {
                    for (index in 0 until array.length()) {
                        val item = array.getJSONObject(index)
                        add(
                            WordEntry(
                                id = item.getString("id"),
                                term = item.getString("hanzi"),
                                pronunciation = item.optString("pinyin", ""),
                                translation = item.optString("translation").ifBlank { item.optString("meaning") },
                                languages = Languages(
                                    item.optString("from", Languages.legacy.from),
                                    item.optString("to", Languages.legacy.to),
                                ),
                                enabled = item.optBoolean("enabled", true),
                            )
                        )
                    }
                }
                consolidate(stored)
            }.getOrElse { emptyList() }
        }

        private fun saveWords(preferences: SharedPreferences, words: List<WordEntry>) {
            val array = JSONArray()
            words.forEach { word ->
                array.put(
                    JSONObject()
                        .put("id", word.id)
                        .put("hanzi", word.term)
                        .put("pinyin", word.pronunciation)
                        .put("translation", word.translation)
                        .put("from", word.languages.from)
                        .put("to", word.languages.to)
                        .put("enabled", word.enabled)
                )
            }
            preferences.edit().putString(WORDS_KEY, array.toString()).apply()
        }

        private fun sampleWords(): List<WordEntry> = listOf(
            WordEntry(
                id = UUID.randomUUID().toString(),
                term = "认识",
                pronunciation = "rènshi",
                translation = "to know; to recognise",
            ),
            WordEntry(
                id = UUID.randomUUID().toString(),
                term = "帮助",
                pronunciation = "bāngzhù",
                translation = "to help; assistance",
            ),
            WordEntry(
                id = UUID.randomUUID().toString(),
                term = "需要",
                pronunciation = "xūyào",
                translation = "to need; to require",
            ),
            WordEntry(
                id = UUID.randomUUID().toString(),
                term = "当然",
                pronunciation = "dāngrán",
                translation = "of course; certainly",
            ),
        )
    }
}

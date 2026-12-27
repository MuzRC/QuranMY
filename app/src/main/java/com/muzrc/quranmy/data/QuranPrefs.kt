package com.muzrc.quranmy.data

import android.content.Context
import android.content.SharedPreferences
import com.muzrc.quranmy.model.AyahBookmark
import org.json.JSONArray
import org.json.JSONObject

class QuranPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var isKidsMode: Boolean
        get() = prefs.getBoolean(KEY_KIDS_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_KIDS_MODE, value).apply()

    var showRumi: Boolean
        get() = prefs.getBoolean(KEY_SHOW_RUMI, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_RUMI, value).apply()

    var arabicFontSizeSp: Int
        get() = prefs.getInt(KEY_ARABIC_FONT_SP, 26).coerceIn(20, 42)
        set(value) = prefs.edit().putInt(KEY_ARABIC_FONT_SP, value.coerceIn(20, 42)).apply()

    var selectedQariId: String
        get() = prefs.getString(KEY_QARI_ID, "alafasy") ?: "alafasy"
        set(value) = prefs.edit().putString(KEY_QARI_ID, value).apply()

    var audioSpeed: Float
        get() = prefs.getFloat(KEY_AUDIO_SPEED, 1.0f).let { if (it < 0.9f) 0.75f else 1.0f }
        set(value) = prefs.edit().putFloat(KEY_AUDIO_SPEED, if (value < 0.9f) 0.75f else 1.0f).apply()

    var audioRepeatMode: String
        get() = prefs.getString(KEY_AUDIO_REPEAT, "off") ?: "off"
        set(value) = prefs.edit().putString(KEY_AUDIO_REPEAT, value).apply()

    // --- Peringatan Bacaan Harian (Fasa 5) ---

    var isDailyReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMINDER_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_REMINDER_ENABLED, value).apply()

    var reminderHour: Int
        get() = prefs.getInt(KEY_REMINDER_HOUR, 20).coerceIn(0, 23)
        set(value) = prefs.edit().putInt(KEY_REMINDER_HOUR, value.coerceIn(0, 23)).apply()

    var reminderMinute: Int
        get() = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
        set(value) = prefs.edit().putInt(KEY_REMINDER_MINUTE, value.coerceIn(0, 59)).apply()

    private fun profilePrefix(): String = if (isKidsMode) "kids_" else "adult_"

    fun getLastReadSurah(): Int {
        return prefs.getInt(profilePrefix() + KEY_LAST_SURAH, 1).coerceIn(1, 114)
    }

    fun getLastReadAyah(): Int {
        return prefs.getInt(profilePrefix() + KEY_LAST_AYAH, 1).coerceAtLeast(1)
    }

    fun setLastRead(surahNumber: Int, ayahNumber: Int) {
        prefs.edit()
            .putInt(profilePrefix() + KEY_LAST_SURAH, surahNumber.coerceIn(1, 114))
            .putInt(profilePrefix() + KEY_LAST_AYAH, ayahNumber.coerceAtLeast(1))
            .apply()
    }

    fun getTotalReadAyahs(): Int {
        return prefs.getInt(profilePrefix() + KEY_TOTAL_READ_AYAHS, 0)
            .coerceIn(0, SurahCatalog.TOTAL_QURAN_AYAHS)
    }

    fun getSurahProgressPercent(surahNumber: Int): Int {
        return prefs.getInt(profilePrefix() + "surah_pct_$surahNumber", 0).coerceIn(0, 100)
    }

    fun getPinnedSurahs(): Set<Int> {
        val raw = prefs.getStringSet(profilePrefix() + KEY_PINNED_SURAHS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun togglePinnedSurah(surahNumber: Int): Boolean {
        val current = getPinnedSurahs().toMutableSet()
        val added = if (current.contains(surahNumber)) {
            current.remove(surahNumber)
            false
        } else {
            current.add(surahNumber)
            true
        }
        prefs.edit()
            .putStringSet(profilePrefix() + KEY_PINNED_SURAHS, current.map { it.toString() }.toSet())
            .apply()
        return added
    }

    // --- Penanda Ayat (Bookmark Ayat mengikut Profil) ---

    fun getAyahBookmarks(): List<AyahBookmark> {
        val raw = prefs.getString(profilePrefix() + KEY_AYAH_BOOKMARKS, null) ?: return emptyList()
        val result = mutableListOf<AyahBookmark>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val s = obj.optInt("s", 0)
                val a = obj.optInt("a", 0)
                if (s in 1..114 && a >= 1) {
                    result.add(
                        AyahBookmark(
                            surahNumber = s,
                            ayahNumber = a,
                            surahName = obj.optString("n", SurahCatalog.getSurahByNumber(s).rumiName),
                            snippet = obj.optString("t", ""),
                            timestamp = obj.optLong("ts", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return result.sortedByDescending { it.timestamp }
    }

    fun getBookmarkedAyahKeys(): Set<String> {
        return getAyahBookmarks().map { "${it.surahNumber}:${it.ayahNumber}" }.toSet()
    }

    fun isAyahBookmarked(surahNumber: Int, ayahNumber: Int): Boolean {
        return getAyahBookmarks().any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
    }

    fun toggleAyahBookmark(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        snippet: String
    ): Boolean {
        val current = getAyahBookmarks().toMutableList()
        val existingIdx = current.indexOfFirst {
            it.surahNumber == surahNumber && it.ayahNumber == ayahNumber
        }
        val added = if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            false
        } else {
            val cleanSnippet = snippet.trim().take(140)
            current.add(
                0,
                AyahBookmark(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahName = surahName,
                    snippet = cleanSnippet,
                    timestamp = System.currentTimeMillis()
                )
            )
            true
        }
        saveAyahBookmarks(current)
        return added
    }

    fun removeAyahBookmark(surahNumber: Int, ayahNumber: Int) {
        val current = getAyahBookmarks().filterNot {
            it.surahNumber == surahNumber && it.ayahNumber == ayahNumber
        }
        saveAyahBookmarks(current)
    }

    private fun saveAyahBookmarks(list: List<AyahBookmark>) {
        val arr = JSONArray()
        for (bm in list) {
            val obj = JSONObject().apply {
                put("s", bm.surahNumber)
                put("a", bm.ayahNumber)
                put("n", bm.surahName)
                put("t", bm.snippet)
                put("ts", bm.timestamp)
            }
            arr.put(obj)
        }
        prefs.edit()
            .putString(profilePrefix() + KEY_AYAH_BOOKMARKS, arr.toString())
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "quranmy_prefs"
        private const val KEY_DARK_THEME = "is_dark_theme"
        private const val KEY_KIDS_MODE = "is_kids_mode"
        private const val KEY_SHOW_RUMI = "show_rumi"
        private const val KEY_ARABIC_FONT_SP = "arabic_font_sp"
        private const val KEY_QARI_ID = "selected_qari_id"
        private const val KEY_AUDIO_SPEED = "audio_speed"
        private const val KEY_AUDIO_REPEAT = "audio_repeat_mode"
        private const val KEY_REMINDER_ENABLED = "daily_reminder_enabled"
        private const val KEY_REMINDER_HOUR = "daily_reminder_hour"
        private const val KEY_REMINDER_MINUTE = "daily_reminder_minute"
        private const val KEY_LAST_SURAH = "last_surah"
        private const val KEY_LAST_AYAH = "last_ayah"
        private const val KEY_TOTAL_READ_AYAHS = "total_read_ayahs"
        private const val KEY_PINNED_SURAHS = "pinned_surahs"
        private const val KEY_AYAH_BOOKMARKS = "ayah_bookmarks_json"
    }
}

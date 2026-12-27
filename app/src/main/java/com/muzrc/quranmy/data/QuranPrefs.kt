package com.muzrc.quranmy.data

import android.content.Context
import android.content.SharedPreferences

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

    private fun profilePrefix(): String = if (isKidsMode) "kids_" else "adult_"

    fun getLastReadSurah(): Int {
        val defaultSurah = if (isKidsMode) 1 else 1
        return prefs.getInt(profilePrefix() + KEY_LAST_SURAH, defaultSurah).coerceIn(1, 114)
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

    companion object {
        private const val PREFS_NAME = "quranmy_prefs"
        private const val KEY_DARK_THEME = "is_dark_theme"
        private const val KEY_KIDS_MODE = "is_kids_mode"
        private const val KEY_SHOW_RUMI = "show_rumi"
        private const val KEY_ARABIC_FONT_SP = "arabic_font_sp"
        private const val KEY_QARI_ID = "selected_qari_id"
        private const val KEY_LAST_SURAH = "last_surah"
        private const val KEY_LAST_AYAH = "last_ayah"
        private const val KEY_TOTAL_READ_AYAHS = "total_read_ayahs"
        private const val KEY_PINNED_SURAHS = "pinned_surahs"
    }
}

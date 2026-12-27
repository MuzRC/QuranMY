package com.muzrc.quranmy.data

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

/**
 * Pengurus kemajuan bacaan & streak harian yang ringan dan terasing mengikut profil
 * (Dewasa vs Kanak-Kanak). Menyimpan senarai ayat dibaca dalam format julat padat
 * seperti "1-15,18,20-25" di dalam SharedPreferences tanpa pangkalan data berat.
 */
class ReadingProgressManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun prefix(isKidsMode: Boolean): String = if (isKidsMode) "kids_" else "adult_"

    fun getReadAyahs(isKidsMode: Boolean, surahNumber: Int): Set<Int> {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val raw = prefs.getString(prefix(isKidsMode) + "read_s_$safeSurah", null)
        return decodeRanges(raw)
    }

    fun getSurahReadCount(isKidsMode: Boolean, surahNumber: Int): Int {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = SurahCatalog.getSurahByNumber(safeSurah).ayahCount
        return getReadAyahs(isKidsMode, safeSurah).count { it in 1..maxAyah }
    }

    fun getSurahProgressPercent(isKidsMode: Boolean, surahNumber: Int): Int {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = SurahCatalog.getSurahByNumber(safeSurah).ayahCount
        if (maxAyah <= 0) return 0
        val count = getSurahReadCount(isKidsMode, safeSurah)
        return ((count * 100) / maxAyah).coerceIn(0, 100)
    }

    fun isSurahCompleted(isKidsMode: Boolean, surahNumber: Int): Boolean {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = SurahCatalog.getSurahByNumber(safeSurah).ayahCount
        return getSurahReadCount(isKidsMode, safeSurah) >= maxAyah
    }

    fun getTotalReadAyahs(isKidsMode: Boolean): Int {
        val key = prefix(isKidsMode) + KEY_TOTAL_READ
        if (prefs.contains(key)) {
            return prefs.getInt(key, 0).coerceIn(0, SurahCatalog.TOTAL_QURAN_AYAHS)
        }
        return recalculateAndStoreTotals(isKidsMode).first
    }

    fun getCompletedSurahCount(isKidsMode: Boolean): Int {
        val key = prefix(isKidsMode) + KEY_COMPLETED_SURAHS
        if (prefs.contains(key)) {
            return prefs.getInt(key, 0).coerceIn(0, 114)
        }
        return recalculateAndStoreTotals(isKidsMode).second
    }

    /**
     * Togol tanda sudah dibaca bagi satu ayat.
     * Pulangkan `true` jika ayat kini ditanda sudah dibaca, `false` jika dibuang.
     */
    fun toggleAyahRead(isKidsMode: Boolean, surahNumber: Int, ayahNumber: Int): Boolean {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = SurahCatalog.getSurahByNumber(safeSurah).ayahCount
        val safeAyah = ayahNumber.coerceIn(1, maxAyah)

        val set = getReadAyahs(isKidsMode, safeSurah).toMutableSet()
        val nowRead = if (set.contains(safeAyah)) {
            set.remove(safeAyah)
            false
        } else {
            set.add(safeAyah)
            true
        }

        saveSurahReadSet(isKidsMode, safeSurah, set)
        recalculateAndStoreTotals(isKidsMode)

        if (nowRead) {
            recordReadingActivity(isKidsMode, 1)
        }
        return nowRead
    }

    /**
     * Tandakan julat ayat [fromAyah..toAyah] sebagai sudah dibaca.
     * Pulangkan bilangan ayat baharu yang ditambah.
     */
    fun markRangeAsRead(
        isKidsMode: Boolean,
        surahNumber: Int,
        fromAyah: Int,
        toAyah: Int
    ): Int {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = SurahCatalog.getSurahByNumber(safeSurah).ayahCount
        val start = fromAyah.coerceIn(1, maxAyah)
        val end = toAyah.coerceIn(start, maxAyah)

        val set = getReadAyahs(isKidsMode, safeSurah).toMutableSet()
        val before = set.size
        for (a in start..end) {
            set.add(a)
        }
        val newlyAdded = (set.size - before).coerceAtLeast(0)

        saveSurahReadSet(isKidsMode, safeSurah, set)
        recalculateAndStoreTotals(isKidsMode)

        if (newlyAdded > 0) {
            recordReadingActivity(isKidsMode, newlyAdded)
        }
        return newlyAdded
    }

    fun isRangeFullyRead(isKidsMode: Boolean, surahNumber: Int, toAyah: Int): Boolean {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = SurahCatalog.getSurahByNumber(safeSurah).ayahCount
        val end = toAyah.coerceIn(1, maxAyah)
        val set = getReadAyahs(isKidsMode, safeSurah)
        for (a in 1..end) {
            if (!set.contains(a)) return false
        }
        return true
    }

    fun markEntireSurahRead(isKidsMode: Boolean, surahNumber: Int): Int {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = SurahCatalog.getSurahByNumber(safeSurah).ayahCount
        return markRangeAsRead(isKidsMode, safeSurah, 1, maxAyah)
    }

    fun resetSurahProgress(isKidsMode: Boolean, surahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        prefs.edit().remove(prefix(isKidsMode) + "read_s_$safeSurah").apply()
        recalculateAndStoreTotals(isKidsMode)
    }

    /**
     * Reset semua kemajuan bacaan dan streak bagi profil aktif sahaja.
     */
    fun resetProfileProgress(isKidsMode: Boolean) {
        val p = prefix(isKidsMode)
        val editor = prefs.edit()
        for (s in 1..114) {
            editor.remove(p + "read_s_$s")
        }
        editor.putInt(p + KEY_TOTAL_READ, 0)
        editor.putInt(p + KEY_COMPLETED_SURAHS, 0)
        editor.putInt(p + KEY_STREAK_COUNT, 0)
        editor.putInt(p + KEY_STREAK_BEST, 0)
        editor.remove(p + KEY_STREAK_LAST_DATE)
        editor.putInt(p + KEY_TODAY_COUNT, 0)
        editor.remove(p + KEY_TODAY_DATE)
        editor.apply()
    }

    // --- Enjin Streak Harian (Berasingan Mengikut Profil) ---

    fun getCurrentStreak(isKidsMode: Boolean): Int {
        val p = prefix(isKidsMode)
        val lastDateStr = prefs.getString(p + KEY_STREAK_LAST_DATE, null) ?: return 0
        val count = prefs.getInt(p + KEY_STREAK_COUNT, 0)
        if (count <= 0) return 0

        return try {
            val lastDate = LocalDate.parse(lastDateStr)
            val today = LocalDate.now()
            if (lastDate == today || lastDate == today.minusDays(1)) {
                count
            } else {
                0
            }
        } catch (_: Exception) {
            0
        }
    }

    fun getBestStreak(isKidsMode: Boolean): Int {
        return prefs.getInt(prefix(isKidsMode) + KEY_STREAK_BEST, 0).coerceAtLeast(0)
    }

    fun getTodayReadCount(isKidsMode: Boolean): Int {
        val p = prefix(isKidsMode)
        val todayStr = LocalDate.now().toString()
        val storedDate = prefs.getString(p + KEY_TODAY_DATE, null)
        return if (storedDate == todayStr) {
            prefs.getInt(p + KEY_TODAY_COUNT, 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    private fun recordReadingActivity(isKidsMode: Boolean, newlyReadDelta: Int) {
        if (newlyReadDelta <= 0) return
        val p = prefix(isKidsMode)
        val today = LocalDate.now()
        val todayStr = today.toString()

        val lastDateStr = prefs.getString(p + KEY_STREAK_LAST_DATE, null)
        val currentStoredStreak = prefs.getInt(p + KEY_STREAK_COUNT, 0)
        val bestStreak = prefs.getInt(p + KEY_STREAK_BEST, 0)

        val newStreak = try {
            when {
                lastDateStr == todayStr -> currentStoredStreak.coerceAtLeast(1)
                lastDateStr != null && LocalDate.parse(lastDateStr) == today.minusDays(1) ->
                    currentStoredStreak.coerceAtLeast(0) + 1
                else -> 1
            }
        } catch (_: Exception) {
            1
        }

        val updatedBest = maxOf(bestStreak, newStreak)
        val existingToday = getTodayReadCount(isKidsMode)

        prefs.edit()
            .putString(p + KEY_STREAK_LAST_DATE, todayStr)
            .putInt(p + KEY_STREAK_COUNT, newStreak)
            .putInt(p + KEY_STREAK_BEST, updatedBest)
            .putString(p + KEY_TODAY_DATE, todayStr)
            .putInt(p + KEY_TODAY_COUNT, existingToday + newlyReadDelta)
            .apply()
    }

    private fun saveSurahReadSet(isKidsMode: Boolean, surahNumber: Int, set: Set<Int>) {
        val key = prefix(isKidsMode) + "read_s_$surahNumber"
        if (set.isEmpty()) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, encodeRanges(set)).apply()
        }
    }

    private fun recalculateAndStoreTotals(isKidsMode: Boolean): Pair<Int, Int> {
        var total = 0
        var completed = 0
        for (surah in SurahCatalog.surahs) {
            val readCount = getReadAyahs(isKidsMode, surah.number)
                .count { it in 1..surah.ayahCount }
            total += readCount
            if (readCount >= surah.ayahCount) {
                completed += 1
            }
        }
        val p = prefix(isKidsMode)
        prefs.edit()
            .putInt(p + KEY_TOTAL_READ, total.coerceIn(0, SurahCatalog.TOTAL_QURAN_AYAHS))
            .putInt(p + KEY_COMPLETED_SURAHS, completed.coerceIn(0, 114))
            .apply()
        return Pair(total, completed)
    }

    private fun encodeRanges(numbers: Set<Int>): String {
        if (numbers.isEmpty()) return ""
        val sorted = numbers.sorted()
        val sb = StringBuilder()
        var rangeStart = sorted[0]
        var prev = sorted[0]

        for (i in 1 until sorted.size) {
            val cur = sorted[i]
            if (cur == prev + 1) {
                prev = cur
            } else {
                appendRange(sb, rangeStart, prev)
                rangeStart = cur
                prev = cur
            }
        }
        appendRange(sb, rangeStart, prev)
        return sb.toString()
    }

    private fun appendRange(sb: StringBuilder, start: Int, end: Int) {
        if (sb.isNotEmpty()) sb.append(',')
        if (start == end) {
            sb.append(start)
        } else {
            sb.append(start).append('-').append(end)
        }
    }

    private fun decodeRanges(raw: String?): Set<Int> {
        if (raw.isNullOrBlank()) return emptySet()
        val result = HashSet<Int>()
        for (token in raw.split(',')) {
            val part = token.trim()
            if (part.isEmpty()) continue
            val dashIdx = part.indexOf('-')
            if (dashIdx > 0) {
                val start = part.substring(0, dashIdx).toIntOrNull() ?: continue
                val end = part.substring(dashIdx + 1).toIntOrNull() ?: continue
                if (start <= end && start >= 1 && end <= 286) {
                    for (n in start..end) result.add(n)
                }
            } else {
                val single = part.toIntOrNull()
                if (single != null && single in 1..286) {
                    result.add(single)
                }
            }
        }
        return result
    }

    companion object {
        private const val PREFS_NAME = "quranmy_progress"
        private const val KEY_TOTAL_READ = "total_read_ayahs"
        private const val KEY_COMPLETED_SURAHS = "completed_surahs"
        private const val KEY_STREAK_COUNT = "streak_count"
        private const val KEY_STREAK_BEST = "streak_best"
        private const val KEY_STREAK_LAST_DATE = "streak_last_date"
        private const val KEY_TODAY_COUNT = "today_read_count"
        private const val KEY_TODAY_DATE = "today_read_date"
    }
}

package com.muzrc.quranmy.data

import android.content.Context
import com.muzrc.quranmy.model.AyahItem
import com.muzrc.quranmy.model.AyahSearchResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.GZIPInputStream

object QuranRepository {

    enum class DataSource { OFFLINE_ASSET, LOCAL_CACHE }

    data class SurahLoadResult(
        val ayahs: List<AyahItem>,
        val source: DataSource
    )

    private const val ASSET_BUNDLE_NAME = "quran_data.json.gz"
    private const val CACHE_DIR_NAME = "quran_cache"

    @Volatile
    private var bundledSurahsMap: Map<Int, List<AyahItem>>? = null

    @Volatile
    private var checkedAssetBundle: Boolean = false

    private val lock = Any()

    fun hasOfflineAssetBundle(context: Context): Boolean {
        ensureAssetBundleLoaded(context)
        return bundledSurahsMap != null
    }

    /**
     * Memuatkan semua ayat bagi satu surah:
     * 1. Utama: Fail luar talian mampat dalam assets/quran_data.json.gz (100% offline).
     * 2. Kedua: Fail cache tempatan dalam filesDir/quran_cache/surah_X.json.
     * 3. Sandaran: Muat turun daripada Al-Quran Cloud API (sekali sahaja, kemudian disimpan ke cache).
     */
    fun loadSurah(context: Context, surahNumber: Int): SurahLoadResult {
        val safeSurah = surahNumber.coerceIn(1, 114)

        // 1. Semak bundel aset luar talian
        ensureAssetBundleLoaded(context)
        bundledSurahsMap?.get(safeSurah)?.let { list ->
            return SurahLoadResult(list, DataSource.OFFLINE_ASSET)
        }

        // 2. Semak fail cache tempatan
        val cacheFile = getSurahCacheFile(context, safeSurah)
        if (cacheFile.exists() && cacheFile.length() > 10L) {
            try {
                val cachedList = parseCompactSurahJson(safeSurah, cacheFile.readText(Charsets.UTF_8))
                if (cachedList.isNotEmpty()) {
                    return SurahLoadResult(cachedList, DataSource.LOCAL_CACHE)
                }
            } catch (_: Exception) {
                cacheFile.delete()
            }
        }

        // 3. Sandaran API langsung (simpan terus ke cache tempatan untuk kegunaan offline seterusnya)
        val fetched = fetchSurahFromApi(safeSurah)
        saveSurahToCache(cacheFile, fetched)
        return SurahLoadResult(fetched, DataSource.LOCAL_CACHE)
    }

    /**
     * Carian ayat pantas merentasi keseluruhan 6,236 ayat (jika aset offline tersedia)
     * atau merentasi surah yang sudah di-cache.
     * Menyokong format rujukan seperti "2:255", "18:10" atau kata kunci Melayu / Rumi / Arab.
     */
    fun searchAyahs(context: Context, rawQuery: String, limit: Int = 60): List<AyahSearchResult> {
        val query = rawQuery.trim()
        if (query.length < 2) return emptyList()

        ensureAssetBundleLoaded(context)

        // Semak format rujukan terus seperti "2:255" atau "18 10"
        val refRegex = Regex("^(\d{1,3})\s*[:\-]\s*(\d{1,3})$")
        val refMatch = refRegex.matchEntire(query)
        if (refMatch != null) {
            val sNum = refMatch.groupValues[1].toIntOrNull() ?: 0
            val aNum = refMatch.groupValues[2].toIntOrNull() ?: 0
            if (sNum in 1..114) {
                val surahAyahs = bundledSurahsMap?.get(sNum) ?: loadCachedSurahOnly(context, sNum)
                val target = surahAyahs?.firstOrNull { it.ayahNumber == aNum }
                if (target != null) {
                    val info = SurahCatalog.getSurahByNumber(sNum)
                    return listOf(
                        AyahSearchResult(
                            surahNumber = target.surahNumber,
                            ayahNumber = target.ayahNumber,
                            surahName = info.rumiName,
                            arabicText = target.arabicText,
                            rumiText = target.rumiText,
                            malayTranslation = target.malayTranslation
                        )
                    )
                }
            }
        }

        val lowerQuery = query.lowercase(Locale.ROOT)
        val results = mutableListOf<AyahSearchResult>()

        val sourceMap: Map<Int, List<AyahItem>> = bundledSurahsMap ?: loadAllCachedSurahs(context)
        for (sNum in 1..114) {
            val ayahs = sourceMap[sNum] ?: continue
            val surahName = SurahCatalog.getSurahByNumber(sNum).rumiName
            for (ayah in ayahs) {
                if (
                    ayah.malayTranslation.lowercase(Locale.ROOT).contains(lowerQuery) ||
                    ayah.rumiText.lowercase(Locale.ROOT).contains(lowerQuery) ||
                    ayah.arabicText.contains(query)
                ) {
                    results.add(
                        AyahSearchResult(
                            surahNumber = ayah.surahNumber,
                            ayahNumber = ayah.ayahNumber,
                            surahName = surahName,
                            arabicText = ayah.arabicText,
                            rumiText = ayah.rumiText,
                            malayTranslation = ayah.malayTranslation
                        )
                    )
                    if (results.size >= limit) return results
                }
            }
        }
        return results
    }

    private fun ensureAssetBundleLoaded(context: Context) {
        if (checkedAssetBundle) return
        synchronized(lock) {
            if (checkedAssetBundle) return
            checkedAssetBundle = true
            try {
                context.applicationContext.assets.open(ASSET_BUNDLE_NAME).use { input ->
                    GZIPInputStream(input).use { gz ->
                        val text = BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).use { it.readText() }
                        val root = JSONObject(text)
                        val surahsArr = root.getJSONArray("surahs")
                        val map = HashMap<Int, List<AyahItem>>(114)
                        for (i in 0 until surahsArr.length()) {
                            val sObj = surahsArr.getJSONObject(i)
                            val sNum = sObj.getInt("s")
                            val vArr = sObj.getJSONArray("v")
                            val list = ArrayList<AyahItem>(vArr.length())
                            for (j in 0 until vArr.length()) {
                                val v = vArr.getJSONObject(j)
                                list.add(
                                    AyahItem(
                                        surahNumber = sNum,
                                        ayahNumber = v.getInt("n"),
                                        juzukNumber = v.optInt("j", 1),
                                        arabicText = v.getString("a"),
                                        rumiText = v.optString("r", ""),
                                        malayTranslation = v.getString("m")
                                    )
                                )
                            }
                            map[sNum] = list
                        }
                        if (map.size == 114) {
                            bundledSurahsMap = map
                        }
                    }
                }
            } catch (_: Exception) {
                bundledSurahsMap = null
            }
        }
    }

    private fun getSurahCacheFile(context: Context, surahNumber: Int): File {
        val dir = File(context.applicationContext.filesDir, CACHE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "surah_$surahNumber.json")
    }

    private fun loadCachedSurahOnly(context: Context, surahNumber: Int): List<AyahItem>? {
        val f = getSurahCacheFile(context, surahNumber)
        if (!f.exists()) return null
        return try {
            parseCompactSurahJson(surahNumber, f.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
    }

    private fun loadAllCachedSurahs(context: Context): Map<Int, List<AyahItem>> {
        val map = HashMap<Int, List<AyahItem>>()
        for (s in 1..114) {
            loadCachedSurahOnly(context, s)?.let { map[s] = it }
        }
        return map
    }

    private fun parseCompactSurahJson(surahNumber: Int, rawJson: String): List<AyahItem> {
        val arr = JSONArray(rawJson)
        val list = ArrayList<AyahItem>(arr.length())
        for (i in 0 until arr.length()) {
            val v = arr.getJSONObject(i)
            list.add(
                AyahItem(
                    surahNumber = surahNumber,
                    ayahNumber = v.getInt("n"),
                    juzukNumber = v.optInt("j", 1),
                    arabicText = v.getString("a"),
                    rumiText = v.optString("r", ""),
                    malayTranslation = v.getString("m")
                )
            )
        }
        return list
    }

    private fun saveSurahToCache(file: File, ayahs: List<AyahItem>) {
        try {
            val arr = JSONArray()
            for (ayah in ayahs) {
                val obj = JSONObject().apply {
                    put("n", ayah.ayahNumber)
                    put("j", ayah.juzukNumber)
                    put("a", ayah.arabicText)
                    put("r", ayah.rumiText)
                    put("m", ayah.malayTranslation)
                }
                arr.put(obj)
            }
            file.writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
            // Abaikan jika storan penuh
        }
    }

    private fun fetchSurahFromApi(surahNumber: Int): List<AyahItem> {
        val endpoint =
            "https://api.alquran.cloud/v1/surah/$surahNumber/editions/quran-uthmani,ms.basmeih,en.transliteration"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("User-Agent", "QuranMY/1.0")
        }
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val editions = root.getJSONArray("data")
            if (editions.length() < 3) {
                throw IllegalStateException("Data edisi tidak lengkap")
            }

            val arAyahs = editions.getJSONObject(0).getJSONArray("ayahs")
            val msAyahs = editions.getJSONObject(1).getJSONArray("ayahs")
            val ruAyahs = editions.getJSONObject(2).getJSONArray("ayahs")

            val result = ArrayList<AyahItem>(arAyahs.length())
            for (i in 0 until arAyahs.length()) {
                val arObj = arAyahs.getJSONObject(i)
                val msObj = msAyahs.getJSONObject(i)
                val ruObj = ruAyahs.getJSONObject(i)

                val ayahNum = arObj.getInt("numberInSurah")
                val juzNum = arObj.optInt("juz", 1)
                val arText = stripUthmaniBismillahIfNeeded(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNum,
                    rawText = arObj.getString("text")
                )
                result.add(
                    AyahItem(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNum,
                        juzukNumber = juzNum,
                        arabicText = arText,
                        rumiText = ruObj.optString("text", "").replace("﻿", "").trim(),
                        malayTranslation = msObj.optString("text", "").replace("﻿", "").trim()
                    )
                )
            }
            return result
        } finally {
            conn.disconnect()
        }
    }

    private fun stripUthmaniBismillahIfNeeded(
        surahNumber: Int,
        ayahNumber: Int,
        rawText: String
    ): String {
        val cleaned = rawText.replace("﻿", "").trim()
        if (surahNumber == 1 || surahNumber == 9 || ayahNumber != 1) return cleaned
        val knownPrefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        )
        for (prefix in knownPrefixes) {
            if (cleaned.startsWith(prefix)) {
                val remainder = cleaned.removePrefix(prefix).trim()
                if (remainder.isNotEmpty()) return remainder
            }
        }
        return cleaned
    }
}

package com.muzrc.quranmy.model

data class SurahInfo(
    val number: Int,
    val rumiName: String,
    val arabicName: String,
    val malayMeaning: String,
    val ayahCount: Int,
    val revelationType: String,
    val startJuzuk: Int
)

data class JuzukInfo(
    val number: Int,
    val rumiTitle: String,
    val arabicTitle: String,
    val startSurah: Int,
    val startAyah: Int,
    val startLabel: String
)

data class QariOption(
    val id: String,
    val displayName: String,
    val everyAyahFolder: String,
    val description: String
)

data class AyahItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val juzukNumber: Int,
    val arabicText: String,
    val rumiText: String,
    val malayTranslation: String
)

data class AyahBookmark(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val snippet: String,
    val timestamp: Long
)

data class AyahSearchResult(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val arabicText: String,
    val rumiText: String,
    val malayTranslation: String
)

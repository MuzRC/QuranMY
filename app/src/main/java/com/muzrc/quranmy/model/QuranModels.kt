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

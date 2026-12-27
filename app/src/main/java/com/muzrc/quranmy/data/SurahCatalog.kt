package com.muzrc.quranmy.data

import com.muzrc.quranmy.model.JuzukInfo
import com.muzrc.quranmy.model.QariOption
import com.muzrc.quranmy.model.SurahInfo

object SurahCatalog {

    const val TOTAL_QURAN_AYAHS = 6236

    val qariList: List<QariOption> = listOf(
        QariOption(
            id = "alafasy",
            displayName = "Mishary Rashid Alafasy",
            everyAyahFolder = "Alafasy_128kbps",
            description = "Bacaan jelas & seimbang (Lalai • EveryAyah)"
        ),
        QariOption(
            id = "husary",
            displayName = "Mahmoud Khalil Al-Husary",
            everyAyahFolder = "Husary_128kbps",
            description = "Tempo perlahan, sangat sesuai untuk belajar tajwid"
        ),
        QariOption(
            id = "abdul_basit",
            displayName = "Abdul Basit Abdus Samad",
            everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
            description = "Gaya Murattal klasik yang merdu & tenang"
        )
    )

    val surahs: List<SurahInfo> = listOf(
        SurahInfo(1, "Al-Fatihah", "الفاتحة", "Pembukaan", 7, "Makkiyah", 1),
        SurahInfo(2, "Al-Baqarah", "البقرة", "Lembu Betina", 286, "Madaniyah", 1),
        SurahInfo(3, "Ali 'Imran", "آل عمران", "Keluarga 'Imran", 200, "Madaniyah", 3),
        SurahInfo(4, "An-Nisa'", "النساء", "Wanita", 176, "Madaniyah", 4),
        SurahInfo(5, "Al-Ma'idah", "المائدة", "Hidangan", 120, "Madaniyah", 6),
        SurahInfo(6, "Al-An'am", "الأنعام", "Binatang Ternakan", 165, "Makkiyah", 7),
        SurahInfo(7, "Al-A'raf", "الأعراف", "Tempat Tertinggi", 206, "Makkiyah", 8),
        SurahInfo(8, "Al-Anfal", "الأنفال", "Harta Rampasan Perang", 75, "Madaniyah", 9),
        SurahInfo(9, "At-Taubah", "التوبة", "Pengampunan", 129, "Madaniyah", 10),
        SurahInfo(10, "Yunus", "يونس", "Nabi Yunus", 109, "Makkiyah", 11),
        SurahInfo(11, "Hud", "هود", "Nabi Hud", 123, "Makkiyah", 11),
        SurahInfo(12, "Yusuf", "يوسف", "Nabi Yusuf", 111, "Makkiyah", 12),
        SurahInfo(13, "Ar-Ra'd", "الرعد", "Guruh", 43, "Madaniyah", 13),
        SurahInfo(14, "Ibrahim", "إبراهيم", "Nabi Ibrahim", 52, "Makkiyah", 13),
        SurahInfo(15, "Al-Hijr", "الحجر", "Kawasan Berbatu", 99, "Makkiyah", 14),
        SurahInfo(16, "An-Nahl", "النحل", "Lebah", 128, "Makkiyah", 14),
        SurahInfo(17, "Al-Isra'", "الإسراء", "Perjalanan Malam", 111, "Makkiyah", 15),
        SurahInfo(18, "Al-Kahf", "الكهف", "Gua", 110, "Makkiyah", 15),
        SurahInfo(19, "Maryam", "مريم", "Maryam", 98, "Makkiyah", 16),
        SurahInfo(20, "Taha", "طه", "Taha", 135, "Makkiyah", 16),
        SurahInfo(21, "Al-Anbiya'", "الأنبياء", "Para Nabi", 112, "Makkiyah", 17),
        SurahInfo(22, "Al-Hajj", "الحج", "Haji", 78, "Madaniyah", 17),
        SurahInfo(23, "Al-Mu'minun", "المؤمنون", "Orang-Orang Beriman", 118, "Makkiyah", 18),
        SurahInfo(24, "An-Nur", "النور", "Cahaya", 64, "Madaniyah", 18),
        SurahInfo(25, "Al-Furqan", "الفرقان", "Pembeza Hak & Batil", 77, "Makkiyah", 18),
        SurahInfo(26, "Asy-Syu'ara'", "الشعراء", "Para Penyair", 227, "Makkiyah", 19),
        SurahInfo(27, "An-Naml", "النمل", "Semut", 93, "Makkiyah", 19),
        SurahInfo(28, "Al-Qasas", "القصص", "Kisah-Kisah", 88, "Makkiyah", 20),
        SurahInfo(29, "Al-'Ankabut", "العنكبوت", "Labah-Labah", 69, "Makkiyah", 20),
        SurahInfo(30, "Ar-Rum", "الروم", "Bangsa Rom", 60, "Makkiyah", 21),
        SurahInfo(31, "Luqman", "لقمان", "Luqman", 34, "Makkiyah", 21),
        SurahInfo(32, "As-Sajdah", "السجدة", "Sujud", 30, "Makkiyah", 21),
        SurahInfo(33, "Al-Ahzab", "الأحزاب", "Golongan Bersekutu", 73, "Madaniyah", 21),
        SurahInfo(34, "Saba'", "سبإ", "Kaum Saba'", 54, "Makkiyah", 22),
        SurahInfo(35, "Fatir", "فاطر", "Pencipta", 45, "Makkiyah", 22),
        SurahInfo(36, "Yasin", "يس", "Yasin", 83, "Makkiyah", 22),
        SurahInfo(37, "As-Saffat", "الصافات", "Yang Bersaf-Saf", 182, "Makkiyah", 23),
        SurahInfo(38, "Sad", "ص", "Sad", 88, "Makkiyah", 23),
        SurahInfo(39, "Az-Zumar", "الزمر", "Rombongan", 75, "Makkiyah", 23),
        SurahInfo(40, "Ghafir", "غافر", "Yang Maha Pengampun", 85, "Makkiyah", 24),
        SurahInfo(41, "Fussilat", "فصلت", "Yang Dijelaskan", 54, "Makkiyah", 24),
        SurahInfo(42, "Asy-Syura", "الشورى", "Mesyuarat", 53, "Makkiyah", 25),
        SurahInfo(43, "Az-Zukhruf", "الزخرف", "Perhiasan Emas", 89, "Makkiyah", 25),
        SurahInfo(44, "Ad-Dukhan", "الدخان", "Kabut Asap", 59, "Makkiyah", 25),
        SurahInfo(45, "Al-Jasiyah", "الجاثية", "Yang Berlutut", 37, "Makkiyah", 25),
        SurahInfo(46, "Al-Ahqaf", "الأحقاف", "Bukit Pasir", 35, "Makkiyah", 26),
        SurahInfo(47, "Muhammad", "محمد", "Nabi Muhammad", 38, "Madaniyah", 26),
        SurahInfo(48, "Al-Fath", "الفتح", "Kemenangan", 29, "Madaniyah", 26),
        SurahInfo(49, "Al-Hujurat", "الحجرات", "Bilik-Bilik", 18, "Madaniyah", 26),
        SurahInfo(50, "Qaf", "ق", "Qaf", 45, "Makkiyah", 26),
        SurahInfo(51, "Az-Zariyat", "الذاريات", "Angin Yang Menerbangkan", 60, "Makkiyah", 26),
        SurahInfo(52, "At-Tur", "الطور", "Bukit Tursina", 49, "Makkiyah", 27),
        SurahInfo(53, "An-Najm", "النجم", "Bintang", 62, "Makkiyah", 27),
        SurahInfo(54, "Al-Qamar", "القمر", "Bulan", 55, "Makkiyah", 27),
        SurahInfo(55, "Ar-Rahman", "الرحمن", "Yang Maha Pemurah", 78, "Madaniyah", 27),
        SurahInfo(56, "Al-Waqi'ah", "الواقعة", "Hari Kiamat", 96, "Makkiyah", 27),
        SurahInfo(57, "Al-Hadid", "الحديد", "Besi", 29, "Madaniyah", 27),
        SurahInfo(58, "Al-Mujadalah", "المجادلة", "Wanita Yang Menggugat", 22, "Madaniyah", 28),
        SurahInfo(59, "Al-Hasyr", "الحشر", "Pengusiran", 24, "Madaniyah", 28),
        SurahInfo(60, "Al-Mumtahanah", "الممتحنة", "Wanita Yang Diuji", 13, "Madaniyah", 28),
        SurahInfo(61, "As-Saff", "الصف", "Barisan", 14, "Madaniyah", 28),
        SurahInfo(62, "Al-Jumu'ah", "الجمعة", "Hari Jumaat", 11, "Madaniyah", 28),
        SurahInfo(63, "Al-Munafiqun", "المنافقون", "Orang-Orang Munafik", 11, "Madaniyah", 28),
        SurahInfo(64, "At-Taghabun", "التغابن", "Hari Dinampakkan Kesalahan", 18, "Madaniyah", 28),
        SurahInfo(65, "At-Talaq", "الطلاق", "Talak", 12, "Madaniyah", 28),
        SurahInfo(66, "At-Tahrim", "التحريم", "Pengharaman", 12, "Madaniyah", 28),
        SurahInfo(67, "Al-Mulk", "الملك", "Kerajaan", 30, "Makkiyah", 29),
        SurahInfo(68, "Al-Qalam", "القلم", "Pena", 52, "Makkiyah", 29),
        SurahInfo(69, "Al-Haqqah", "الحاقة", "Hari Kiamat Yang Pasti", 52, "Makkiyah", 29),
        SurahInfo(70, "Al-Ma'arij", "المعارج", "Tempat-Tempat Naik", 44, "Makkiyah", 29),
        SurahInfo(71, "Nuh", "نوح", "Nabi Nuh", 28, "Makkiyah", 29),
        SurahInfo(72, "Al-Jinn", "الجن", "Jin", 28, "Makkiyah", 29),
        SurahInfo(73, "Al-Muzzammil", "المزمل", "Orang Yang Berselimut", 20, "Makkiyah", 29),
        SurahInfo(74, "Al-Muddassir", "المدثر", "Orang Yang Berkemul", 56, "Makkiyah", 29),
        SurahInfo(75, "Al-Qiyamah", "القيامة", "Hari Kiamat", 40, "Makkiyah", 29),
        SurahInfo(76, "Al-Insan", "الإنسان", "Manusia", 31, "Madaniyah", 29),
        SurahInfo(77, "Al-Mursalat", "المرسلات", "Malaikat Yang Diutus", 50, "Makkiyah", 29),
        SurahInfo(78, "An-Naba'", "النبإ", "Berita Besar", 40, "Makkiyah", 30),
        SurahInfo(79, "An-Nazi'at", "النازعات", "Malaikat Yang Mencabut", 46, "Makkiyah", 30),
        SurahInfo(80, "'Abasa", "عبس", "Bermasam Muka", 42, "Makkiyah", 30),
        SurahInfo(81, "At-Takwir", "التكوير", "Menggulung", 29, "Makkiyah", 30),
        SurahInfo(82, "Al-Infitar", "الإنفطار", "Terbelah", 19, "Makkiyah", 30),
        SurahInfo(83, "Al-Mutaffifin", "المطففين", "Orang-Orang Curang", 36, "Makkiyah", 30),
        SurahInfo(84, "Al-Insyiqaq", "الإنشقاق", "Terbelah", 25, "Makkiyah", 30),
        SurahInfo(85, "Al-Buruj", "البروج", "Gugusan Bintang", 22, "Makkiyah", 30),
        SurahInfo(86, "At-Tariq", "الطارق", "Yang Datang Di Malam Hari", 17, "Makkiyah", 30),
        SurahInfo(87, "Al-A'la", "الأعلى", "Yang Paling Tinggi", 19, "Makkiyah", 30),
        SurahInfo(88, "Al-Ghasyiyah", "الغاشية", "Hari Pembalasan", 26, "Makkiyah", 30),
        SurahInfo(89, "Al-Fajr", "الفجر", "Fajar", 30, "Makkiyah", 30),
        SurahInfo(90, "Al-Balad", "البلد", "Negeri", 20, "Makkiyah", 30),
        SurahInfo(91, "Asy-Syams", "الشمس", "Matahari", 15, "Makkiyah", 30),
        SurahInfo(92, "Al-Lail", "الليل", "Malam", 21, "Makkiyah", 30),
        SurahInfo(93, "Ad-Duha", "الضحى", "Waktu Dhuha", 11, "Makkiyah", 30),
        SurahInfo(94, "Asy-Syarh", "الشرح", "Kelapangan", 8, "Makkiyah", 30),
        SurahInfo(95, "At-Tin", "التين", "Buah Tin", 8, "Makkiyah", 30),
        SurahInfo(96, "Al-'Alaq", "العلق", "Segumpal Darah", 19, "Makkiyah", 30),
        SurahInfo(97, "Al-Qadr", "القدر", "Kemuliaan", 5, "Makkiyah", 30),
        SurahInfo(98, "Al-Bayyinah", "البينة", "Bukti Yang Nyata", 8, "Madaniyah", 30),
        SurahInfo(99, "Az-Zalzalah", "الزلزلة", "Kegoncangan", 8, "Madaniyah", 30),
        SurahInfo(100, "Al-'Adiyat", "العاديات", "Kuda Perang Yang Berlari Kencang", 11, "Makkiyah", 30),
        SurahInfo(101, "Al-Qari'ah", "القارعة", "Hari Kiamat Yang Menggegar", 11, "Makkiyah", 30),
        SurahInfo(102, "At-Takasur", "التكاثر", "Bermegah-Megah", 8, "Makkiyah", 30),
        SurahInfo(103, "Al-'Asr", "العصر", "Masa", 3, "Makkiyah", 30),
        SurahInfo(104, "Al-Humazah", "الهمزة", "Pengumpat", 9, "Makkiyah", 30),
        SurahInfo(105, "Al-Fil", "الفيل", "Gajah", 5, "Makkiyah", 30),
        SurahInfo(106, "Quraisy", "قريش", "Suku Quraisy", 4, "Makkiyah", 30),
        SurahInfo(107, "Al-Ma'un", "الماعون", "Barangan Berguna", 7, "Makkiyah", 30),
        SurahInfo(108, "Al-Kausar", "الكوثر", "Nikmat Yang Banyak", 3, "Makkiyah", 30),
        SurahInfo(109, "Al-Kafirun", "الكافرون", "Orang-Orang Kafir", 6, "Makkiyah", 30),
        SurahInfo(110, "An-Nasr", "النصر", "Pertolongan", 3, "Madaniyah", 30),
        SurahInfo(111, "Al-Masad", "المسد", "Gejolak Api", 5, "Makkiyah", 30),
        SurahInfo(112, "Al-Ikhlas", "الإخلاص", "Keikhlasan", 4, "Makkiyah", 30),
        SurahInfo(113, "Al-Falaq", "الفلق", "Waktu Subuh", 5, "Makkiyah", 30),
        SurahInfo(114, "An-Nas", "الناس", "Manusia", 6, "Makkiyah", 30)
    )

    val juzuks: List<JuzukInfo> = listOf(
        JuzukInfo(1, "Alif Lam Mim", "الم", 1, 1, "Al-Fatihah : 1"),
        JuzukInfo(2, "Sayaqul", "سيقول", 2, 142, "Al-Baqarah : 142"),
        JuzukInfo(3, "Tilkar Rusul", "تلك الرسل", 2, 253, "Al-Baqarah : 253"),
        JuzukInfo(4, "Kullut Ta'am", "كل الطعام", 3, 93, "Ali 'Imran : 93"),
        JuzukInfo(5, "Wal Muhsanat", "والمحصنات", 4, 24, "An-Nisa' : 24"),
        JuzukInfo(6, "La Yuhibbullah", "لا يحب الله", 4, 148, "An-Nisa' : 148"),
        JuzukInfo(7, "Latajidanna", "لتجدن", 5, 82, "Al-Ma'idah : 82"),
        JuzukInfo(8, "Walau Annana", "ولو أننا", 6, 111, "Al-An'am : 111"),
        JuzukInfo(9, "Qalal Mala'u", "قال الملأ", 7, 88, "Al-A'raf : 88"),
        JuzukInfo(10, "Wa'lamu", "واعلموا", 8, 41, "Al-Anfal : 41"),
        JuzukInfo(11, "Innamas Sabilu", "إنما السبيل", 9, 93, "At-Taubah : 93"),
        JuzukInfo(12, "Wama Min Dabbah", "وما من دابة", 11, 6, "Hud : 6"),
        JuzukInfo(13, "Wama Ubarri'u", "وما أبرئ", 12, 53, "Yusuf : 53"),
        JuzukInfo(14, "Alif Lam Ra", "الر", 15, 1, "Al-Hijr : 1"),
        JuzukInfo(15, "Subhanallazi", "سبحان الذي", 17, 1, "Al-Isra' : 1"),
        JuzukInfo(16, "Qala Alam Aqul", "قال ألم", 18, 75, "Al-Kahf : 75"),
        JuzukInfo(17, "Iqtaraba", "اقترب", 21, 1, "Al-Anbiya' : 1"),
        JuzukInfo(18, "Qad Aflaha", "قد أفلح", 23, 1, "Al-Mu'minun : 1"),
        JuzukInfo(19, "Waqalallazina", "وقال الذين", 25, 21, "Al-Furqan : 21"),
        JuzukInfo(20, "Fama Kana", "فما كان", 27, 56, "An-Naml : 56"),
        JuzukInfo(21, "Wala Tujadilu", "ولا تجادلوا", 29, 46, "Al-'Ankabut : 46"),
        JuzukInfo(22, "Waman Yaqnut", "ومن يقنت", 33, 31, "Al-Ahzab : 31"),
        JuzukInfo(23, "Wama Anzalna", "وما أنزلنا", 36, 28, "Yasin : 28"),
        JuzukInfo(24, "Faman Azlamu", "فمن أظلم", 39, 32, "Az-Zumar : 32"),
        JuzukInfo(25, "Ilaihi Yuraddu", "إليه يرد", 41, 47, "Fussilat : 47"),
        JuzukInfo(26, "Ha Mim", "حم", 46, 1, "Al-Ahqaf : 1"),
        JuzukInfo(27, "Qala Fama Khatbukum", "قال فما خطبكم", 51, 31, "Az-Zariyat : 31"),
        JuzukInfo(28, "Qad Sami'allah", "قد سمع الله", 58, 1, "Al-Mujadalah : 1"),
        JuzukInfo(29, "Tabarakallazi", "تبارك الذي", 67, 1, "Al-Mulk : 1"),
        JuzukInfo(30, "'Amma (Juz Amma)", "عم يتساءلون", 78, 1, "An-Naba' : 1")
    )

    fun getSurahByNumber(number: Int): SurahInfo {
        return surahs.getOrNull(number - 1) ?: surahs.first()
    }

    fun getQariById(id: String): QariOption {
        return qariList.firstOrNull { it.id == id } ?: qariList.first()
    }

    /**
     * Untuk Mod Kanak-Kanak: utamakan Al-Fatihah (1) dan Juz Amma (78..114) di bahagian atas.
     */
    fun getSurahsForMode(isKidsMode: Boolean): List<SurahInfo> {
        if (!isKidsMode) return surahs
        val alFatihah = surahs.first()
        val juzAmma = surahs.filter { it.number >= 78 }
        val others = surahs.filter { it.number in 2..77 }
        return listOf(alFatihah) + juzAmma + others
    }
}

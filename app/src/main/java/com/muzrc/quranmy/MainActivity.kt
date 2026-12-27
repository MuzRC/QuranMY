package com.muzrc.quranmy

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.data.QuranPrefs
import com.muzrc.quranmy.data.SurahCatalog
import com.muzrc.quranmy.model.JuzukInfo
import com.muzrc.quranmy.model.SurahInfo
import com.muzrc.quranmy.ui.JuzukAdapter
import com.muzrc.quranmy.ui.SurahAdapter
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private enum class BottomSection { HOME, SURAH, AUDIO, COLLECTION, SETTINGS }
    private enum class FeedTab { SURAH, JUZUK, BOOKMARK, SEARCH }

    private lateinit var prefs: QuranPrefs
    private lateinit var surahAdapter: SurahAdapter
    private lateinit var juzukAdapter: JuzukAdapter

    private var currentSection: BottomSection = BottomSection.HOME
    private var currentTab: FeedTab = FeedTab.SURAH
    private var searchQuery: String = ""
    private var isUpdatingSwitches: Boolean = false

    // Root & Header
    private lateinit var rootContainer: LinearLayout
    private lateinit var tvAppTitle: TextView
    private lateinit var tvAppSubtitle: TextView
    private lateinit var btnModePill: TextView
    private lateinit var btnHeaderSearch: ImageView
    private lateinit var btnHeaderBookmark: ImageView

    // Main Sections
    private lateinit var layoutMainFeed: LinearLayout
    private lateinit var layoutAudioHub: ScrollView
    private lateinit var layoutCollection: ScrollView
    private lateinit var layoutSettings: ScrollView

    // Hero Card & Tabs
    private lateinit var cardLastRead: LinearLayout
    private lateinit var tvLastReadLabel: TextView
    private lateinit var tvLastReadTitle: TextView
    private lateinit var btnContinueReading: TextView
    private lateinit var progressOverall: ProgressBar
    private lateinit var tvOverallProgress: TextView
    private lateinit var tvKidsBanner: TextView

    private lateinit var tabSurah: LinearLayout
    private lateinit var tabJuzuk: LinearLayout
    private lateinit var tabBookmark: LinearLayout
    private lateinit var tabSearch: LinearLayout
    private lateinit var tvTabSurah: TextView
    private lateinit var tvTabJuzuk: TextView
    private lateinit var tvTabBookmark: TextView
    private lateinit var tvTabSearch: TextView
    private lateinit var indTabSurah: View
    private lateinit var indTabJuzuk: View
    private lateinit var indTabBookmark: View
    private lateinit var indTabSearch: View
    private lateinit var dividerTabBar: View

    // Search & List
    private lateinit var layoutSearchBar: LinearLayout
    private lateinit var ivSearchInputIcon: ImageView
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageView
    private lateinit var rvMainList: RecyclerView
    private lateinit var layoutEmptyState: LinearLayout
    private lateinit var tvEmptyTitle: TextView
    private lateinit var tvEmptyDesc: TextView

    // Audio Hub Views
    private lateinit var tvAudioHubTitle: TextView
    private lateinit var tvAudioHubDesc: TextView
    private lateinit var cardQariAlafasy: LinearLayout
    private lateinit var cardQariHusary: LinearLayout
    private lateinit var cardQariAbdulBasit: LinearLayout
    private lateinit var tvQariAlafasyName: TextView
    private lateinit var tvQariAlafasyDesc: TextView
    private lateinit var tvQariHusaryName: TextView
    private lateinit var tvQariHusaryDesc: TextView
    private lateinit var tvQariAbdulBasitName: TextView
    private lateinit var tvQariAbdulBasitDesc: TextView
    private lateinit var ivCheckAlafasy: ImageView
    private lateinit var ivCheckHusary: ImageView
    private lateinit var ivCheckAbdulBasit: ImageView

    // Collection Views
    private lateinit var tvCollectionTitle: TextView
    private lateinit var cardCollectionSummary: LinearLayout
    private lateinit var tvCollectionProfile: TextView
    private lateinit var tvCollectionPinnedStat: TextView
    private lateinit var tvCollectionReadStat: TextView
    private lateinit var btnOpenPinnedList: TextView

    // Settings Views
    private lateinit var tvSettingsTitle: TextView
    private lateinit var tvSettingsSectionDisplay: TextView
    private lateinit var tvSettingsSectionSystem: TextView
    private lateinit var tvSettingsSectionAbout: TextView
    private lateinit var cardSettingsDisplay: LinearLayout
    private lateinit var cardSettingsSystem: LinearLayout
    private lateinit var cardSettingsAbout: LinearLayout
    private lateinit var tvSetKidsTitle: TextView
    private lateinit var tvSetKidsDesc: TextView
    private lateinit var tvSetThemeTitle: TextView
    private lateinit var tvSetThemeDesc: TextView
    private lateinit var tvSetRumiTitle: TextView
    private lateinit var tvSetRumiDesc: TextView
    private lateinit var tvSetFontLabel: TextView
    private lateinit var btnFontDecrease: TextView
    private lateinit var tvFontSizeValue: TextView
    private lateinit var btnFontIncrease: TextView
    private lateinit var tvArabicPreview: TextView
    private lateinit var tvSetReminderTitle: TextView
    private lateinit var tvSetReminderDesc: TextView
    private lateinit var tvSetUpdaterTitle: TextView
    private lateinit var tvSetUpdaterDesc: TextView
    private lateinit var btnCheckUpdate: TextView
    private lateinit var tvVersionInfo: TextView
    private lateinit var tvDisclaimerBody: TextView
    private lateinit var divSet1: View
    private lateinit var divSet2: View
    private lateinit var divSet3: View
    private lateinit var divSet4: View
    private lateinit var switchKidsMode: SwitchCompat
    private lateinit var switchDarkTheme: SwitchCompat
    private lateinit var switchShowRumi: SwitchCompat

    // Bottom Navigation
    private lateinit var dividerBottomNav: View
    private lateinit var bottomNavContainer: LinearLayout
    private lateinit var navHome: LinearLayout
    private lateinit var navSurah: LinearLayout
    private lateinit var navAudio: LinearLayout
    private lateinit var navCollection: LinearLayout
    private lateinit var navSettings: LinearLayout
    private lateinit var ivNavHome: ImageView
    private lateinit var ivNavSurah: ImageView
    private lateinit var ivNavAudio: ImageView
    private lateinit var ivNavCollection: ImageView
    private lateinit var ivNavSettings: ImageView
    private lateinit var tvNavHome: TextView
    private lateinit var tvNavSurah: TextView
    private lateinit var tvNavAudio: TextView
    private lateinit var tvNavCollection: TextView
    private lateinit var tvNavSettings: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = QuranPrefs(this)
        bindViews()
        setupEdgeToEdge()
        setupAdapters()
        setupListeners()
        refreshAllUi()
    }

    private fun bindViews() {
        rootContainer = findViewById(R.id.rootContainer)
        tvAppTitle = findViewById(R.id.tvAppTitle)
        tvAppSubtitle = findViewById(R.id.tvAppSubtitle)
        btnModePill = findViewById(R.id.btnModePill)
        btnHeaderSearch = findViewById(R.id.btnHeaderSearch)
        btnHeaderBookmark = findViewById(R.id.btnHeaderBookmark)

        layoutMainFeed = findViewById(R.id.layoutMainFeed)
        layoutAudioHub = findViewById(R.id.layoutAudioHub)
        layoutCollection = findViewById(R.id.layoutCollection)
        layoutSettings = findViewById(R.id.layoutSettings)

        cardLastRead = findViewById(R.id.cardLastRead)
        tvLastReadLabel = findViewById(R.id.tvLastReadLabel)
        tvLastReadTitle = findViewById(R.id.tvLastReadTitle)
        btnContinueReading = findViewById(R.id.btnContinueReading)
        progressOverall = findViewById(R.id.progressOverall)
        tvOverallProgress = findViewById(R.id.tvOverallProgress)
        tvKidsBanner = findViewById(R.id.tvKidsBanner)

        tabSurah = findViewById(R.id.tabSurah)
        tabJuzuk = findViewById(R.id.tabJuzuk)
        tabBookmark = findViewById(R.id.tabBookmark)
        tabSearch = findViewById(R.id.tabSearch)
        tvTabSurah = findViewById(R.id.tvTabSurah)
        tvTabJuzuk = findViewById(R.id.tvTabJuzuk)
        tvTabBookmark = findViewById(R.id.tvTabBookmark)
        tvTabSearch = findViewById(R.id.tvTabSearch)
        indTabSurah = findViewById(R.id.indTabSurah)
        indTabJuzuk = findViewById(R.id.indTabJuzuk)
        indTabBookmark = findViewById(R.id.indTabBookmark)
        indTabSearch = findViewById(R.id.indTabSearch)
        dividerTabBar = findViewById(R.id.dividerTabBar)

        layoutSearchBar = findViewById(R.id.layoutSearchBar)
        ivSearchInputIcon = findViewById(R.id.ivSearchInputIcon)
        etSearch = findViewById(R.id.etSearch)
        btnClearSearch = findViewById(R.id.btnClearSearch)
        rvMainList = findViewById(R.id.rvMainList)
        layoutEmptyState = findViewById(R.id.layoutEmptyState)
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle)
        tvEmptyDesc = findViewById(R.id.tvEmptyDesc)

        tvAudioHubTitle = findViewById(R.id.tvAudioHubTitle)
        tvAudioHubDesc = findViewById(R.id.tvAudioHubDesc)
        cardQariAlafasy = findViewById(R.id.cardQariAlafasy)
        cardQariHusary = findViewById(R.id.cardQariHusary)
        cardQariAbdulBasit = findViewById(R.id.cardQariAbdulBasit)
        tvQariAlafasyName = findViewById(R.id.tvQariAlafasyName)
        tvQariAlafasyDesc = findViewById(R.id.tvQariAlafasyDesc)
        tvQariHusaryName = findViewById(R.id.tvQariHusaryName)
        tvQariHusaryDesc = findViewById(R.id.tvQariHusaryDesc)
        tvQariAbdulBasitName = findViewById(R.id.tvQariAbdulBasitName)
        tvQariAbdulBasitDesc = findViewById(R.id.tvQariAbdulBasitDesc)
        ivCheckAlafasy = findViewById(R.id.ivCheckAlafasy)
        ivCheckHusary = findViewById(R.id.ivCheckHusary)
        ivCheckAbdulBasit = findViewById(R.id.ivCheckAbdulBasit)

        tvCollectionTitle = findViewById(R.id.tvCollectionTitle)
        cardCollectionSummary = findViewById(R.id.cardCollectionSummary)
        tvCollectionProfile = findViewById(R.id.tvCollectionProfile)
        tvCollectionPinnedStat = findViewById(R.id.tvCollectionPinnedStat)
        tvCollectionReadStat = findViewById(R.id.tvCollectionReadStat)
        btnOpenPinnedList = findViewById(R.id.btnOpenPinnedList)

        tvSettingsTitle = findViewById(R.id.tvSettingsTitle)
        tvSettingsSectionDisplay = findViewById(R.id.tvSettingsSectionDisplay)
        tvSettingsSectionSystem = findViewById(R.id.tvSettingsSectionSystem)
        tvSettingsSectionAbout = findViewById(R.id.tvSettingsSectionAbout)
        cardSettingsDisplay = findViewById(R.id.cardSettingsDisplay)
        cardSettingsSystem = findViewById(R.id.cardSettingsSystem)
        cardSettingsAbout = findViewById(R.id.cardSettingsAbout)
        tvSetKidsTitle = findViewById(R.id.tvSetKidsTitle)
        tvSetKidsDesc = findViewById(R.id.tvSetKidsDesc)
        tvSetThemeTitle = findViewById(R.id.tvSetThemeTitle)
        tvSetThemeDesc = findViewById(R.id.tvSetThemeDesc)
        tvSetRumiTitle = findViewById(R.id.tvSetRumiTitle)
        tvSetRumiDesc = findViewById(R.id.tvSetRumiDesc)
        tvSetFontLabel = findViewById(R.id.tvSetFontLabel)
        btnFontDecrease = findViewById(R.id.btnFontDecrease)
        tvFontSizeValue = findViewById(R.id.tvFontSizeValue)
        btnFontIncrease = findViewById(R.id.btnFontIncrease)
        tvArabicPreview = findViewById(R.id.tvArabicPreview)
        tvSetReminderTitle = findViewById(R.id.tvSetReminderTitle)
        tvSetReminderDesc = findViewById(R.id.tvSetReminderDesc)
        tvSetUpdaterTitle = findViewById(R.id.tvSetUpdaterTitle)
        tvSetUpdaterDesc = findViewById(R.id.tvSetUpdaterDesc)
        btnCheckUpdate = findViewById(R.id.btnCheckUpdate)
        tvVersionInfo = findViewById(R.id.tvVersionInfo)
        tvDisclaimerBody = findViewById(R.id.tvDisclaimerBody)
        divSet1 = findViewById(R.id.divSet1)
        divSet2 = findViewById(R.id.divSet2)
        divSet3 = findViewById(R.id.divSet3)
        divSet4 = findViewById(R.id.divSet4)
        switchKidsMode = findViewById(R.id.switchKidsMode)
        switchDarkTheme = findViewById(R.id.switchDarkTheme)
        switchShowRumi = findViewById(R.id.switchShowRumi)

        dividerBottomNav = findViewById(R.id.dividerBottomNav)
        bottomNavContainer = findViewById(R.id.bottomNavContainer)
        navHome = findViewById(R.id.navHome)
        navSurah = findViewById(R.id.navSurah)
        navAudio = findViewById(R.id.navAudio)
        navCollection = findViewById(R.id.navCollection)
        navSettings = findViewById(R.id.navSettings)
        ivNavHome = findViewById(R.id.ivNavHome)
        ivNavSurah = findViewById(R.id.ivNavSurah)
        ivNavAudio = findViewById(R.id.ivNavAudio)
        ivNavCollection = findViewById(R.id.ivNavCollection)
        ivNavSettings = findViewById(R.id.ivNavSettings)
        tvNavHome = findViewById(R.id.tvNavHome)
        tvNavSurah = findViewById(R.id.tvNavSurah)
        tvNavAudio = findViewById(R.id.tvNavAudio)
        tvNavCollection = findViewById(R.id.tvNavCollection)
        tvNavSettings = findViewById(R.id.tvNavSettings)
    }

    private fun setupEdgeToEdge() {
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(sysBars.left, sysBars.top, sysBars.right, sysBars.bottom)
            insets
        }
    }

    private fun setupAdapters() {
        rvMainList.layoutManager = LinearLayoutManager(this)
        surahAdapter = SurahAdapter(
            onSurahClick = { surah -> onOpenSurah(surah) },
            onPlayClick = { surah -> onPlaySurah(surah) },
            onPinClick = { surah -> onTogglePinSurah(surah) }
        )
        juzukAdapter = JuzukAdapter(
            onJuzukClick = { juzuk -> onOpenJuzuk(juzuk) }
        )
        rvMainList.adapter = surahAdapter
    }

    private fun setupListeners() {
        // Suis pantas Dewasa / Kanak-Kanak di Header
        btnModePill.setOnClickListener {
            prefs.isKidsMode = !prefs.isKidsMode
            val modeName = getString(if (prefs.isKidsMode) R.string.mode_kids else R.string.mode_adult)
            Toast.makeText(this, getString(R.string.msg_mode_switched, modeName), Toast.LENGTH_SHORT).show()
            refreshAllUi()
        }

        btnHeaderSearch.setOnClickListener {
            currentSection = BottomSection.HOME
            currentTab = FeedTab.SEARCH
            refreshAllUi()
            etSearch.requestFocus()
        }

        btnHeaderBookmark.setOnClickListener {
            currentSection = BottomSection.HOME
            currentTab = FeedTab.BOOKMARK
            refreshAllUi()
        }

        btnContinueReading.setOnClickListener {
            val surah = SurahCatalog.getSurahByNumber(prefs.getLastReadSurah())
            onOpenSurah(surah)
        }

        // Tab Tengah
        tabSurah.setOnClickListener {
            currentTab = FeedTab.SURAH
            refreshFeedTabAndList()
        }
        tabJuzuk.setOnClickListener {
            currentTab = FeedTab.JUZUK
            refreshFeedTabAndList()
        }
        tabBookmark.setOnClickListener {
            currentTab = FeedTab.BOOKMARK
            refreshFeedTabAndList()
        }
        tabSearch.setOnClickListener {
            currentTab = FeedTab.SEARCH
            refreshFeedTabAndList()
            etSearch.requestFocus()
        }

        // Carian
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                btnClearSearch.visibility = if (searchQuery.isNotEmpty()) View.VISIBLE else View.GONE
                if (currentTab == FeedTab.SEARCH || currentSection == BottomSection.SURAH) {
                    refreshFeedListData()
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        btnClearSearch.setOnClickListener {
            etSearch.setText("")
        }

        // Audio Hub Qari Selection
        cardQariAlafasy.setOnClickListener { selectQari("alafasy") }
        cardQariHusary.setOnClickListener { selectQari("husary") }
        cardQariAbdulBasit.setOnClickListener { selectQari("abdul_basit") }

        // Koleksi
        btnOpenPinnedList.setOnClickListener {
            currentSection = BottomSection.HOME
            currentTab = FeedTab.BOOKMARK
            refreshAllUi()
        }

        // Tetapan
        switchKidsMode.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            prefs.isKidsMode = isChecked
            refreshAllUi()
        }

        switchDarkTheme.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            prefs.isDarkTheme = isChecked
            refreshAllUi()
        }

        switchShowRumi.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            prefs.showRumi = isChecked
        }

        btnFontDecrease.setOnClickListener {
            prefs.arabicFontSizeSp = prefs.arabicFontSizeSp - 2
            updateFontSizeUi()
        }

        btnFontIncrease.setOnClickListener {
            prefs.arabicFontSizeSp = prefs.arabicFontSizeSp + 2
            updateFontSizeUi()
        }

        btnCheckUpdate.setOnClickListener {
            Toast.makeText(this, getString(R.string.msg_updater_phase6), Toast.LENGTH_LONG).show()
        }

        // Bottom Navigation
        navHome.setOnClickListener {
            currentSection = BottomSection.HOME
            refreshAllUi()
        }
        navSurah.setOnClickListener {
            currentSection = BottomSection.SURAH
            currentTab = FeedTab.SURAH
            refreshAllUi()
        }
        navAudio.setOnClickListener {
            currentSection = BottomSection.AUDIO
            refreshAllUi()
        }
        navCollection.setOnClickListener {
            currentSection = BottomSection.COLLECTION
            refreshAllUi()
        }
        navSettings.setOnClickListener {
            currentSection = BottomSection.SETTINGS
            refreshAllUi()
        }
    }

    private fun selectQari(qariId: String) {
        prefs.selectedQariId = qariId
        val qari = SurahCatalog.getQariById(qariId)
        Toast.makeText(this, "Qari dipilih: ${qari.displayName}", Toast.LENGTH_SHORT).show()
        refreshAudioHubUi()
    }

    private fun onOpenSurah(surah: SurahInfo) {
        prefs.setLastRead(surah.number, 1)
        refreshHeroCard()
        Toast.makeText(
            this,
            getString(R.string.msg_reader_phase2, "Surah ${surah.rumiName}"),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun onOpenJuzuk(juzuk: JuzukInfo) {
        val surah = SurahCatalog.getSurahByNumber(juzuk.startSurah)
        prefs.setLastRead(surah.number, juzuk.startAyah)
        refreshHeroCard()
        Toast.makeText(
            this,
            getString(R.string.msg_reader_phase2, "Juzuk ${juzuk.number} (${juzuk.startLabel})"),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun onPlaySurah(surah: SurahInfo) {
        val qari = SurahCatalog.getQariById(prefs.selectedQariId)
        Toast.makeText(
            this,
            getString(R.string.msg_audio_phase4, qari.displayName, "Surah ${surah.rumiName}"),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun onTogglePinSurah(surah: SurahInfo) {
        val added = prefs.togglePinnedSurah(surah.number)
        val msgRes = if (added) R.string.msg_pinned_added else R.string.msg_pinned_removed
        Toast.makeText(this, getString(msgRes, "Surah ${surah.rumiName}"), Toast.LENGTH_SHORT).show()
        refreshFeedListData()
        refreshCollectionUi()
    }

    private fun refreshAllUi() {
        applyThemeColors()
        refreshModePillAndBanner()
        refreshSectionVisibility()
        refreshHeroCard()
        refreshFeedTabAndList()
        refreshAudioHubUi()
        refreshCollectionUi()
        refreshSettingsUi()
        refreshBottomNavState()
    }

    private fun refreshModePillAndBanner() {
        val isKids = prefs.isKidsMode
        val isDark = prefs.isDarkTheme

        if (isKids) {
            btnModePill.text = getString(R.string.mode_kids)
            btnModePill.setBackgroundResource(R.drawable.bg_pill_kids)
            btnModePill.setTextColor(ContextCompat.getColor(this, R.color.kids_accent))
            tvKidsBanner.visibility = View.VISIBLE
        } else {
            btnModePill.text = getString(R.string.mode_adult)
            btnModePill.setBackgroundResource(
                if (isDark) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
            )
            btnModePill.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
                )
            )
            tvKidsBanner.visibility = View.GONE
        }
    }

    private fun refreshSectionVisibility() {
        val isFeed = currentSection == BottomSection.HOME || currentSection == BottomSection.SURAH
        layoutMainFeed.visibility = if (isFeed) View.VISIBLE else View.GONE
        layoutAudioHub.visibility = if (currentSection == BottomSection.AUDIO) View.VISIBLE else View.GONE
        layoutCollection.visibility = if (currentSection == BottomSection.COLLECTION) View.VISIBLE else View.GONE
        layoutSettings.visibility = if (currentSection == BottomSection.SETTINGS) View.VISIBLE else View.GONE

        cardLastRead.visibility = if (currentSection == BottomSection.HOME) View.VISIBLE else View.GONE
    }

    private fun refreshHeroCard() {
        val lastSurah = SurahCatalog.getSurahByNumber(prefs.getLastReadSurah())
        val lastAyah = prefs.getLastReadAyah()
        val totalRead = prefs.getTotalReadAyahs()
        val pct = (totalRead * 100.0) / SurahCatalog.TOTAL_QURAN_AYAHS

        tvLastReadTitle.text = "Surah ${lastSurah.rumiName}, Ayat $lastAyah"
        progressOverall.progress = totalRead
        tvOverallProgress.text = String.format(
            Locale.US,
            "%d / 6,236 ayat • %.1f%%",
            totalRead,
            pct
        )
    }

    private fun refreshFeedTabAndList() {
        val isDark = prefs.isDarkTheme
        val activeColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
        )
        val inactiveColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_secondary else R.color.light_text_secondary
        )

        val tabs = listOf(
            Triple(FeedTab.SURAH, tvTabSurah, indTabSurah),
            Triple(FeedTab.JUZUK, tvTabJuzuk, indTabJuzuk),
            Triple(FeedTab.BOOKMARK, tvTabBookmark, indTabBookmark),
            Triple(FeedTab.SEARCH, tvTabSearch, indTabSearch)
        )

        for ((tab, tv, ind) in tabs) {
            val active = tab == currentTab
            tv.setTextColor(if (active) activeColor else inactiveColor)
            ind.setBackgroundColor(activeColor)
            ind.visibility = if (active) View.VISIBLE else View.INVISIBLE
        }

        val showSearch = currentTab == FeedTab.SEARCH || currentSection == BottomSection.SURAH
        layoutSearchBar.visibility = if (showSearch) View.VISIBLE else View.GONE

        refreshFeedListData()
    }

    private fun refreshFeedListData() {
        val isDark = prefs.isDarkTheme
        val pinned = prefs.getPinnedSurahs()
        val baseSurahs = SurahCatalog.getSurahsForMode(prefs.isKidsMode)

        when (currentTab) {
            FeedTab.JUZUK -> {
                if (rvMainList.adapter !== juzukAdapter) {
                    rvMainList.adapter = juzukAdapter
                }
                juzukAdapter.submitData(SurahCatalog.juzuks, isDark)
                showListOrEmpty(isEmpty = false, isBookmarkEmpty = false)
            }
            FeedTab.BOOKMARK -> {
                if (rvMainList.adapter !== surahAdapter) {
                    rvMainList.adapter = surahAdapter
                }
                val pinnedList = baseSurahs.filter { pinned.contains(it.number) }
                surahAdapter.submitData(pinnedList, pinned, isDark) { num ->
                    prefs.getSurahProgressPercent(num)
                }
                showListOrEmpty(isEmpty = pinnedList.isEmpty(), isBookmarkEmpty = true)
            }
            FeedTab.SURAH, FeedTab.SEARCH -> {
                if (rvMainList.adapter !== surahAdapter) {
                    rvMainList.adapter = surahAdapter
                }
                val filtered = if (searchQuery.isBlank()) {
                    baseSurahs
                } else {
                    val q = searchQuery.lowercase(Locale.ROOT)
                    baseSurahs.filter { s ->
                        s.number.toString() == q ||
                            s.rumiName.lowercase(Locale.ROOT).contains(q) ||
                            s.malayMeaning.lowercase(Locale.ROOT).contains(q) ||
                            s.arabicName.contains(searchQuery)
                    }
                }
                surahAdapter.submitData(filtered, pinned, isDark) { num ->
                    prefs.getSurahProgressPercent(num)
                }
                showListOrEmpty(isEmpty = filtered.isEmpty(), isBookmarkEmpty = false)
            }
        }
    }

    private fun showListOrEmpty(isEmpty: Boolean, isBookmarkEmpty: Boolean) {
        if (isEmpty) {
            rvMainList.visibility = View.GONE
            layoutEmptyState.visibility = View.VISIBLE
            tvEmptyTitle.setText(
                if (isBookmarkEmpty) R.string.empty_bookmark_title else R.string.empty_search_title
            )
            tvEmptyDesc.setText(
                if (isBookmarkEmpty) R.string.empty_bookmark_desc else R.string.empty_search_desc
            )
        } else {
            rvMainList.visibility = View.VISIBLE
            layoutEmptyState.visibility = View.GONE
        }
    }

    private fun refreshAudioHubUi() {
        val activeId = prefs.selectedQariId
        ivCheckAlafasy.visibility = if (activeId == "alafasy") View.VISIBLE else View.INVISIBLE
        ivCheckHusary.visibility = if (activeId == "husary") View.VISIBLE else View.INVISIBLE
        ivCheckAbdulBasit.visibility = if (activeId == "abdul_basit") View.VISIBLE else View.INVISIBLE
    }

    private fun refreshCollectionUi() {
        val modeName = getString(if (prefs.isKidsMode) R.string.mode_kids else R.string.mode_adult)
        tvCollectionProfile.text = getString(R.string.collection_profile_format, modeName)
        tvCollectionPinnedStat.text = getString(
            R.string.collection_pinned_count,
            prefs.getPinnedSurahs().size
        )
        tvCollectionReadStat.text = getString(
            R.string.collection_read_count,
            prefs.getTotalReadAyahs()
        )
    }

    private fun refreshSettingsUi() {
        isUpdatingSwitches = true
        switchKidsMode.isChecked = prefs.isKidsMode
        switchDarkTheme.isChecked = prefs.isDarkTheme
        switchShowRumi.isChecked = prefs.showRumi
        isUpdatingSwitches = false
        updateFontSizeUi()
    }

    private fun updateFontSizeUi() {
        val baseSize = prefs.arabicFontSizeSp
        val effectiveSize = if (prefs.isKidsMode) (baseSize + 4).coerceAtMost(44) else baseSize
        tvFontSizeValue.text = "${effectiveSize}sp"
        tvArabicPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, effectiveSize.toFloat())
    }

    private fun refreshBottomNavState() {
        val isDark = prefs.isDarkTheme
        val activeColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
        )
        val inactiveColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_secondary else R.color.light_text_secondary
        )

        val navItems = listOf(
            Triple(BottomSection.HOME, ivNavHome, tvNavHome),
            Triple(BottomSection.SURAH, ivNavSurah, tvNavSurah),
            Triple(BottomSection.AUDIO, ivNavAudio, tvNavAudio),
            Triple(BottomSection.COLLECTION, ivNavCollection, tvNavCollection),
            Triple(BottomSection.SETTINGS, ivNavSettings, tvNavSettings)
        )

        for ((section, iv, tv) in navItems) {
            val color = if (section == currentSection) activeColor else inactiveColor
            ImageViewCompat.setImageTintList(iv, ColorStateList.valueOf(color))
            tv.setTextColor(color)
        }
    }

    @Suppress("DEPRECATION")
    private fun applyThemeColors() {
        val isDark = prefs.isDarkTheme
        val bgColor = ContextCompat.getColor(this, if (isDark) R.color.dark_bg else R.color.light_bg)
        val navBgColor = ContextCompat.getColor(this, if (isDark) R.color.dark_nav_bg else R.color.light_nav_bg)
        val primaryText = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_primary else R.color.light_text_primary
        )
        val secondaryText = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_secondary else R.color.light_text_secondary
        )
        val mutedText = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_muted else R.color.light_text_muted
        )
        val accentTeal = ContextCompat.getColor(
            this, if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
        )
        val accentGold = ContextCompat.getColor(
            this, if (isDark) R.color.dark_accent_gold else R.color.light_accent_gold
        )
        val strokeColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_card_stroke else R.color.light_card_stroke
        )

        window.statusBarColor = bgColor
        window.navigationBarColor = navBgColor
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark

        rootContainer.setBackgroundColor(bgColor)
        bottomNavContainer.setBackgroundColor(navBgColor)
        dividerTabBar.setBackgroundColor(strokeColor)
        dividerBottomNav.setBackgroundColor(strokeColor)

        val cardBgRes = if (isDark) R.drawable.bg_card_dark else R.drawable.bg_card_light
        val heroBgRes = if (isDark) R.drawable.bg_hero_card_dark else R.drawable.bg_hero_card_light
        val btnOutlineRes = if (isDark) R.drawable.bg_button_outline_teal_dark else R.drawable.bg_button_outline_teal_light
        val pillRes = if (isDark) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
        val inputRes = if (isDark) R.drawable.bg_input_dark else R.drawable.bg_input_light

        // Header
        tvAppTitle.setTextColor(primaryText)
        tvAppSubtitle.setTextColor(secondaryText)
        ImageViewCompat.setImageTintList(btnHeaderSearch, ColorStateList.valueOf(secondaryText))
        ImageViewCompat.setImageTintList(btnHeaderBookmark, ColorStateList.valueOf(secondaryText))

        // Hero Card
        cardLastRead.setBackgroundResource(heroBgRes)
        tvLastReadLabel.setTextColor(secondaryText)
        tvLastReadTitle.setTextColor(primaryText)
        btnContinueReading.setBackgroundResource(btnOutlineRes)
        btnContinueReading.setTextColor(accentTeal)
        tvOverallProgress.setTextColor(secondaryText)

        // Search Bar & Empty State
        layoutSearchBar.setBackgroundResource(inputRes)
        ImageViewCompat.setImageTintList(ivSearchInputIcon, ColorStateList.valueOf(mutedText))
        ImageViewCompat.setImageTintList(btnClearSearch, ColorStateList.valueOf(mutedText))
        etSearch.setTextColor(primaryText)
        etSearch.setHintTextColor(mutedText)
        tvEmptyTitle.setTextColor(primaryText)
        tvEmptyDesc.setTextColor(secondaryText)

        // Audio Hub
        tvAudioHubTitle.setTextColor(primaryText)
        tvAudioHubDesc.setTextColor(secondaryText)
        listOf(cardQariAlafasy, cardQariHusary, cardQariAbdulBasit).forEach { it.setBackgroundResource(cardBgRes) }
        listOf(tvQariAlafasyName, tvQariHusaryName, tvQariAbdulBasitName).forEach { it.setTextColor(primaryText) }
        listOf(tvQariAlafasyDesc, tvQariHusaryDesc, tvQariAbdulBasitDesc).forEach { it.setTextColor(secondaryText) }

        // Collection
        tvCollectionTitle.setTextColor(primaryText)
        cardCollectionSummary.setBackgroundResource(heroBgRes)
        tvCollectionProfile.setTextColor(accentTeal)
        tvCollectionPinnedStat.setTextColor(primaryText)
        tvCollectionReadStat.setTextColor(secondaryText)
        btnOpenPinnedList.setBackgroundResource(btnOutlineRes)
        btnOpenPinnedList.setTextColor(accentTeal)

        // Settings
        tvSettingsTitle.setTextColor(primaryText)
        listOf(tvSettingsSectionDisplay, tvSettingsSectionSystem, tvSettingsSectionAbout).forEach {
            it.setTextColor(accentGold)
        }
        listOf(cardSettingsDisplay, cardSettingsSystem, cardSettingsAbout).forEach {
            it.setBackgroundResource(cardBgRes)
        }
        listOf(
            tvSetKidsTitle, tvSetThemeTitle, tvSetRumiTitle, tvSetFontLabel,
            tvArabicPreview, tvSetReminderTitle, tvSetUpdaterTitle
        ).forEach { it.setTextColor(primaryText) }
        listOf(
            tvSetKidsDesc, tvSetThemeDesc, tvSetRumiDesc,
            tvSetReminderDesc, tvSetUpdaterDesc, tvDisclaimerBody
        ).forEach { it.setTextColor(secondaryText) }
        listOf(divSet1, divSet2, divSet3, divSet4).forEach { it.setBackgroundColor(strokeColor) }
        btnFontDecrease.setBackgroundResource(pillRes)
        btnFontDecrease.setTextColor(primaryText)
        btnFontIncrease.setBackgroundResource(pillRes)
        btnFontIncrease.setTextColor(primaryText)
        tvFontSizeValue.setTextColor(accentTeal)
        btnCheckUpdate.setBackgroundResource(btnOutlineRes)
        btnCheckUpdate.setTextColor(accentTeal)
        tvVersionInfo.setTextColor(accentTeal)
    }
}

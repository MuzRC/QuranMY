package com.muzrc.quranmy

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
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
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.audio.QuranAudioStore
import com.muzrc.quranmy.data.QuranPrefs
import com.muzrc.quranmy.data.QuranRepository
import com.muzrc.quranmy.data.ReadingProgressManager
import com.muzrc.quranmy.data.SurahCatalog
import com.muzrc.quranmy.model.AyahBookmark
import com.muzrc.quranmy.model.JuzukInfo
import com.muzrc.quranmy.model.SurahInfo
import com.muzrc.quranmy.reminder.DailyReminderManager
import com.muzrc.quranmy.security.KidsPinSecurity
import com.muzrc.quranmy.ui.AyahBookmarkAdapter
import com.muzrc.quranmy.ui.AyahSearchAdapter
import com.muzrc.quranmy.ui.JuzukAdapter
import com.muzrc.quranmy.ui.KidsExitGateDialog
import com.muzrc.quranmy.ui.SurahAdapter
import com.muzrc.quranmy.updater.ApkDownloadService
import com.muzrc.quranmy.updater.ApkInstaller
import com.muzrc.quranmy.updater.DownloadSnapshot
import com.muzrc.quranmy.updater.DownloadState
import com.muzrc.quranmy.updater.RemoteVersionInfo
import com.muzrc.quranmy.updater.UpdateCheckResult
import com.muzrc.quranmy.updater.UpdateManager
import com.muzrc.quranmy.util.QuranFontHelper
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity(), ApkDownloadService.Listener {

    private enum class BottomSection { HOME, SURAH, AUDIO, COLLECTION, SETTINGS }
    private enum class FeedTab { SURAH, JUZUK, BOOKMARK, SEARCH }
    private enum class BookmarkFilter { AYAH, SURAH }
    private enum class SearchScope { AYAH, SURAH }

    private lateinit var prefs: QuranPrefs
    private lateinit var progressManager: ReadingProgressManager
    private lateinit var kidsPinSecurity: KidsPinSecurity
    private lateinit var surahAdapter: SurahAdapter
    private lateinit var juzukAdapter: JuzukAdapter
    private lateinit var ayahBookmarkAdapter: AyahBookmarkAdapter
    private lateinit var ayahSearchAdapter: AyahSearchAdapter

    private val searchExecutor = Executors.newSingleThreadExecutor()
    private val updateCheckExecutor = Executors.newSingleThreadExecutor()
    private var availableRemoteUpdate: RemoteVersionInfo? = null
    private var isCheckingUpdate: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingSearchRunnable: Runnable? = null

    private var currentSection: BottomSection = BottomSection.HOME
    private var currentTab: FeedTab = FeedTab.SURAH
    private var currentBookmarkFilter: BookmarkFilter = BookmarkFilter.AYAH
    private var currentSearchScope: SearchScope = SearchScope.AYAH
    private var searchQuery: String = ""
    private var isUpdatingSwitches: Boolean = false
    private var pendingReminderTestAfterPermission: Boolean = false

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

    // Hero Card & Streak
    private lateinit var cardLastRead: LinearLayout
    private lateinit var tvLastReadLabel: TextView
    private lateinit var tvLastReadTitle: TextView
    private lateinit var btnContinueReading: TextView
    private lateinit var progressOverall: ProgressBar
    private lateinit var tvOverallProgress: TextView
    private lateinit var tvStreakLabel: TextView
    private lateinit var tvTodayRead: TextView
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

    // Sub-Filters
    private lateinit var layoutBookmarkFilter: LinearLayout
    private lateinit var btnFilterBookmarkAyah: TextView
    private lateinit var btnFilterBookmarkSurah: TextView
    private lateinit var layoutSearchScope: LinearLayout
    private lateinit var btnScopeSearchAyah: TextView
    private lateinit var btnScopeSearchSurah: TextView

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
    private lateinit var tvAudioSectionControls: TextView
    private lateinit var cardAudioControls: LinearLayout
    private lateinit var tvAudioSpeedLabel: TextView
    private lateinit var btnHubSpeedSlow: TextView
    private lateinit var btnHubSpeedNormal: TextView
    private lateinit var tvAudioRepeatLabel: TextView
    private lateinit var btnHubRepeatOff: TextView
    private lateinit var btnHubRepeat3x: TextView
    private lateinit var btnHubRepeatInf: TextView
    private lateinit var tvAudioSectionStorage: TextView
    private lateinit var cardAudioStorage: LinearLayout
    private lateinit var tvAudioStorageSummary: TextView
    private lateinit var tvAudioStorageBreakdown: TextView
    private lateinit var btnClearAllAudioCache: TextView

    // Collection Views
    private lateinit var tvCollectionTitle: TextView
    private lateinit var cardCollectionSummary: LinearLayout
    private lateinit var tvCollectionProfile: TextView
    private lateinit var tvCollectionPinnedStat: TextView
    private lateinit var tvCollectionReadStat: TextView
    private lateinit var tvCollectionSurahDoneStat: TextView
    private lateinit var progressCollectionOverall: ProgressBar
    private lateinit var tvCollectionStreakStat: TextView
    private lateinit var tvCollectionTodayStat: TextView
    private lateinit var btnOpenPinnedList: TextView
    private lateinit var btnResetProfileProgress: TextView

    // Settings Views (Fasa 5 additions included)
    private lateinit var tvSettingsTitle: TextView
    private lateinit var tvSettingsSectionDisplay: TextView
    private lateinit var tvSettingsSectionSystem: TextView
    private lateinit var tvSettingsSectionAbout: TextView
    private lateinit var tvKidsSettingsLockedNote: TextView
    private lateinit var cardSettingsDisplay: LinearLayout
    private lateinit var cardSettingsSystem: LinearLayout
    private lateinit var cardSettingsAbout: LinearLayout
    private lateinit var tvSetKidsTitle: TextView
    private lateinit var tvSetKidsDesc: TextView
    private lateinit var rowKidsPinManage: LinearLayout
    private lateinit var tvKidsPinTitle: TextView
    private lateinit var tvKidsPinStatus: TextView
    private lateinit var btnManageKidsPin: TextView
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
    private lateinit var switchDailyReminder: SwitchCompat
    private lateinit var layoutReminderTimeRow: LinearLayout
    private lateinit var tvReminderTimeValue: TextView
    private lateinit var btnReminderPickTime: TextView
    private lateinit var btnReminderTest: TextView
    private lateinit var tvSetUpdaterTitle: TextView
    private lateinit var tvSetUpdaterDesc: TextView
    private lateinit var btnCheckUpdate: TextView
    private lateinit var tvUpdaterStatus: TextView
    private lateinit var tvUpdaterReleaseNotes: TextView
    private lateinit var progressUpdaterDownload: ProgressBar
    private lateinit var btnDownloadUpdate: TextView
    private lateinit var btnInstallSavedApk: TextView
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
        progressManager = ReadingProgressManager(this)
        kidsPinSecurity = KidsPinSecurity(this)
        bindViews()
        setupEdgeToEdge()
        setupAdapters()
        setupListeners()
        updateVersionLabel()
        DailyReminderManager.syncSchedule(this)
        refreshAllUi()
    }

    override fun onStart() {
        super.onStart()
        ApkDownloadService.addListener(this)
        refreshUpdaterUi()
    }

    override fun onStop() {
        super.onStop()
        ApkDownloadService.removeListener(this)
    }

    override fun onResume() {
        super.onResume()
        refreshHeroCard()
        refreshAudioHubUi()
        refreshSettingsUi()
        refreshCollectionUi()
        refreshFeedListData()
        refreshUpdaterUi()

        // Jika pengguna baru kembali selepas beri izin "Pasang aplikasi tidak diketahui", terus sambung pasang
        val pendingFile = ApkInstaller.getPendingInstallFile()
        if (pendingFile != null && ApkInstaller.canRequestPackageInstalls(this)) {
            ApkInstaller.clearPendingInstall()
            ApkInstaller.launchInstall(this, pendingFile, openSettingsIfMissingPermission = false)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        pendingSearchRunnable?.let { mainHandler.removeCallbacks(it) }
        searchExecutor.shutdownNow()
        updateCheckExecutor.shutdownNow()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_POST_NOTIFICATIONS) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (granted) {
                if (pendingReminderTestAfterPermission) {
                    pendingReminderTestAfterPermission = false
                    DailyReminderManager.showReminderNotification(this, isTest = true)
                    Toast.makeText(this, R.string.msg_reminder_test_sent, Toast.LENGTH_SHORT).show()
                } else {
                    activateDailyReminder()
                }
            } else {
                pendingReminderTestAfterPermission = false
                prefs.isDailyReminderEnabled = false
                DailyReminderManager.cancelReminder(this)
                refreshSettingsUi()
                Toast.makeText(this, R.string.msg_reminder_permission_needed, Toast.LENGTH_LONG).show()
            }
        }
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
        tvStreakLabel = findViewById(R.id.tvStreakLabel)
        tvTodayRead = findViewById(R.id.tvTodayRead)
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

        layoutBookmarkFilter = findViewById(R.id.layoutBookmarkFilter)
        btnFilterBookmarkAyah = findViewById(R.id.btnFilterBookmarkAyah)
        btnFilterBookmarkSurah = findViewById(R.id.btnFilterBookmarkSurah)
        layoutSearchScope = findViewById(R.id.layoutSearchScope)
        btnScopeSearchAyah = findViewById(R.id.btnScopeSearchAyah)
        btnScopeSearchSurah = findViewById(R.id.btnScopeSearchSurah)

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
        tvAudioSectionControls = findViewById(R.id.tvAudioSectionControls)
        cardAudioControls = findViewById(R.id.cardAudioControls)
        tvAudioSpeedLabel = findViewById(R.id.tvAudioSpeedLabel)
        btnHubSpeedSlow = findViewById(R.id.btnHubSpeedSlow)
        btnHubSpeedNormal = findViewById(R.id.btnHubSpeedNormal)
        tvAudioRepeatLabel = findViewById(R.id.tvAudioRepeatLabel)
        btnHubRepeatOff = findViewById(R.id.btnHubRepeatOff)
        btnHubRepeat3x = findViewById(R.id.btnHubRepeat3x)
        btnHubRepeatInf = findViewById(R.id.btnHubRepeatInf)
        tvAudioSectionStorage = findViewById(R.id.tvAudioSectionStorage)
        cardAudioStorage = findViewById(R.id.cardAudioStorage)
        tvAudioStorageSummary = findViewById(R.id.tvAudioStorageSummary)
        tvAudioStorageBreakdown = findViewById(R.id.tvAudioStorageBreakdown)
        btnClearAllAudioCache = findViewById(R.id.btnClearAllAudioCache)

        tvCollectionTitle = findViewById(R.id.tvCollectionTitle)
        cardCollectionSummary = findViewById(R.id.cardCollectionSummary)
        tvCollectionProfile = findViewById(R.id.tvCollectionProfile)
        tvCollectionPinnedStat = findViewById(R.id.tvCollectionPinnedStat)
        tvCollectionReadStat = findViewById(R.id.tvCollectionReadStat)
        tvCollectionSurahDoneStat = findViewById(R.id.tvCollectionSurahDoneStat)
        progressCollectionOverall = findViewById(R.id.progressCollectionOverall)
        tvCollectionStreakStat = findViewById(R.id.tvCollectionStreakStat)
        tvCollectionTodayStat = findViewById(R.id.tvCollectionTodayStat)
        btnOpenPinnedList = findViewById(R.id.btnOpenPinnedList)
        btnResetProfileProgress = findViewById(R.id.btnResetProfileProgress)

        tvSettingsTitle = findViewById(R.id.tvSettingsTitle)
        tvSettingsSectionDisplay = findViewById(R.id.tvSettingsSectionDisplay)
        tvSettingsSectionSystem = findViewById(R.id.tvSettingsSectionSystem)
        tvSettingsSectionAbout = findViewById(R.id.tvSettingsSectionAbout)
        tvKidsSettingsLockedNote = findViewById(R.id.tvKidsSettingsLockedNote)
        cardSettingsDisplay = findViewById(R.id.cardSettingsDisplay)
        cardSettingsSystem = findViewById(R.id.cardSettingsSystem)
        cardSettingsAbout = findViewById(R.id.cardSettingsAbout)
        tvSetKidsTitle = findViewById(R.id.tvSetKidsTitle)
        tvSetKidsDesc = findViewById(R.id.tvSetKidsDesc)
        rowKidsPinManage = findViewById(R.id.rowKidsPinManage)
        tvKidsPinTitle = findViewById(R.id.tvKidsPinTitle)
        tvKidsPinStatus = findViewById(R.id.tvKidsPinStatus)
        btnManageKidsPin = findViewById(R.id.btnManageKidsPin)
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
        switchDailyReminder = findViewById(R.id.switchDailyReminder)
        layoutReminderTimeRow = findViewById(R.id.layoutReminderTimeRow)
        tvReminderTimeValue = findViewById(R.id.tvReminderTimeValue)
        btnReminderPickTime = findViewById(R.id.btnReminderPickTime)
        btnReminderTest = findViewById(R.id.btnReminderTest)
        tvSetUpdaterTitle = findViewById(R.id.tvSetUpdaterTitle)
        tvSetUpdaterDesc = findViewById(R.id.tvSetUpdaterDesc)
        btnCheckUpdate = findViewById(R.id.btnCheckUpdate)
        tvUpdaterStatus = findViewById(R.id.tvUpdaterStatus)
        tvUpdaterReleaseNotes = findViewById(R.id.tvUpdaterReleaseNotes)
        progressUpdaterDownload = findViewById(R.id.progressUpdaterDownload)
        btnDownloadUpdate = findViewById(R.id.btnDownloadUpdate)
        btnInstallSavedApk = findViewById(R.id.btnInstallSavedApk)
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
        val arabicTf = QuranFontHelper.getArabicTypeface(this)
        tvArabicPreview.typeface = arabicTf

        rvMainList.layoutManager = LinearLayoutManager(this)
        surahAdapter = SurahAdapter(
            onSurahClick = { surah -> onOpenSurah(surah, 1) },
            onPlayClick = { surah -> onPlaySurah(surah) },
            onPinClick = { surah -> onTogglePinSurah(surah) }
        )
        juzukAdapter = JuzukAdapter(
            onJuzukClick = { juzuk -> onOpenJuzuk(juzuk) }
        )
        ayahBookmarkAdapter = AyahBookmarkAdapter(
            onItemClick = { bm -> onOpenReader(bm.surahNumber, bm.ayahNumber, false) },
            onDeleteClick = { bm -> onDeleteAyahBookmark(bm) }
        )
        ayahSearchAdapter = AyahSearchAdapter(
            arabicTypeface = arabicTf,
            onResultClick = { res -> onOpenReader(res.surahNumber, res.ayahNumber, false) }
        )
        rvMainList.adapter = surahAdapter
    }

    private fun setupListeners() {
        // Pil Tukar Mod Dewasa / Kanak-Kanak (Dilindungi bila keluar daripada Mod Kanak-Kanak)
        btnModePill.setOnClickListener {
            requestToggleKidsMode(!prefs.isKidsMode)
        }

        btnHeaderSearch.setOnClickListener {
            currentSection = BottomSection.HOME
            currentTab = FeedTab.SEARCH
            currentSearchScope = SearchScope.AYAH
            refreshAllUi()
            etSearch.requestFocus()
        }

        btnHeaderBookmark.setOnClickListener {
            currentSection = BottomSection.HOME
            currentTab = FeedTab.BOOKMARK
            refreshAllUi()
        }

        btnContinueReading.setOnClickListener {
            onOpenReader(prefs.getLastReadSurah(), prefs.getLastReadAyah(), false)
        }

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
            currentSearchScope = SearchScope.AYAH
            refreshFeedTabAndList()
            etSearch.requestFocus()
        }

        btnFilterBookmarkAyah.setOnClickListener {
            currentBookmarkFilter = BookmarkFilter.AYAH
            refreshSubFilterPills()
            refreshFeedListData()
        }
        btnFilterBookmarkSurah.setOnClickListener {
            currentBookmarkFilter = BookmarkFilter.SURAH
            refreshSubFilterPills()
            refreshFeedListData()
        }

        btnScopeSearchAyah.setOnClickListener {
            currentSearchScope = SearchScope.AYAH
            refreshSubFilterPills()
            refreshFeedListData()
        }
        btnScopeSearchSurah.setOnClickListener {
            currentSearchScope = SearchScope.SURAH
            refreshSubFilterPills()
            refreshFeedListData()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                btnClearSearch.visibility = if (searchQuery.isNotEmpty()) View.VISIBLE else View.GONE
                if (currentTab == FeedTab.SEARCH || currentSection == BottomSection.SURAH) {
                    scheduleSearchRefresh()
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        btnClearSearch.setOnClickListener {
            etSearch.setText("")
        }

        // Audio Hub Listeners
        cardQariAlafasy.setOnClickListener { selectQari("alafasy") }
        cardQariHusary.setOnClickListener { selectQari("husary") }
        cardQariAbdulBasit.setOnClickListener { selectQari("abdul_basit") }

        btnHubSpeedSlow.setOnClickListener {
            prefs.audioSpeed = 0.75f
            refreshAudioHubUi()
        }
        btnHubSpeedNormal.setOnClickListener {
            prefs.audioSpeed = 1.0f
            refreshAudioHubUi()
        }
        btnHubRepeatOff.setOnClickListener {
            prefs.audioRepeatMode = "off"
            refreshAudioHubUi()
        }
        btnHubRepeat3x.setOnClickListener {
            prefs.audioRepeatMode = "3x"
            refreshAudioHubUi()
        }
        btnHubRepeatInf.setOnClickListener {
            prefs.audioRepeatMode = "inf"
            refreshAudioHubUi()
        }
        btnClearAllAudioCache.setOnClickListener {
            showClearAudioCacheDialog()
        }

        btnOpenPinnedList.setOnClickListener {
            currentSection = BottomSection.HOME
            currentTab = FeedTab.BOOKMARK
            refreshAllUi()
        }

        btnResetProfileProgress.setOnClickListener {
            showResetProfileDialog()
        }

        // Tetapan Mod Kanak-Kanak & PIN (Fasa 5)
        switchKidsMode.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            requestToggleKidsMode(isChecked)
        }

        btnManageKidsPin.setOnClickListener {
            showManageKidsPinDialog()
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

        // Peringatan Bacaan Harian (Fasa 5)
        switchDailyReminder.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitches) return@setOnCheckedChangeListener
            if (isChecked) {
                if (DailyReminderManager.hasNotificationPermission(this)) {
                    activateDailyReminder()
                } else {
                    pendingReminderTestAfterPermission = false
                    requestNotificationPermissionIfNeeded()
                }
            } else {
                prefs.isDailyReminderEnabled = false
                DailyReminderManager.cancelReminder(this)
                refreshReminderUi()
                Toast.makeText(this, R.string.msg_reminder_disabled, Toast.LENGTH_SHORT).show()
            }
        }

        btnReminderPickTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, selectedHour, selectedMinute ->
                    prefs.reminderHour = selectedHour
                    prefs.reminderMinute = selectedMinute
                    if (prefs.isDailyReminderEnabled) {
                        DailyReminderManager.scheduleNextReminder(this, selectedHour, selectedMinute)
                        Toast.makeText(
                            this,
                            getString(
                                R.string.msg_reminder_enabled,
                                DailyReminderManager.formatTime(selectedHour, selectedMinute)
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    refreshReminderUi()
                },
                prefs.reminderHour,
                prefs.reminderMinute,
                true
            ).show()
        }

        btnReminderTest.setOnClickListener {
            if (DailyReminderManager.hasNotificationPermission(this)) {
                DailyReminderManager.showReminderNotification(this, isTest = true)
                Toast.makeText(this, R.string.msg_reminder_test_sent, Toast.LENGTH_SHORT).show()
            } else {
                pendingReminderTestAfterPermission = true
                requestNotificationPermissionIfNeeded()
            }
        }

        btnCheckUpdate.setOnClickListener {
            startManualUpdateCheck()
        }

        btnDownloadUpdate.setOnClickListener {
            val snap = ApkDownloadService.latestSnapshot
            if (snap.state == DownloadState.DOWNLOADING) {
                ApkDownloadService.cancelDownload(this)
            } else {
                val remote = availableRemoteUpdate ?: return@setOnClickListener
                ApkDownloadService.startDownload(this, remote.downloadUrl, remote.latestVersion)
            }
        }

        btnInstallSavedApk.setOnClickListener {
            val savedApk = UpdateManager.findSavedValidApk(this)
            if (savedApk == null) {
                Toast.makeText(this, R.string.updater_invalid_apk, Toast.LENGTH_SHORT).show()
                refreshUpdaterUi()
                return@setOnClickListener
            }
            val result = ApkInstaller.launchInstall(this, savedApk, openSettingsIfMissingPermission = true)
            if (result == ApkInstaller.InstallLaunchResult.PERMISSION_REQUIRED) {
                Toast.makeText(this, R.string.updater_permission_needed, Toast.LENGTH_LONG).show()
            } else if (result == ApkInstaller.InstallLaunchResult.INVALID_FILE || result == ApkInstaller.InstallLaunchResult.ERROR) {
                Toast.makeText(this, R.string.updater_invalid_apk, Toast.LENGTH_SHORT).show()
            }
        }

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

    // --- Pengurusan Mod Kanak-Kanak & Kunci Ibu Bapa (Fasa 5) ---

    private fun requestToggleKidsMode(targetKidsMode: Boolean) {
        if (targetKidsMode) {
            // Dewasa -> Kanak-Kanak: Terus aktif serta-merta
            prefs.isKidsMode = true
            Toast.makeText(
                this,
                getString(R.string.msg_mode_switched, getString(R.string.mode_kids)),
                Toast.LENGTH_SHORT
            ).show()
            refreshAllUi()
        } else {
            // Kanak-Kanak -> Dewasa: Wajib lalui Pintu Kunci Ibu Bapa (Tekan Lama 3s atau PIN 4-digit)
            KidsExitGateDialog.show(
                context = this,
                isDarkTheme = prefs.isDarkTheme,
                pinSecurity = kidsPinSecurity,
                onUnlocked = {
                    prefs.isKidsMode = false
                    Toast.makeText(
                        this,
                        getString(R.string.msg_mode_switched, getString(R.string.mode_adult)),
                        Toast.LENGTH_SHORT
                    ).show()
                    refreshAllUi()
                },
                onCancelled = {
                    refreshSettingsUi()
                }
            )
        }
    }

    private fun showManageKidsPinDialog() {
        val hasPin = kidsPinSecurity.isPinEnabled()
        val options = if (hasPin) {
            arrayOf(
                getString(R.string.kids_pin_opt_change),
                getString(R.string.kids_pin_opt_remove)
            )
        } else {
            arrayOf(getString(R.string.kids_pin_opt_set))
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.kids_pin_dialog_title)
            .setItems(options) { _, which ->
                if (!hasPin || which == 0) {
                    showCreateKidsPinDialog()
                } else {
                    kidsPinSecurity.clearPin()
                    refreshSettingsUi()
                    Toast.makeText(this, R.string.kids_pin_removed_msg, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showCreateKidsPinDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            filters = arrayOf(InputFilter.LengthFilter(4))
            hint = getString(R.string.kids_gate_pin_hint)
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setPadding(40, 28, 40, 28)
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.kids_pin_create_title)
            .setMessage(R.string.kids_pin_create_msg)
            .setView(input)
            .setPositiveButton(R.string.kids_pin_save) { _, _ ->
                val pin = input.text?.toString()?.trim().orEmpty()
                if (kidsPinSecurity.setPin(pin)) {
                    refreshSettingsUi()
                    Toast.makeText(this, R.string.kids_pin_saved_msg, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, R.string.kids_gate_pin_invalid_len, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    // --- Peringatan Bacaan Harian (Fasa 5) ---

    private fun activateDailyReminder() {
        prefs.isDailyReminderEnabled = true
        DailyReminderManager.scheduleNextReminder(this, prefs.reminderHour, prefs.reminderMinute)
        refreshReminderUi()
        Toast.makeText(
            this,
            getString(
                R.string.msg_reminder_enabled,
                DailyReminderManager.formatTime(prefs.reminderHour, prefs.reminderMinute)
            ),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQ_POST_NOTIFICATIONS
            )
        }
    }

    private fun refreshReminderUi() {
        isUpdatingSwitches = true
        switchDailyReminder.isChecked = prefs.isDailyReminderEnabled
        isUpdatingSwitches = false

        val timeText = DailyReminderManager.formatTime(prefs.reminderHour, prefs.reminderMinute)
        tvReminderTimeValue.text = getString(R.string.settings_reminder_time_format, timeText)
        layoutReminderTimeRow.alpha = if (prefs.isDailyReminderEnabled) 1.0f else 0.6f
    }

    private fun showClearAudioCacheDialog() {
        val (count, bytes) = QuranAudioStore.getTotalStats(this)
        if (count == 0) {
            Toast.makeText(this, R.string.msg_audio_cache_cleared, Toast.LENGTH_SHORT).show()
            return
        }
        val sizeStr = QuranAudioStore.formatBytes(bytes)
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_clear_audio_title)
            .setMessage(getString(R.string.dialog_clear_audio_msg, count, sizeStr))
            .setPositiveButton(R.string.dialog_clear_audio_confirm) { _, _ ->
                QuranAudioStore.clearAllAudioCache(this)
                Toast.makeText(this, R.string.msg_audio_cache_cleared, Toast.LENGTH_SHORT).show()
                refreshAudioHubUi()
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showResetProfileDialog() {
        val isKids = prefs.isKidsMode
        val modeName = getString(if (isKids) R.string.mode_kids else R.string.mode_adult)
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_reset_profile_title)
            .setMessage(getString(R.string.dialog_reset_profile_msg, modeName))
            .setPositiveButton(R.string.dialog_reset_confirm) { _, _ ->
                progressManager.resetProfileProgress(isKids)
                Toast.makeText(
                    this,
                    getString(R.string.msg_profile_reset_done, modeName),
                    Toast.LENGTH_SHORT
                ).show()
                refreshHeroCard()
                refreshCollectionUi()
                refreshFeedListData()
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    // --- Sistem In-App Updater (Fasa 6) ---

    private fun startManualUpdateCheck() {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        btnCheckUpdate.isEnabled = false
        btnCheckUpdate.alpha = 0.55f
        tvUpdaterStatus.setText(R.string.updater_status_checking)

        updateCheckExecutor.execute {
            val result = UpdateManager.checkForUpdate(this)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                isCheckingUpdate = false
                btnCheckUpdate.isEnabled = true
                btnCheckUpdate.alpha = 1.0f

                when (result) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        availableRemoteUpdate = result.remote
                        tvUpdaterStatus.text = getString(
                            R.string.updater_status_available,
                            result.remote.latestVersion,
                            result.remote.versionCode
                        )
                        if (result.remote.releaseNotes.isNotBlank()) {
                            tvUpdaterReleaseNotes.visibility = View.VISIBLE
                            tvUpdaterReleaseNotes.text = result.remote.releaseNotes
                        } else {
                            tvUpdaterReleaseNotes.visibility = View.GONE
                        }
                    }
                    is UpdateCheckResult.UpToDate -> {
                        availableRemoteUpdate = null
                        tvUpdaterReleaseNotes.visibility = View.GONE
                        tvUpdaterStatus.text = getString(
                            R.string.updater_status_uptodate,
                            result.currentVersion
                        )
                    }
                    is UpdateCheckResult.Error -> {
                        tvUpdaterStatus.text = getString(
                            R.string.updater_status_error,
                            result.message
                        )
                    }
                }
                refreshUpdaterUi()
            }
        }
    }

    override fun onDownloadStateChanged(snapshot: DownloadSnapshot) {
        if (isFinishing || isDestroyed) return
        refreshUpdaterUi()
        if (snapshot.state == DownloadState.COMPLETED && !ApkInstaller.canRequestPackageInstalls(this)) {
            Toast.makeText(this, R.string.updater_permission_needed, Toast.LENGTH_LONG).show()
        }
    }

    private fun refreshUpdaterUi() {
        val snap = ApkDownloadService.latestSnapshot
        val isDark = prefs.isDarkTheme
        val savedApk = UpdateManager.findSavedValidApk(this)

        when (snap.state) {
            DownloadState.DOWNLOADING -> {
                progressUpdaterDownload.visibility = View.VISIBLE
                progressUpdaterDownload.isIndeterminate = snap.totalBytes <= 0L
                progressUpdaterDownload.progress = snap.progressPercent
                val bytesInfo = if (snap.totalBytes > 0L) {
                    "${UpdateManager.formatBytes(snap.downloadedBytes)} / ${UpdateManager.formatBytes(snap.totalBytes)}"
                } else {
                    UpdateManager.formatBytes(snap.downloadedBytes)
                }
                tvUpdaterStatus.text = getString(
                    R.string.updater_status_downloading,
                    snap.versionName,
                    snap.progressPercent,
                    bytesInfo
                )
                btnDownloadUpdate.visibility = View.VISIBLE
                btnDownloadUpdate.setText(R.string.updater_btn_cancel_download)
                btnDownloadUpdate.setBackgroundResource(R.drawable.bg_button_danger_outline)
                btnDownloadUpdate.setTextColor(ContextCompat.getColor(this, R.color.danger_red))
                btnInstallSavedApk.visibility = View.GONE
            }
            DownloadState.COMPLETED -> {
                progressUpdaterDownload.visibility = View.GONE
                tvUpdaterStatus.text = getString(R.string.updater_status_completed, snap.versionName)
                btnDownloadUpdate.visibility = View.GONE
                showSavedApkButtonIfPresent(savedApk)
            }
            DownloadState.FAILED -> {
                progressUpdaterDownload.visibility = View.GONE
                tvUpdaterStatus.text = getString(R.string.updater_status_failed, snap.errorMessage)
                showDownloadButtonIfAvailable(isDark)
                showSavedApkButtonIfPresent(savedApk)
            }
            DownloadState.CANCELLED -> {
                progressUpdaterDownload.visibility = View.GONE
                tvUpdaterStatus.setText(R.string.updater_status_cancelled)
                showDownloadButtonIfAvailable(isDark)
                showSavedApkButtonIfPresent(savedApk)
            }
            DownloadState.IDLE -> {
                progressUpdaterDownload.visibility = View.GONE
                if (!isCheckingUpdate && availableRemoteUpdate == null && tvUpdaterStatus.text.isNullOrBlank()) {
                    tvUpdaterStatus.text = getString(
                        R.string.updater_status_idle,
                        UpdateManager.getCurrentVersionName(this),
                        UpdateManager.getCurrentVersionCode(this)
                    )
                }
                showDownloadButtonIfAvailable(isDark)
                showSavedApkButtonIfPresent(savedApk)
            }
        }
    }

    private fun showDownloadButtonIfAvailable(isDark: Boolean) {
        val remote = availableRemoteUpdate
        if (remote != null) {
            btnDownloadUpdate.visibility = View.VISIBLE
            btnDownloadUpdate.text = getString(R.string.updater_btn_download, remote.latestVersion)
            btnDownloadUpdate.setBackgroundResource(
                if (isDark) R.drawable.bg_button_outline_teal_dark else R.drawable.bg_button_outline_teal_light
            )
            btnDownloadUpdate.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
                )
            )
        } else {
            btnDownloadUpdate.visibility = View.GONE
        }
    }

    private fun showSavedApkButtonIfPresent(savedApk: java.io.File?) {
        if (savedApk != null) {
            btnInstallSavedApk.visibility = View.VISIBLE
            btnInstallSavedApk.text = getString(
                R.string.updater_btn_install_saved,
                savedApk.name.removeSuffix(".apk")
            )
        } else {
            btnInstallSavedApk.visibility = View.GONE
        }
    }

    private fun updateVersionLabel() {
        val verName = UpdateManager.getCurrentVersionName(this)
        val verCode = UpdateManager.getCurrentVersionCode(this)
        tvVersionInfo.text = "QuranMY v$verName (Build $verCode) • Fasa 6"
        tvUpdaterStatus.text = getString(R.string.updater_status_idle, verName, verCode)
    }

    private fun scheduleSearchRefresh() {
        pendingSearchRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { refreshFeedListData() }
        pendingSearchRunnable = r
        mainHandler.postDelayed(r, 220L)
    }

    private fun selectQari(qariId: String) {
        prefs.selectedQariId = qariId
        val qari = SurahCatalog.getQariById(qariId)
        Toast.makeText(this, "Qari dipilih: ${qari.displayName}", Toast.LENGTH_SHORT).show()
        refreshAudioHubUi()
    }

    private fun onOpenSurah(surah: SurahInfo, ayahNumber: Int) {
        onOpenReader(surah.number, ayahNumber, false)
    }

    private fun onOpenJuzuk(juzuk: JuzukInfo) {
        onOpenReader(juzuk.startSurah, juzuk.startAyah, false)
    }

    private fun onOpenReader(surahNumber: Int, targetAyah: Int, autoPlay: Boolean) {
        startActivity(ReaderActivity.createIntent(this, surahNumber, targetAyah, autoPlay))
    }

    private fun onPlaySurah(surah: SurahInfo) {
        onOpenReader(surah.number, 1, true)
    }

    private fun onTogglePinSurah(surah: SurahInfo) {
        val added = prefs.togglePinnedSurah(surah.number)
        val msgRes = if (added) R.string.msg_pinned_added else R.string.msg_pinned_removed
        Toast.makeText(this, getString(msgRes, "Surah ${surah.rumiName}"), Toast.LENGTH_SHORT).show()
        refreshFeedListData()
        refreshCollectionUi()
    }

    private fun onDeleteAyahBookmark(bm: AyahBookmark) {
        prefs.removeAyahBookmark(bm.surahNumber, bm.ayahNumber)
        Toast.makeText(
            this,
            getString(R.string.reader_bookmark_removed, bm.surahName, bm.ayahNumber),
            Toast.LENGTH_SHORT
        ).show()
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
        val isKids = prefs.isKidsMode
        val lastSurah = SurahCatalog.getSurahByNumber(prefs.getLastReadSurah())
        val lastAyah = prefs.getLastReadAyah()
        val totalRead = progressManager.getTotalReadAyahs(isKids)
        val completedSurahs = progressManager.getCompletedSurahCount(isKids)
        val pct = (totalRead * 100.0) / SurahCatalog.TOTAL_QURAN_AYAHS
        val streak = progressManager.getCurrentStreak(isKids)
        val todayCount = progressManager.getTodayReadCount(isKids)

        tvLastReadTitle.text = "Surah ${lastSurah.rumiName}, Ayat $lastAyah"
        progressOverall.progress = totalRead
        tvOverallProgress.text = String.format(
            Locale.US,
            "%d / 6,236 ayat • %.1f%% • %d/114 surah",
            totalRead,
            pct,
            completedSurahs
        )
        tvStreakLabel.text = if (streak > 0) {
            getString(R.string.streak_active_format, streak)
        } else {
            getString(R.string.streak_zero_label)
        }
        tvTodayRead.text = getString(R.string.today_read_format, todayCount)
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

        layoutBookmarkFilter.visibility = if (currentTab == FeedTab.BOOKMARK) View.VISIBLE else View.GONE
        layoutSearchScope.visibility = if (currentTab == FeedTab.SEARCH) View.VISIBLE else View.GONE

        val showSearch = currentTab == FeedTab.SEARCH || currentSection == BottomSection.SURAH
        layoutSearchBar.visibility = if (showSearch) View.VISIBLE else View.GONE

        refreshSubFilterPills()
        refreshFeedListData()
    }

    private fun refreshSubFilterPills() {
        val isDark = prefs.isDarkTheme
        val activeBg = if (isDark) R.drawable.bg_button_outline_teal_dark else R.drawable.bg_button_outline_teal_light
        val inactiveBg = if (isDark) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
        val activeColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
        )
        val inactiveColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_secondary else R.color.light_text_secondary
        )

        val isBmAyah = currentBookmarkFilter == BookmarkFilter.AYAH
        btnFilterBookmarkAyah.setBackgroundResource(if (isBmAyah) activeBg else inactiveBg)
        btnFilterBookmarkAyah.setTextColor(if (isBmAyah) activeColor else inactiveColor)
        btnFilterBookmarkSurah.setBackgroundResource(if (!isBmAyah) activeBg else inactiveBg)
        btnFilterBookmarkSurah.setTextColor(if (!isBmAyah) activeColor else inactiveColor)

        val isScopeAyah = currentSearchScope == SearchScope.AYAH
        btnScopeSearchAyah.setBackgroundResource(if (isScopeAyah) activeBg else inactiveBg)
        btnScopeSearchAyah.setTextColor(if (isScopeAyah) activeColor else inactiveColor)
        btnScopeSearchSurah.setBackgroundResource(if (!isScopeAyah) activeBg else inactiveBg)
        btnScopeSearchSurah.setTextColor(if (!isScopeAyah) activeColor else inactiveColor)

        if (currentTab == FeedTab.SEARCH && isScopeAyah) {
            etSearch.setHint(R.string.search_ayah_hint)
        } else {
            etSearch.setHint(R.string.search_hint)
        }
    }

    private fun refreshFeedListData() {
        val isDark = prefs.isDarkTheme
        val isKids = prefs.isKidsMode
        val pinned = prefs.getPinnedSurahs()
        val baseSurahs = SurahCatalog.getSurahsForMode(isKids)

        when (currentTab) {
            FeedTab.JUZUK -> {
                if (rvMainList.adapter !== juzukAdapter) {
                    rvMainList.adapter = juzukAdapter
                }
                juzukAdapter.submitData(SurahCatalog.juzuks, isDark)
                showListVisible()
            }
            FeedTab.BOOKMARK -> {
                if (currentBookmarkFilter == BookmarkFilter.AYAH) {
                    if (rvMainList.adapter !== ayahBookmarkAdapter) {
                        rvMainList.adapter = ayahBookmarkAdapter
                    }
                    val bookmarks = prefs.getAyahBookmarks()
                    ayahBookmarkAdapter.submitData(bookmarks, isDark)
                    if (bookmarks.isEmpty()) {
                        showEmpty(R.string.empty_ayah_bookmark_title, R.string.empty_ayah_bookmark_desc)
                    } else {
                        showListVisible()
                    }
                } else {
                    if (rvMainList.adapter !== surahAdapter) {
                        rvMainList.adapter = surahAdapter
                    }
                    val pinnedList = baseSurahs.filter { pinned.contains(it.number) }
                    surahAdapter.submitData(pinnedList, pinned, isDark, isKids) { num ->
                        progressManager.getSurahReadCount(isKids, num)
                    }
                    if (pinnedList.isEmpty()) {
                        showEmpty(R.string.empty_bookmark_title, R.string.empty_bookmark_desc)
                    } else {
                        showListVisible()
                    }
                }
            }
            FeedTab.SEARCH -> {
                if (currentSearchScope == SearchScope.AYAH) {
                    val querySnapshot = searchQuery
                    if (rvMainList.adapter !== ayahSearchAdapter) {
                        rvMainList.adapter = ayahSearchAdapter
                    }
                    if (querySnapshot.length < 2) {
                        ayahSearchAdapter.submitData(emptyList(), isDark)
                        showEmpty(R.string.search_prompt_title, R.string.search_prompt_desc)
                        return
                    }
                    searchExecutor.execute {
                        val results = QuranRepository.searchAyahs(this, querySnapshot, limit = 60)
                        runOnUiThread {
                            if (isFinishing || isDestroyed || searchQuery != querySnapshot || currentTab != FeedTab.SEARCH) {
                                return@runOnUiThread
                            }
                            ayahSearchAdapter.submitData(results, prefs.isDarkTheme)
                            if (results.isEmpty()) {
                                showEmpty(R.string.empty_search_title, R.string.empty_search_desc)
                            } else {
                                showListVisible()
                            }
                        }
                    }
                } else {
                    renderFilteredSurahList(baseSurahs, pinned, isDark, isKids)
                }
            }
            FeedTab.SURAH -> {
                renderFilteredSurahList(baseSurahs, pinned, isDark, isKids)
            }
        }
    }

    private fun renderFilteredSurahList(
        baseSurahs: List<SurahInfo>,
        pinned: Set<Int>,
        isDark: Boolean,
        isKids: Boolean
    ) {
        if (rvMainList.adapter !== surahAdapter) {
            rvMainList.adapter = surahAdapter
        }
        val useFilter = currentTab == FeedTab.SEARCH || currentSection == BottomSection.SURAH
        val filtered = if (!useFilter || searchQuery.isBlank()) {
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
        surahAdapter.submitData(filtered, pinned, isDark, isKids) { num ->
            progressManager.getSurahReadCount(isKids, num)
        }
        if (filtered.isEmpty()) {
            showEmpty(R.string.empty_search_title, R.string.empty_search_desc)
        } else {
            showListVisible()
        }
    }

    private fun showListVisible() {
        rvMainList.visibility = View.VISIBLE
        layoutEmptyState.visibility = View.GONE
    }

    private fun showEmpty(titleRes: Int, descRes: Int) {
        rvMainList.visibility = View.GONE
        layoutEmptyState.visibility = View.VISIBLE
        tvEmptyTitle.setText(titleRes)
        tvEmptyDesc.setText(descRes)
    }

    private fun refreshAudioHubUi() {
        val isDark = prefs.isDarkTheme
        val isKids = prefs.isKidsMode
        val activeBg = if (isDark) R.drawable.bg_button_outline_teal_dark else R.drawable.bg_button_outline_teal_light
        val inactiveBg = if (isDark) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
        val activeColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
        )
        val inactiveColor = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_secondary else R.color.light_text_secondary
        )

        val activeId = prefs.selectedQariId
        ivCheckAlafasy.visibility = if (activeId == "alafasy") View.VISIBLE else View.INVISIBLE
        ivCheckHusary.visibility = if (activeId == "husary") View.VISIBLE else View.INVISIBLE
        ivCheckAbdulBasit.visibility = if (activeId == "abdul_basit") View.VISIBLE else View.INVISIBLE

        val isSlow = prefs.audioSpeed < 0.9f
        btnHubSpeedSlow.setBackgroundResource(if (isSlow) activeBg else inactiveBg)
        btnHubSpeedSlow.setTextColor(if (isSlow) activeColor else inactiveColor)
        btnHubSpeedNormal.setBackgroundResource(if (!isSlow) activeBg else inactiveBg)
        btnHubSpeedNormal.setTextColor(if (!isSlow) activeColor else inactiveColor)

        val rep = prefs.audioRepeatMode
        btnHubRepeatOff.setBackgroundResource(if (rep == "off") activeBg else inactiveBg)
        btnHubRepeatOff.setTextColor(if (rep == "off") activeColor else inactiveColor)
        btnHubRepeat3x.setBackgroundResource(if (rep == "3x") activeBg else inactiveBg)
        btnHubRepeat3x.setTextColor(if (rep == "3x") activeColor else inactiveColor)
        btnHubRepeatInf.setBackgroundResource(if (rep == "inf") activeBg else inactiveBg)
        btnHubRepeatInf.setTextColor(if (rep == "inf") activeColor else inactiveColor)

        // Sorok storan & butang padam cache audio semasa Mod Kanak-Kanak supaya tidak terpadam
        tvAudioSectionStorage.visibility = if (isKids) View.GONE else View.VISIBLE
        cardAudioStorage.visibility = if (isKids) View.GONE else View.VISIBLE

        val (totalCount, totalBytes) = QuranAudioStore.getTotalStats(this)
        tvAudioStorageSummary.text = getString(
            R.string.audio_hub_storage_summary,
            totalCount,
            QuranAudioStore.formatBytes(totalBytes)
        )

        val breakdown = buildString {
            for ((idx, qari) in SurahCatalog.qariList.withIndex()) {
                val (c, b) = QuranAudioStore.getQariStats(this@MainActivity, qari.id)
                if (idx > 0) append("\n")
                append(qari.displayName)
                append(": ")
                append(getString(R.string.audio_hub_qari_stat, c, QuranAudioStore.formatBytes(b)))
            }
        }
        tvAudioStorageBreakdown.text = breakdown
        btnClearAllAudioCache.alpha = if (totalCount > 0) 1.0f else 0.45f
    }

    private fun refreshCollectionUi() {
        val isKids = prefs.isKidsMode
        val modeName = getString(if (isKids) R.string.mode_kids else R.string.mode_adult)
        val totalRead = progressManager.getTotalReadAyahs(isKids)
        val completedSurahs = progressManager.getCompletedSurahCount(isKids)
        val pct = (totalRead * 100.0) / SurahCatalog.TOTAL_QURAN_AYAHS
        val curStreak = progressManager.getCurrentStreak(isKids)
        val bestStreak = progressManager.getBestStreak(isKids)
        val todayCount = progressManager.getTodayReadCount(isKids)

        tvCollectionProfile.text = getString(R.string.collection_profile_format, modeName)
        tvCollectionPinnedStat.text = getString(
            R.string.collection_pinned_count,
            prefs.getPinnedSurahs().size,
            prefs.getAyahBookmarks().size
        )
        tvCollectionReadStat.text = getString(R.string.collection_read_count, totalRead, pct)
        tvCollectionSurahDoneStat.text = getString(R.string.collection_surah_done_count, completedSurahs)
        progressCollectionOverall.progress = totalRead
        tvCollectionStreakStat.text = getString(R.string.collection_streak_stat, curStreak, bestStreak)
        tvCollectionTodayStat.text = getString(R.string.collection_today_stat, todayCount)

        // Sorok butang Reset Kemajuan semasa Mod Kanak-Kanak supaya budak tidak terpadam bintang/streak
        btnResetProfileProgress.visibility = if (isKids) View.GONE else View.VISIBLE
    }

    private fun refreshSettingsUi() {
        val isKids = prefs.isKidsMode
        isUpdatingSwitches = true
        switchKidsMode.isChecked = isKids
        switchDarkTheme.isChecked = prefs.isDarkTheme
        switchShowRumi.isChecked = prefs.showRumi
        isUpdatingSwitches = false

        rowKidsPinManage.visibility = if (isKids) View.GONE else View.VISIBLE
        tvKidsPinStatus.setText(
            if (kidsPinSecurity.isPinEnabled()) R.string.kids_pin_status_pin else R.string.kids_pin_status_hold
        )

        // Sorok seksyen Peringatan, In-App Updater & teknikal semasa Mod Kanak-Kanak
        tvKidsSettingsLockedNote.visibility = if (isKids) View.VISIBLE else View.GONE
        tvSettingsSectionSystem.visibility = if (isKids) View.GONE else View.VISIBLE
        cardSettingsSystem.visibility = if (isKids) View.GONE else View.VISIBLE
        tvSettingsSectionAbout.visibility = if (isKids) View.GONE else View.VISIBLE
        cardSettingsAbout.visibility = if (isKids) View.GONE else View.VISIBLE

        updateFontSizeUi()
        refreshReminderUi()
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

        tvAppTitle.setTextColor(primaryText)
        tvAppSubtitle.setTextColor(secondaryText)
        ImageViewCompat.setImageTintList(btnHeaderSearch, ColorStateList.valueOf(secondaryText))
        ImageViewCompat.setImageTintList(btnHeaderBookmark, ColorStateList.valueOf(secondaryText))

        cardLastRead.setBackgroundResource(heroBgRes)
        tvLastReadLabel.setTextColor(secondaryText)
        tvLastReadTitle.setTextColor(primaryText)
        btnContinueReading.setBackgroundResource(btnOutlineRes)
        btnContinueReading.setTextColor(accentTeal)
        tvOverallProgress.setTextColor(secondaryText)
        tvTodayRead.setTextColor(accentTeal)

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
        listOf(
            cardQariAlafasy, cardQariHusary, cardQariAbdulBasit,
            cardAudioControls, cardAudioStorage
        ).forEach { it.setBackgroundResource(cardBgRes) }
        listOf(
            tvQariAlafasyName, tvQariHusaryName, tvQariAbdulBasitName,
            tvAudioSpeedLabel, tvAudioRepeatLabel, tvAudioStorageSummary
        ).forEach { it.setTextColor(primaryText) }
        listOf(
            tvQariAlafasyDesc, tvQariHusaryDesc, tvQariAbdulBasitDesc,
            tvAudioStorageBreakdown
        ).forEach { it.setTextColor(secondaryText) }
        listOf(tvAudioSectionControls, tvAudioSectionStorage).forEach { it.setTextColor(accentGold) }

        // Collection
        tvCollectionTitle.setTextColor(primaryText)
        cardCollectionSummary.setBackgroundResource(heroBgRes)
        tvCollectionProfile.setTextColor(accentTeal)
        tvCollectionPinnedStat.setTextColor(primaryText)
        tvCollectionReadStat.setTextColor(secondaryText)
        tvCollectionSurahDoneStat.setTextColor(secondaryText)
        tvCollectionTodayStat.setTextColor(secondaryText)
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
            tvSetKidsTitle, tvKidsPinTitle, tvSetThemeTitle, tvSetRumiTitle, tvSetFontLabel,
            tvArabicPreview, tvSetReminderTitle, tvSetUpdaterTitle
        ).forEach { it.setTextColor(primaryText) }
        listOf(
            tvSetKidsDesc, tvKidsPinStatus, tvSetThemeDesc, tvSetRumiDesc,
            tvSetReminderDesc, tvSetUpdaterDesc, tvDisclaimerBody
        ).forEach { it.setTextColor(secondaryText) }
        listOf(divSet1, divSet2, divSet3, divSet4).forEach { it.setBackgroundColor(strokeColor) }
        btnManageKidsPin.setBackgroundResource(pillRes)
        btnManageKidsPin.setTextColor(accentTeal)
        btnFontDecrease.setBackgroundResource(pillRes)
        btnFontDecrease.setTextColor(primaryText)
        btnFontIncrease.setBackgroundResource(pillRes)
        btnFontIncrease.setTextColor(primaryText)
        tvFontSizeValue.setTextColor(accentTeal)
        tvReminderTimeValue.setTextColor(accentTeal)
        btnReminderPickTime.setBackgroundResource(pillRes)
        btnReminderPickTime.setTextColor(primaryText)
        btnReminderTest.setBackgroundResource(btnOutlineRes)
        btnReminderTest.setTextColor(accentTeal)
        btnCheckUpdate.setBackgroundResource(btnOutlineRes)
        btnCheckUpdate.setTextColor(accentTeal)
        tvUpdaterStatus.setTextColor(accentTeal)
        tvUpdaterReleaseNotes.setBackgroundResource(inputRes)
        tvUpdaterReleaseNotes.setTextColor(secondaryText)
        btnInstallSavedApk.setBackgroundResource(pillRes)
        btnInstallSavedApk.setTextColor(accentGold)
        tvVersionInfo.setTextColor(accentTeal)
    }

    companion object {
        private const val REQ_POST_NOTIFICATIONS = 5101
    }
}

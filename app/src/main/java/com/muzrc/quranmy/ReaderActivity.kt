package com.muzrc.quranmy

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.data.QuranPrefs
import com.muzrc.quranmy.data.QuranRepository
import com.muzrc.quranmy.data.ReadingProgressManager
import com.muzrc.quranmy.data.SurahCatalog
import com.muzrc.quranmy.model.AyahItem
import com.muzrc.quranmy.ui.AyahAdapter
import com.muzrc.quranmy.util.QuranFontHelper
import java.util.concurrent.Executors

class ReaderActivity : AppCompatActivity() {

    private lateinit var prefs: QuranPrefs
    private lateinit var progressManager: ReadingProgressManager
    private lateinit var ayahAdapter: AyahAdapter
    private lateinit var layoutManager: LinearLayoutManager
    private val ioExecutor = Executors.newSingleThreadExecutor()

    private var currentSurahNumber: Int = 1
    private var pendingTargetAyah: Int = 1
    private var currentAyahList: List<AyahItem> = emptyList()

    // Views
    private lateinit var readerRoot: LinearLayout
    private lateinit var btnReaderBack: ImageView
    private lateinit var tvReaderSurahTitle: TextView
    private lateinit var tvReaderSurahSub: TextView
    private lateinit var btnToggleRumi: TextView
    private lateinit var btnReaderFontMinus: TextView
    private lateinit var btnReaderFontPlus: TextView
    private lateinit var tvReaderProgressText: TextView
    private lateinit var btnReaderProgressActions: TextView
    private lateinit var progressReaderSurah: ProgressBar
    private lateinit var dividerReaderTop: View
    private lateinit var layoutBismillah: LinearLayout
    private lateinit var tvBismillah: TextView
    private lateinit var tvRumiNotice: TextView
    private lateinit var rvAyahs: RecyclerView
    private lateinit var layoutReaderLoading: LinearLayout
    private lateinit var tvReaderLoading: TextView
    private lateinit var layoutReaderError: LinearLayout
    private lateinit var tvReaderErrorTitle: TextView
    private lateinit var tvReaderErrorDesc: TextView
    private lateinit var btnReaderRetry: TextView
    private lateinit var dividerReaderBottom: View
    private lateinit var readerBottomBar: LinearLayout
    private lateinit var btnPrevSurah: LinearLayout
    private lateinit var ivPrevSurah: ImageView
    private lateinit var tvPrevSurah: TextView
    private lateinit var tvReaderSourceBadge: TextView
    private lateinit var btnNextSurah: LinearLayout
    private lateinit var tvNextSurah: TextView
    private lateinit var ivNextSurah: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reader)

        prefs = QuranPrefs(this)
        progressManager = ReadingProgressManager(this)
        currentSurahNumber = intent.getIntExtra(EXTRA_SURAH_NUMBER, 1).coerceIn(1, 114)
        pendingTargetAyah = intent.getIntExtra(EXTRA_TARGET_AYAH, 1).coerceAtLeast(1)

        bindViews()
        setupEdgeToEdge()
        setupRecyclerView()
        setupListeners()
        applyThemeAndDisplay()
        loadCurrentSurah()
    }

    override fun onDestroy() {
        super.onDestroy()
        ioExecutor.shutdownNow()
    }

    private fun bindViews() {
        readerRoot = findViewById(R.id.readerRoot)
        btnReaderBack = findViewById(R.id.btnReaderBack)
        tvReaderSurahTitle = findViewById(R.id.tvReaderSurahTitle)
        tvReaderSurahSub = findViewById(R.id.tvReaderSurahSub)
        btnToggleRumi = findViewById(R.id.btnToggleRumi)
        btnReaderFontMinus = findViewById(R.id.btnReaderFontMinus)
        btnReaderFontPlus = findViewById(R.id.btnReaderFontPlus)
        tvReaderProgressText = findViewById(R.id.tvReaderProgressText)
        btnReaderProgressActions = findViewById(R.id.btnReaderProgressActions)
        progressReaderSurah = findViewById(R.id.progressReaderSurah)
        dividerReaderTop = findViewById(R.id.dividerReaderTop)
        layoutBismillah = findViewById(R.id.layoutBismillah)
        tvBismillah = findViewById(R.id.tvBismillah)
        tvRumiNotice = findViewById(R.id.tvRumiNotice)
        rvAyahs = findViewById(R.id.rvAyahs)
        layoutReaderLoading = findViewById(R.id.layoutReaderLoading)
        tvReaderLoading = findViewById(R.id.tvReaderLoading)
        layoutReaderError = findViewById(R.id.layoutReaderError)
        tvReaderErrorTitle = findViewById(R.id.tvReaderErrorTitle)
        tvReaderErrorDesc = findViewById(R.id.tvReaderErrorDesc)
        btnReaderRetry = findViewById(R.id.btnReaderRetry)
        dividerReaderBottom = findViewById(R.id.dividerReaderBottom)
        readerBottomBar = findViewById(R.id.readerBottomBar)
        btnPrevSurah = findViewById(R.id.btnPrevSurah)
        ivPrevSurah = findViewById(R.id.ivPrevSurah)
        tvPrevSurah = findViewById(R.id.tvPrevSurah)
        tvReaderSourceBadge = findViewById(R.id.tvReaderSourceBadge)
        btnNextSurah = findViewById(R.id.btnNextSurah)
        tvNextSurah = findViewById(R.id.tvNextSurah)
        ivNextSurah = findViewById(R.id.ivNextSurah)
    }

    private fun setupEdgeToEdge() {
        ViewCompat.setOnApplyWindowInsetsListener(readerRoot) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(sysBars.left, sysBars.top, sysBars.right, sysBars.bottom)
            insets
        }
    }

    private fun setupRecyclerView() {
        layoutManager = LinearLayoutManager(this)
        rvAyahs.layoutManager = layoutManager
        val arabicTf = QuranFontHelper.getArabicTypeface(this)
        tvBismillah.typeface = arabicTf

        ayahAdapter = AyahAdapter(
            arabicTypeface = arabicTf,
            onReadToggleClick = { ayah -> handleToggleAyahRead(ayah) },
            onBookmarkClick = { ayah -> handleBookmarkToggle(ayah) },
            onSetLastReadClick = { ayah -> handleSetLastReadWithAutoMark(ayah) },
            onCopyClick = { ayah -> handleCopyAyah(ayah) },
            onCardLongClick = { ayah -> handleSetLastReadWithAutoMark(ayah) }
        )
        rvAyahs.adapter = ayahAdapter
    }

    private fun setupListeners() {
        btnReaderBack.setOnClickListener { finish() }

        btnToggleRumi.setOnClickListener {
            prefs.showRumi = !prefs.showRumi
            refreshRumiToggleUi()
            refreshAdapterDisplay()
        }

        btnReaderFontMinus.setOnClickListener {
            prefs.arabicFontSizeSp = prefs.arabicFontSizeSp - 2
            refreshAdapterDisplay()
        }

        btnReaderFontPlus.setOnClickListener {
            prefs.arabicFontSizeSp = prefs.arabicFontSizeSp + 2
            refreshAdapterDisplay()
        }

        btnReaderProgressActions.setOnClickListener {
            showSurahProgressActionsDialog()
        }

        btnReaderRetry.setOnClickListener { loadCurrentSurah() }

        btnPrevSurah.setOnClickListener {
            if (currentSurahNumber > 1) {
                currentSurahNumber -= 1
                pendingTargetAyah = 1
                loadCurrentSurah()
            }
        }

        btnNextSurah.setOnClickListener {
            if (currentSurahNumber < 114) {
                currentSurahNumber += 1
                pendingTargetAyah = 1
                loadCurrentSurah()
            }
        }
    }

    private fun loadCurrentSurah() {
        val surahInfo = SurahCatalog.getSurahByNumber(currentSurahNumber)
        tvReaderSurahTitle.text = "${surahInfo.number} • ${surahInfo.rumiName} (${surahInfo.arabicName})"
        tvReaderSurahSub.text = "${surahInfo.malayMeaning} • ${surahInfo.ayahCount} Ayat • ${surahInfo.revelationType}"

        layoutBismillah.visibility = if (currentSurahNumber != 1 && currentSurahNumber != 9) {
            View.VISIBLE
        } else {
            View.GONE
        }

        btnPrevSurah.isEnabled = currentSurahNumber > 1
        btnPrevSurah.alpha = if (currentSurahNumber > 1) 1.0f else 0.4f
        btnNextSurah.isEnabled = currentSurahNumber < 114
        btnNextSurah.alpha = if (currentSurahNumber < 114) 1.0f else 0.4f

        prefs.setLastRead(currentSurahNumber, pendingTargetAyah.coerceAtMost(surahInfo.ayahCount))
        refreshSurahProgressBar()

        rvAyahs.visibility = View.GONE
        layoutReaderError.visibility = View.GONE
        layoutReaderLoading.visibility = View.VISIBLE

        val targetSurah = currentSurahNumber
        val targetAyah = pendingTargetAyah

        ioExecutor.execute {
            try {
                val result = QuranRepository.loadSurah(this, targetSurah)
                runOnUiThread {
                    if (isFinishing || isDestroyed || currentSurahNumber != targetSurah) return@runOnUiThread
                    currentAyahList = result.ayahs
                    layoutReaderLoading.visibility = View.GONE
                    layoutReaderError.visibility = View.GONE
                    rvAyahs.visibility = View.VISIBLE

                    tvReaderSourceBadge.setText(
                        if (result.source == QuranRepository.DataSource.OFFLINE_ASSET) {
                            R.string.reader_offline_badge
                        } else {
                            R.string.reader_cached_badge
                        }
                    )

                    ayahAdapter.submitData(
                        newItems = currentAyahList,
                        readAyahs = progressManager.getReadAyahs(prefs.isKidsMode, currentSurahNumber),
                        bookmarks = prefs.getBookmarkedAyahKeys(),
                        currentLastReadKey = "${prefs.getLastReadSurah()}:${prefs.getLastReadAyah()}",
                        darkTheme = prefs.isDarkTheme,
                        kidsMode = prefs.isKidsMode,
                        rumiVisible = prefs.showRumi,
                        fontSp = prefs.arabicFontSizeSp
                    )

                    val targetIdx = (targetAyah - 1).coerceIn(0, (currentAyahList.size - 1).coerceAtLeast(0))
                    rvAyahs.post {
                        layoutManager.scrollToPositionWithOffset(targetIdx, 0)
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (isFinishing || isDestroyed || currentSurahNumber != targetSurah) return@runOnUiThread
                    layoutReaderLoading.visibility = View.GONE
                    rvAyahs.visibility = View.GONE
                    layoutReaderError.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun handleToggleAyahRead(ayah: AyahItem) {
        val isKids = prefs.isKidsMode
        val wasCompleted = progressManager.isSurahCompleted(isKids, ayah.surahNumber)
        val nowRead = progressManager.toggleAyahRead(isKids, ayah.surahNumber, ayah.ayahNumber)

        if (nowRead) {
            prefs.setLastRead(ayah.surahNumber, ayah.ayahNumber)
        }

        val nowCompleted = progressManager.isSurahCompleted(isKids, ayah.surahNumber)
        val surahName = SurahCatalog.getSurahByNumber(ayah.surahNumber).rumiName

        val message = when {
            !wasCompleted && nowCompleted -> getString(R.string.msg_surah_completed, surahName)
            nowRead -> getString(R.string.msg_ayah_marked_read, ayah.ayahNumber)
            else -> getString(R.string.msg_ayah_unmarked_read, ayah.ayahNumber)
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

        refreshSurahProgressBar()
        refreshAdapterDisplay()
    }

    private fun handleSetLastReadWithAutoMark(ayah: AyahItem) {
        val isKids = prefs.isKidsMode
        val surahName = SurahCatalog.getSurahByNumber(ayah.surahNumber).rumiName
        prefs.setLastRead(ayah.surahNumber, ayah.ayahNumber)
        refreshAdapterDisplay()

        if (ayah.ayahNumber == 1) {
            if (!progressManager.isRangeFullyRead(isKids, ayah.surahNumber, 1)) {
                progressManager.markRangeAsRead(isKids, ayah.surahNumber, 1, 1)
                refreshSurahProgressBar()
                refreshAdapterDisplay()
            }
            Toast.makeText(
                this,
                getString(R.string.reader_last_read_saved, surahName, ayah.ayahNumber),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (progressManager.isRangeFullyRead(isKids, ayah.surahNumber, ayah.ayahNumber)) {
            Toast.makeText(
                this,
                getString(R.string.reader_last_read_saved, surahName, ayah.ayahNumber),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_automark_title)
            .setMessage(getString(R.string.dialog_automark_msg, surahName, ayah.ayahNumber))
            .setPositiveButton(getString(R.string.dialog_automark_yes, ayah.ayahNumber)) { _, _ ->
                val wasCompleted = progressManager.isSurahCompleted(isKids, ayah.surahNumber)
                val added = progressManager.markRangeAsRead(isKids, ayah.surahNumber, 1, ayah.ayahNumber)
                val nowCompleted = progressManager.isSurahCompleted(isKids, ayah.surahNumber)

                val msg = if (!wasCompleted && nowCompleted) {
                    getString(R.string.msg_surah_completed, surahName)
                } else {
                    getString(R.string.msg_range_marked, ayah.ayahNumber, added)
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                refreshSurahProgressBar()
                refreshAdapterDisplay()
            }
            .setNegativeButton(R.string.dialog_automark_no) { _, _ ->
                Toast.makeText(
                    this,
                    getString(R.string.reader_last_read_saved, surahName, ayah.ayahNumber),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .show()
    }

    private fun showSurahProgressActionsDialog() {
        val isKids = prefs.isKidsMode
        val surahInfo = SurahCatalog.getSurahByNumber(currentSurahNumber)
        val options = arrayOf(
            getString(R.string.dialog_surah_mark_all),
            getString(R.string.dialog_surah_reset)
        )
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_surah_progress_title, surahInfo.rumiName))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        progressManager.markEntireSurahRead(isKids, currentSurahNumber)
                        prefs.setLastRead(currentSurahNumber, surahInfo.ayahCount)
                        Toast.makeText(
                            this,
                            getString(R.string.msg_surah_completed, surahInfo.rumiName),
                            Toast.LENGTH_SHORT
                        ).show()
                        refreshSurahProgressBar()
                        refreshAdapterDisplay()
                    }
                    1 -> {
                        progressManager.resetSurahProgress(isKids, currentSurahNumber)
                        Toast.makeText(
                            this,
                            getString(R.string.msg_surah_reset_done, surahInfo.rumiName),
                            Toast.LENGTH_SHORT
                        ).show()
                        refreshSurahProgressBar()
                        refreshAdapterDisplay()
                    }
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun refreshSurahProgressBar() {
        val isKids = prefs.isKidsMode
        val surahInfo = SurahCatalog.getSurahByNumber(currentSurahNumber)
        val readCount = progressManager.getSurahReadCount(isKids, currentSurahNumber)
        val pct = progressManager.getSurahProgressPercent(isKids, currentSurahNumber)
        val isDone = readCount >= surahInfo.ayahCount && surahInfo.ayahCount > 0

        progressReaderSurah.progress = pct
        if (isDone) {
            tvReaderProgressText.text = getString(
                R.string.reader_surah_progress_done,
                readCount,
                surahInfo.ayahCount
            )
            tvReaderProgressText.setTextColor(ContextCompat.getColor(this, R.color.success_green))
        } else {
            tvReaderProgressText.text = getString(
                R.string.reader_surah_progress_format,
                readCount,
                surahInfo.ayahCount,
                pct
            )
            tvReaderProgressText.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (prefs.isDarkTheme) R.color.dark_text_secondary else R.color.light_text_secondary
                )
            )
        }
    }

    private fun handleBookmarkToggle(ayah: AyahItem) {
        val surahName = SurahCatalog.getSurahByNumber(ayah.surahNumber).rumiName
        val added = prefs.toggleAyahBookmark(
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber,
            surahName = surahName,
            snippet = ayah.malayTranslation
        )
        val msg = getString(
            if (added) R.string.reader_bookmark_added else R.string.reader_bookmark_removed,
            surahName,
            ayah.ayahNumber
        )
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        refreshAdapterDisplay()
    }

    private fun handleCopyAyah(ayah: AyahItem) {
        val surahName = SurahCatalog.getSurahByNumber(ayah.surahNumber).rumiName
        val textToCopy = buildString {
            append(ayah.arabicText)
            append("\n\n")
            if (prefs.showRumi && ayah.rumiText.isNotBlank()) {
                append(ayah.rumiText)
                append("\n\n")
            }
            append(ayah.malayTranslation)
            append("\n— Surah ")
            append(surahName)
            append(" (")
            append(ayah.surahNumber)
            append(":")
            append(ayah.ayahNumber)
            append(") • QuranMY")
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("QuranMY Ayah", textToCopy))
        Toast.makeText(
            this,
            getString(R.string.reader_copied, surahName, ayah.ayahNumber),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun refreshAdapterDisplay() {
        ayahAdapter.updateDisplaySettings(
            readAyahs = progressManager.getReadAyahs(prefs.isKidsMode, currentSurahNumber),
            bookmarks = prefs.getBookmarkedAyahKeys(),
            currentLastReadKey = "${prefs.getLastReadSurah()}:${prefs.getLastReadAyah()}",
            darkTheme = prefs.isDarkTheme,
            kidsMode = prefs.isKidsMode,
            rumiVisible = prefs.showRumi,
            fontSp = prefs.arabicFontSizeSp
        )
    }

    private fun refreshRumiToggleUi() {
        val isDark = prefs.isDarkTheme
        val isOn = prefs.showRumi
        val accentTeal = ContextCompat.getColor(
            this, if (isDark) R.color.dark_accent_teal else R.color.light_accent_teal
        )
        val secondaryText = ContextCompat.getColor(
            this, if (isDark) R.color.dark_text_secondary else R.color.light_text_secondary
        )

        btnToggleRumi.setText(if (isOn) R.string.reader_rumi_on else R.string.reader_rumi_off)
        btnToggleRumi.setTextColor(if (isOn) accentTeal else secondaryText)
        btnToggleRumi.setBackgroundResource(
            if (isOn) {
                if (isDark) R.drawable.bg_button_outline_teal_dark else R.drawable.bg_button_outline_teal_light
            } else {
                if (isDark) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
            }
        )
        tvRumiNotice.visibility = if (isOn) View.VISIBLE else View.GONE
    }

    @Suppress("DEPRECATION")
    private fun applyThemeAndDisplay() {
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

        val pillRes = if (isDark) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
        val heroRes = if (isDark) R.drawable.bg_hero_card_dark else R.drawable.bg_hero_card_light
        val btnOutlineRes = if (isDark) R.drawable.bg_button_outline_teal_dark else R.drawable.bg_button_outline_teal_light

        readerRoot.setBackgroundColor(bgColor)
        readerBottomBar.setBackgroundColor(navBgColor)
        dividerReaderTop.setBackgroundColor(strokeColor)
        dividerReaderBottom.setBackgroundColor(strokeColor)

        ImageViewCompat.setImageTintList(btnReaderBack, ColorStateList.valueOf(primaryText))
        tvReaderSurahTitle.setTextColor(primaryText)
        tvReaderSurahSub.setTextColor(secondaryText)

        btnReaderFontMinus.setBackgroundResource(pillRes)
        btnReaderFontMinus.setTextColor(primaryText)
        btnReaderFontPlus.setBackgroundResource(pillRes)
        btnReaderFontPlus.setTextColor(primaryText)

        btnReaderProgressActions.setBackgroundResource(pillRes)
        btnReaderProgressActions.setTextColor(accentTeal)

        layoutBismillah.setBackgroundResource(heroRes)
        tvBismillah.setTextColor(accentGold)

        tvRumiNotice.setBackgroundResource(pillRes)
        tvRumiNotice.setTextColor(secondaryText)

        tvReaderLoading.setTextColor(secondaryText)
        tvReaderErrorTitle.setTextColor(primaryText)
        tvReaderErrorDesc.setTextColor(secondaryText)
        btnReaderRetry.setBackgroundResource(btnOutlineRes)
        btnReaderRetry.setTextColor(accentTeal)

        btnPrevSurah.setBackgroundResource(pillRes)
        tvPrevSurah.setTextColor(primaryText)
        ImageViewCompat.setImageTintList(ivPrevSurah, ColorStateList.valueOf(primaryText))

        btnNextSurah.setBackgroundResource(pillRes)
        tvNextSurah.setTextColor(primaryText)
        ImageViewCompat.setImageTintList(ivNextSurah, ColorStateList.valueOf(primaryText))

        tvReaderSourceBadge.setTextColor(mutedText)

        refreshRumiToggleUi()
        refreshSurahProgressBar()
    }

    companion object {
        const val EXTRA_SURAH_NUMBER = "extra_surah_number"
        const val EXTRA_TARGET_AYAH = "extra_target_ayah"

        fun createIntent(context: Context, surahNumber: Int, targetAyah: Int = 1): Intent {
            return Intent(context, ReaderActivity::class.java).apply {
                putExtra(EXTRA_SURAH_NUMBER, surahNumber)
                putExtra(EXTRA_TARGET_AYAH, targetAyah)
            }
        }
    }
}

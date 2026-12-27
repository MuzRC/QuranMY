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
import com.muzrc.quranmy.audio.QuranAudioPlayer
import com.muzrc.quranmy.audio.QuranAudioStore
import com.muzrc.quranmy.data.QuranPrefs
import com.muzrc.quranmy.data.QuranRepository
import com.muzrc.quranmy.data.ReadingProgressManager
import com.muzrc.quranmy.data.SurahCatalog
import com.muzrc.quranmy.model.AyahItem
import com.muzrc.quranmy.ui.AyahAdapter
import com.muzrc.quranmy.util.QuranFontHelper
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ReaderActivity : AppCompatActivity(), QuranAudioPlayer.Listener {

    private lateinit var prefs: QuranPrefs
    private lateinit var progressManager: ReadingProgressManager
    private lateinit var audioPlayer: QuranAudioPlayer
    private lateinit var ayahAdapter: AyahAdapter
    private lateinit var layoutManager: LinearLayoutManager

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val audioDownloadExecutor = Executors.newSingleThreadExecutor()

    private var currentSurahNumber: Int = 1
    private var pendingTargetAyah: Int = 1
    private var pendingAutoPlay: Boolean = false
    private var currentAyahList: List<AyahItem> = emptyList()

    private var downloadedAyahs: MutableSet<Int> = HashSet()
    private val downloadingAyahs: MutableSet<Int> = Collections.synchronizedSet(HashSet())
    private val isBatchDownloading = AtomicBoolean(false)
    private val cancelBatchDownload = AtomicBoolean(false)
    private var lastAutoScrolledAyah: Int = 0

    // Views
    private lateinit var readerRoot: LinearLayout
    private lateinit var btnReaderBack: ImageView
    private lateinit var tvReaderSurahTitle: TextView
    private lateinit var tvReaderSurahSub: TextView
    private lateinit var btnToggleRumi: TextView
    private lateinit var btnReaderFontMinus: TextView
    private lateinit var btnReaderFontPlus: TextView
    private lateinit var tvReaderProgressText: TextView
    private lateinit var btnReaderAudioMenu: TextView
    private lateinit var btnReaderProgressActions: TextView
    private lateinit var progressReaderSurah: ProgressBar
    private lateinit var layoutSurahDownloadBanner: LinearLayout
    private lateinit var tvSurahDownloadStatus: TextView
    private lateinit var btnCancelSurahDownload: TextView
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

    // Mini Audio Player Bar (Fasa 4)
    private lateinit var layoutAudioPlayerBar: LinearLayout
    private lateinit var tvAudioPlayerStatus: TextView
    private lateinit var tvAudioRepeatBadge: TextView
    private lateinit var btnAudioPrev: ImageView
    private lateinit var btnAudioPlayPause: ImageView
    private lateinit var btnAudioNext: ImageView
    private lateinit var btnAudioStop: ImageView
    private lateinit var btnAudioRepeat: TextView
    private lateinit var btnAudioSpeed: TextView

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
        audioPlayer = QuranAudioPlayer(this, this)
        audioPlayer.configureDefaults(
            qari = SurahCatalog.getQariById(prefs.selectedQariId),
            repeat = QuranAudioPlayer.RepeatMode.fromPref(prefs.audioRepeatMode),
            speed = prefs.audioSpeed
        )

        currentSurahNumber = intent.getIntExtra(EXTRA_SURAH_NUMBER, 1).coerceIn(1, 114)
        pendingTargetAyah = intent.getIntExtra(EXTRA_TARGET_AYAH, 1).coerceAtLeast(1)
        pendingAutoPlay = intent.getBooleanExtra(EXTRA_AUTO_PLAY, false)

        bindViews()
        setupEdgeToEdge()
        setupRecyclerView()
        setupListeners()
        applyThemeAndDisplay()
        loadCurrentSurah()
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelBatchDownload.set(true)
        audioPlayer.release()
        ioExecutor.shutdownNow()
        audioDownloadExecutor.shutdownNow()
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
        btnReaderAudioMenu = findViewById(R.id.btnReaderAudioMenu)
        btnReaderProgressActions = findViewById(R.id.btnReaderProgressActions)
        progressReaderSurah = findViewById(R.id.progressReaderSurah)
        layoutSurahDownloadBanner = findViewById(R.id.layoutSurahDownloadBanner)
        tvSurahDownloadStatus = findViewById(R.id.tvSurahDownloadStatus)
        btnCancelSurahDownload = findViewById(R.id.btnCancelSurahDownload)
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

        layoutAudioPlayerBar = findViewById(R.id.layoutAudioPlayerBar)
        tvAudioPlayerStatus = findViewById(R.id.tvAudioPlayerStatus)
        tvAudioRepeatBadge = findViewById(R.id.tvAudioRepeatBadge)
        btnAudioPrev = findViewById(R.id.btnAudioPrev)
        btnAudioPlayPause = findViewById(R.id.btnAudioPlayPause)
        btnAudioNext = findViewById(R.id.btnAudioNext)
        btnAudioStop = findViewById(R.id.btnAudioStop)
        btnAudioRepeat = findViewById(R.id.btnAudioRepeat)
        btnAudioSpeed = findViewById(R.id.btnAudioSpeed)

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
            onPlayClick = { ayah -> handleAyahPlayClick(ayah) },
            onDownloadClick = { ayah -> handleAyahDownloadClick(ayah) },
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

        btnReaderAudioMenu.setOnClickListener {
            showSurahAudioMenuDialog()
        }

        btnReaderProgressActions.setOnClickListener {
            showSurahProgressActionsDialog()
        }

        btnCancelSurahDownload.setOnClickListener {
            cancelBatchDownload.set(true)
            Toast.makeText(this, R.string.audio_surah_dl_cancelled, Toast.LENGTH_SHORT).show()
        }

        btnReaderRetry.setOnClickListener { loadCurrentSurah() }

        // Kawalan Mini Pemain Audio
        btnAudioPrev.setOnClickListener { audioPlayer.playPrevAyah() }
        btnAudioNext.setOnClickListener { audioPlayer.playNextAyah() }
        btnAudioStop.setOnClickListener { audioPlayer.stop() }
        btnAudioPlayPause.setOnClickListener {
            val snap = audioPlayer.getCurrentSnapshot()
            val qari = SurahCatalog.getQariById(prefs.selectedQariId)
            val targetAyah = if (snap.ayahNumber > 0) snap.ayahNumber else 1
            audioPlayer.togglePlayPause(currentSurahNumber, targetAyah, qari)
        }

        btnAudioRepeat.setOnClickListener {
            val nextMode = audioPlayer.getCurrentSnapshot().repeatMode.next()
            prefs.audioRepeatMode = nextMode.prefValue
            audioPlayer.setRepeatMode(nextMode)
        }

        btnAudioSpeed.setOnClickListener {
            val current = audioPlayer.getCurrentSnapshot().speed
            val nextSpeed = if (current < 0.9f) 1.0f else 0.75f
            prefs.audioSpeed = nextSpeed
            audioPlayer.setPlaybackSpeed(nextSpeed)
        }

        btnPrevSurah.setOnClickListener {
            if (currentSurahNumber > 1) {
                audioPlayer.stop()
                cancelBatchDownload.set(true)
                currentSurahNumber -= 1
                pendingTargetAyah = 1
                pendingAutoPlay = false
                loadCurrentSurah()
            }
        }

        btnNextSurah.setOnClickListener {
            if (currentSurahNumber < 114) {
                audioPlayer.stop()
                cancelBatchDownload.set(true)
                currentSurahNumber += 1
                pendingTargetAyah = 1
                pendingAutoPlay = false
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
        refreshDownloadedAyahSet()
        refreshSurahProgressBar()

        rvAyahs.visibility = View.GONE
        layoutReaderError.visibility = View.GONE
        layoutReaderLoading.visibility = View.VISIBLE

        val targetSurah = currentSurahNumber
        val targetAyah = pendingTargetAyah
        val shouldAutoPlay = pendingAutoPlay
        pendingAutoPlay = false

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

                    val snap = audioPlayer.getCurrentSnapshot()
                    ayahAdapter.submitData(
                        newItems = currentAyahList,
                        readAyahs = progressManager.getReadAyahs(prefs.isKidsMode, currentSurahNumber),
                        downloadedAyahs = downloadedAyahs.toSet(),
                        downloadingAyahs = synchronized(downloadingAyahs) { downloadingAyahs.toSet() },
                        bookmarks = prefs.getBookmarkedAyahKeys(),
                        currentLastReadKey = "${prefs.getLastReadSurah()}:${prefs.getLastReadAyah()}",
                        activePlayingAyah = if (snap.surahNumber == currentSurahNumber) snap.ayahNumber else 0,
                        activeIsPlaying = snap.state == QuranAudioPlayer.PlayState.PLAYING ||
                            snap.state == QuranAudioPlayer.PlayState.LOADING,
                        darkTheme = prefs.isDarkTheme,
                        kidsMode = prefs.isKidsMode,
                        rumiVisible = prefs.showRumi,
                        fontSp = prefs.arabicFontSizeSp
                    )

                    val targetIdx = (targetAyah - 1).coerceIn(0, (currentAyahList.size - 1).coerceAtLeast(0))
                    rvAyahs.post {
                        layoutManager.scrollToPositionWithOffset(targetIdx, 0)
                        if (shouldAutoPlay && currentAyahList.isNotEmpty()) {
                            val qari = SurahCatalog.getQariById(prefs.selectedQariId)
                            audioPlayer.playAyah(currentSurahNumber, targetAyah, qari)
                        }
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

    // --- Logik Audio & Muat Turun Luar Talian Ikut Ayat (Fasa 4) ---

    private fun refreshDownloadedAyahSet() {
        downloadedAyahs = QuranAudioStore
            .getDownloadedAyahsForSurah(this, prefs.selectedQariId, currentSurahNumber)
            .toMutableSet()
    }

    private fun handleAyahPlayClick(ayah: AyahItem) {
        val qari = SurahCatalog.getQariById(prefs.selectedQariId)
        audioPlayer.togglePlayPause(ayah.surahNumber, ayah.ayahNumber, qari)
    }

    private fun handleAyahDownloadClick(ayah: AyahItem) {
        val qari = SurahCatalog.getQariById(prefs.selectedQariId)
        if (QuranAudioStore.isAyahDownloaded(this, qari.id, ayah.surahNumber, ayah.ayahNumber)) {
            if (prefs.isKidsMode) {
                Toast.makeText(this, getString(R.string.audio_dl_ayah_done, ayah.ayahNumber), Toast.LENGTH_SHORT).show()
                return
            }
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.audio_dl_ayah_delete_title, ayah.ayahNumber))
                .setMessage(getString(R.string.audio_dl_ayah_delete_msg, ayah.ayahNumber, qari.displayName))
                .setPositiveButton(R.string.audio_dl_ayah_delete_yes) { _, _ ->
                    QuranAudioStore.deleteAyah(this, qari.id, ayah.surahNumber, ayah.ayahNumber)
                    downloadedAyahs.remove(ayah.ayahNumber)
                    Toast.makeText(
                        this,
                        getString(R.string.audio_dl_ayah_deleted, ayah.ayahNumber),
                        Toast.LENGTH_SHORT
                    ).show()
                    refreshAdapterDisplay()
                }
                .setNegativeButton(R.string.dialog_cancel, null)
                .show()
            return
        }

        if (downloadingAyahs.contains(ayah.ayahNumber)) return
        downloadingAyahs.add(ayah.ayahNumber)
        refreshAdapterDisplay()
        Toast.makeText(
            this,
            getString(R.string.audio_dl_ayah_start, ayah.ayahNumber, qari.displayName),
            Toast.LENGTH_SHORT
        ).show()

        val surahNum = ayah.surahNumber
        val ayahNum = ayah.ayahNumber
        audioDownloadExecutor.execute {
            try {
                QuranAudioStore.downloadAyah(this, qari, surahNum, ayahNum)
                runOnUiThread {
                    downloadingAyahs.remove(ayahNum)
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (currentSurahNumber == surahNum && prefs.selectedQariId == qari.id) {
                        downloadedAyahs.add(ayahNum)
                        refreshAdapterDisplay()
                    }
                    Toast.makeText(
                        this,
                        getString(R.string.audio_dl_ayah_done, ayahNum),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (_: Exception) {
                runOnUiThread {
                    downloadingAyahs.remove(ayahNum)
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    refreshAdapterDisplay()
                    Toast.makeText(
                        this,
                        getString(R.string.audio_dl_ayah_fail, ayahNum),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun showSurahAudioMenuDialog() {
        val surahInfo = SurahCatalog.getSurahByNumber(currentSurahNumber)
        val qari = SurahCatalog.getQariById(prefs.selectedQariId)
        refreshDownloadedAyahSet()
        val savedCount = downloadedAyahs.size

        val items = mutableListOf<String>()
        items.add(getString(R.string.audio_surah_menu_play))
        if (isBatchDownloading.get()) {
            items.add(getString(R.string.audio_surah_menu_cancel_dl))
        } else {
            items.add(getString(R.string.audio_surah_menu_download, savedCount, surahInfo.ayahCount))
        }
        if (!prefs.isKidsMode) {
            items.add(getString(R.string.audio_surah_menu_change_qari, qari.displayName))
            if (savedCount > 0) {
                items.add(getString(R.string.audio_surah_menu_delete))
            }
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.audio_surah_menu_title, surahInfo.rumiName, qari.displayName))
            .setItems(items.toTypedArray()) { _, which ->
                when (which) {
                    0 -> audioPlayer.playAyah(currentSurahNumber, 1, qari)
                    1 -> {
                        if (isBatchDownloading.get()) {
                            cancelBatchDownload.set(true)
                        } else {
                            startBatchDownloadSurah(surahInfo.number, surahInfo.ayahCount, surahInfo.rumiName)
                        }
                    }
                    2 -> showChangeQariDialog()
                    3 -> {
                        QuranAudioStore.deleteSurahAudio(this, qari.id, currentSurahNumber)
                        downloadedAyahs.clear()
                        refreshAdapterDisplay()
                        Toast.makeText(
                            this,
                            getString(R.string.audio_surah_deleted, surahInfo.rumiName),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showChangeQariDialog() {
        val qariList = SurahCatalog.qariList
        val names = qariList.map { it.displayName }.toTypedArray()
        val currentIdx = qariList.indexOfFirst { it.id == prefs.selectedQariId }.coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_choose_qari_title)
            .setSingleChoiceItems(names, currentIdx) { dialog, which ->
                val chosen = qariList[which]
                prefs.selectedQariId = chosen.id
                audioPlayer.stop()
                refreshDownloadedAyahSet()
                refreshAdapterDisplay()
                Toast.makeText(this, "Qari dipilih: ${chosen.displayName}", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun startBatchDownloadSurah(surahNumber: Int, totalAyahs: Int, surahName: String) {
        if (!isBatchDownloading.compareAndSet(false, true)) return
        cancelBatchDownload.set(false)
        val qari = SurahCatalog.getQariById(prefs.selectedQariId)

        layoutSurahDownloadBanner.visibility = View.VISIBLE
        tvSurahDownloadStatus.text = getString(R.string.audio_surah_dl_progress, downloadedAyahs.size, totalAyahs)

        audioDownloadExecutor.execute {
            var completedCount = 0
            try {
                for (a in 1..totalAyahs) {
                    if (cancelBatchDownload.get() || isFinishing || isDestroyed) break
                    if (QuranAudioStore.isAyahDownloaded(this, qari.id, surahNumber, a)) {
                        completedCount += 1
                        continue
                    }
                    downloadingAyahs.add(a)
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed && currentSurahNumber == surahNumber) {
                            tvSurahDownloadStatus.text = getString(R.string.audio_surah_dl_progress, completedCount, totalAyahs)
                            refreshAdapterDisplay()
                        }
                    }
                    try {
                        QuranAudioStore.downloadAyah(this, qari, surahNumber, a)
                        completedCount += 1
                        runOnUiThread {
                            downloadingAyahs.remove(a)
                            if (!isFinishing && !isDestroyed && currentSurahNumber == surahNumber) {
                                downloadedAyahs.add(a)
                                tvSurahDownloadStatus.text = getString(R.string.audio_surah_dl_progress, completedCount, totalAyahs)
                                refreshAdapterDisplay()
                            }
                        }
                    } catch (_: Exception) {
                        downloadingAyahs.remove(a)
                    }
                }
            } finally {
                isBatchDownloading.set(false)
                val wasCancelled = cancelBatchDownload.get()
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    layoutSurahDownloadBanner.visibility = View.GONE
                    refreshDownloadedAyahSet()
                    refreshAdapterDisplay()
                    if (!wasCancelled) {
                        Toast.makeText(
                            this,
                            getString(R.string.audio_surah_dl_done, completedCount, totalAyahs, surahName),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    override fun onAudioStateChanged(snapshot: QuranAudioPlayer.Snapshot) {
        if (isFinishing || isDestroyed) return

        val showBar = snapshot.state != QuranAudioPlayer.PlayState.IDLE &&
            snapshot.state != QuranAudioPlayer.PlayState.ERROR &&
            snapshot.ayahNumber > 0

        layoutAudioPlayerBar.visibility = if (showBar) View.VISIBLE else View.GONE

        if (showBar) {
            val sourceTag = getString(
                if (snapshot.isOfflineSource) R.string.audio_source_offline else R.string.audio_source_online
            )
            tvAudioPlayerStatus.text = when (snapshot.state) {
                QuranAudioPlayer.PlayState.LOADING ->
                    getString(R.string.audio_status_loading, snapshot.ayahNumber, snapshot.qariName)
                QuranAudioPlayer.PlayState.PAUSED ->
                    getString(R.string.audio_status_paused, snapshot.ayahNumber, snapshot.qariName)
                else ->
                    getString(R.string.audio_status_playing, snapshot.ayahNumber, snapshot.qariName, sourceTag)
            }

            btnAudioPlayPause.setImageResource(
                if (snapshot.state == QuranAudioPlayer.PlayState.PLAYING ||
                    snapshot.state == QuranAudioPlayer.PlayState.LOADING
                ) {
                    R.drawable.ic_pause_circle
                } else {
                    R.drawable.ic_play_circle
                }
            )

            if (snapshot.repeatMode == QuranAudioPlayer.RepeatMode.THREE_TIMES) {
                tvAudioRepeatBadge.visibility = View.VISIBLE
                tvAudioRepeatBadge.text = getString(R.string.audio_repeat_counter, snapshot.currentRepeatIteration)
            } else {
                tvAudioRepeatBadge.visibility = View.GONE
            }

            btnAudioRepeat.setText(
                when (snapshot.repeatMode) {
                    QuranAudioPlayer.RepeatMode.OFF -> R.string.audio_repeat_1x
                    QuranAudioPlayer.RepeatMode.THREE_TIMES -> R.string.audio_repeat_3x
                    QuranAudioPlayer.RepeatMode.INFINITE -> R.string.audio_repeat_inf
                }
            )

            btnAudioSpeed.setText(
                if (snapshot.speed < 0.9f) R.string.audio_speed_slow else R.string.audio_speed_normal
            )

            // Auto-tatal lembut ke ayat yang sedang dimainkan
            if (
                snapshot.surahNumber == currentSurahNumber &&
                snapshot.ayahNumber != lastAutoScrolledAyah &&
                snapshot.ayahNumber in 1..currentAyahList.size
            ) {
                lastAutoScrolledAyah = snapshot.ayahNumber
                rvAyahs.smoothScrollToPosition(snapshot.ayahNumber - 1)
            }
        } else {
            lastAutoScrolledAyah = 0
        }

        refreshAdapterDisplay()
    }

    override fun onAudioError(surahNumber: Int, ayahNumber: Int) {
        if (isFinishing || isDestroyed) return
        Toast.makeText(
            this,
            getString(R.string.audio_play_error, ayahNumber),
            Toast.LENGTH_LONG
        ).show()
    }

    // --- Kemajuan Ayat & Penanda ---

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
        val snap = audioPlayer.getCurrentSnapshot()
        val activeAyah = if (
            snap.surahNumber == currentSurahNumber &&
            snap.state != QuranAudioPlayer.PlayState.IDLE &&
            snap.state != QuranAudioPlayer.PlayState.ERROR
        ) {
            snap.ayahNumber
        } else {
            0
        }
        val activePlaying = snap.state == QuranAudioPlayer.PlayState.PLAYING ||
            snap.state == QuranAudioPlayer.PlayState.LOADING

        ayahAdapter.updateDisplaySettings(
            readAyahs = progressManager.getReadAyahs(prefs.isKidsMode, currentSurahNumber),
            downloadedAyahs = downloadedAyahs.toSet(),
            downloadingAyahs = synchronized(downloadingAyahs) { downloadingAyahs.toSet() },
            bookmarks = prefs.getBookmarkedAyahKeys(),
            currentLastReadKey = "${prefs.getLastReadSurah()}:${prefs.getLastReadAyah()}",
            activePlayingAyah = activeAyah,
            activeIsPlaying = activePlaying,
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
        val surfaceColor = ContextCompat.getColor(this, if (isDark) R.color.dark_surface else R.color.light_surface)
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
        layoutAudioPlayerBar.setBackgroundColor(surfaceColor)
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

        btnReaderAudioMenu.setBackgroundResource(btnOutlineRes)
        btnReaderAudioMenu.setTextColor(accentTeal)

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

        // Mini Audio Player Bar colors
        tvAudioPlayerStatus.setTextColor(accentTeal)
        tvAudioRepeatBadge.setTextColor(accentGold)
        ImageViewCompat.setImageTintList(btnAudioPrev, ColorStateList.valueOf(primaryText))
        ImageViewCompat.setImageTintList(btnAudioPlayPause, ColorStateList.valueOf(accentTeal))
        ImageViewCompat.setImageTintList(btnAudioNext, ColorStateList.valueOf(primaryText))
        ImageViewCompat.setImageTintList(btnAudioStop, ColorStateList.valueOf(mutedText))
        btnAudioRepeat.setBackgroundResource(pillRes)
        btnAudioRepeat.setTextColor(primaryText)
        btnAudioSpeed.setBackgroundResource(pillRes)
        btnAudioSpeed.setTextColor(primaryText)

        btnPrevSurah.setBackgroundResource(pillRes)
        tvPrevSurah.setTextColor(primaryText)
        ImageViewCompat.setImageTintList(ivPrevSurah, ColorStateList.valueOf(primaryText))

        btnNextSurah.setBackgroundResource(pillRes)
        tvNextSurah.setTextColor(primaryText)
        ImageViewCompat.setImageTintList(ivNextSurah, ColorStateList.valueOf(primaryText))

        tvReaderSourceBadge.setTextColor(mutedText)

        btnReaderProgressActions.visibility = if (prefs.isKidsMode) View.GONE else View.VISIBLE

        refreshRumiToggleUi()
        refreshSurahProgressBar()
    }

    companion object {
        const val EXTRA_SURAH_NUMBER = "extra_surah_number"
        const val EXTRA_TARGET_AYAH = "extra_target_ayah"
        const val EXTRA_AUTO_PLAY = "extra_auto_play"

        fun createIntent(
            context: Context,
            surahNumber: Int,
            targetAyah: Int = 1,
            autoPlay: Boolean = false
        ): Intent {
            return Intent(context, ReaderActivity::class.java).apply {
                putExtra(EXTRA_SURAH_NUMBER, surahNumber)
                putExtra(EXTRA_TARGET_AYAH, targetAyah)
                putExtra(EXTRA_AUTO_PLAY, autoPlay)
            }
        }
    }
}

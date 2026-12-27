package com.muzrc.quranmy.ui

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.R
import com.muzrc.quranmy.model.AyahItem

class AyahAdapter(
    private val arabicTypeface: Typeface,
    private val onPlayClick: (AyahItem) -> Unit,
    private val onDownloadClick: (AyahItem) -> Unit,
    private val onReadToggleClick: (AyahItem) -> Unit,
    private val onBookmarkClick: (AyahItem) -> Unit,
    private val onSetLastReadClick: (AyahItem) -> Unit,
    private val onCopyClick: (AyahItem) -> Unit,
    private val onCardLongClick: (AyahItem) -> Unit
) : RecyclerView.Adapter<AyahAdapter.AyahViewHolder>() {

    private var items: List<AyahItem> = emptyList()
    private var readAyahNumbers: Set<Int> = emptySet()
    private var downloadedAyahNumbers: Set<Int> = emptySet()
    private var downloadingAyahNumbers: Set<Int> = emptySet()
    private var bookmarkedKeys: Set<String> = emptySet()
    private var lastReadKey: String = ""
    private var playingAyahNumber: Int = 0
    private var isPlayingOrLoading: Boolean = false
    private var isDarkTheme: Boolean = true
    private var isKidsMode: Boolean = false
    private var showRumi: Boolean = false
    private var arabicFontSp: Int = 26

    fun submitData(
        newItems: List<AyahItem>,
        readAyahs: Set<Int>,
        downloadedAyahs: Set<Int>,
        downloadingAyahs: Set<Int>,
        bookmarks: Set<String>,
        currentLastReadKey: String,
        activePlayingAyah: Int,
        activeIsPlaying: Boolean,
        darkTheme: Boolean,
        kidsMode: Boolean,
        rumiVisible: Boolean,
        fontSp: Int
    ) {
        items = newItems
        readAyahNumbers = readAyahs
        downloadedAyahNumbers = downloadedAyahs
        downloadingAyahNumbers = downloadingAyahs
        bookmarkedKeys = bookmarks
        lastReadKey = currentLastReadKey
        playingAyahNumber = activePlayingAyah
        isPlayingOrLoading = activeIsPlaying
        isDarkTheme = darkTheme
        isKidsMode = kidsMode
        showRumi = rumiVisible
        arabicFontSp = fontSp
        notifyDataSetChanged()
    }

    fun updateDisplaySettings(
        readAyahs: Set<Int>,
        downloadedAyahs: Set<Int>,
        downloadingAyahs: Set<Int>,
        bookmarks: Set<String>,
        currentLastReadKey: String,
        activePlayingAyah: Int,
        activeIsPlaying: Boolean,
        darkTheme: Boolean,
        kidsMode: Boolean,
        rumiVisible: Boolean,
        fontSp: Int
    ) {
        readAyahNumbers = readAyahs
        downloadedAyahNumbers = downloadedAyahs
        downloadingAyahNumbers = downloadingAyahs
        bookmarkedKeys = bookmarks
        lastReadKey = currentLastReadKey
        playingAyahNumber = activePlayingAyah
        isPlayingOrLoading = activeIsPlaying
        isDarkTheme = darkTheme
        isKidsMode = kidsMode
        showRumi = rumiVisible
        arabicFontSp = fontSp
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AyahViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ayah_card, parent, false)
        return AyahViewHolder(view)
    }

    override fun onBindViewHolder(holder: AyahViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class AyahViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardRoot: View = itemView.findViewById(R.id.cardAyahRoot)
        private val tvBadge: TextView = itemView.findViewById(R.id.tvAyahBadge)
        private val tvJuzuk: TextView = itemView.findViewById(R.id.tvAyahJuzuk)
        private val tvReadTag: TextView = itemView.findViewById(R.id.tvAyahReadTag)
        private val btnPlay: ImageView = itemView.findViewById(R.id.btnAyahPlay)
        private val btnDownload: ImageView = itemView.findViewById(R.id.btnAyahDownload)
        private val btnReadCheck: ImageView = itemView.findViewById(R.id.btnAyahReadCheck)
        private val btnLastRead: ImageView = itemView.findViewById(R.id.btnAyahLastRead)
        private val btnBookmark: ImageView = itemView.findViewById(R.id.btnAyahBookmark)
        private val btnCopy: ImageView = itemView.findViewById(R.id.btnAyahCopy)
        private val tvArabic: TextView = itemView.findViewById(R.id.tvAyahArabic)
        private val tvRumi: TextView = itemView.findViewById(R.id.tvAyahRumi)
        private val tvTranslation: TextView = itemView.findViewById(R.id.tvAyahTranslation)

        fun bind(ayah: AyahItem) {
            val ctx = itemView.context
            val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
            val isRead = readAyahNumbers.contains(ayah.ayahNumber)
            val isDownloaded = downloadedAyahNumbers.contains(ayah.ayahNumber)
            val isDownloading = downloadingAyahNumbers.contains(ayah.ayahNumber)
            val isBookmarked = bookmarkedKeys.contains(key)
            val isLastRead = key == lastReadKey
            val isThisAyahFocused = playingAyahNumber == ayah.ayahNumber
            val isThisAyahPlaying = isThisAyahFocused && isPlayingOrLoading

            cardRoot.setBackgroundResource(
                when {
                    isThisAyahFocused && isDarkTheme -> R.drawable.bg_card_playing_dark
                    isThisAyahFocused && !isDarkTheme -> R.drawable.bg_card_playing_light
                    isRead && isDarkTheme -> R.drawable.bg_card_read_dark
                    isRead && !isDarkTheme -> R.drawable.bg_card_read_light
                    isDarkTheme -> R.drawable.bg_card_dark
                    else -> R.drawable.bg_card_light
                }
            )
            tvBadge.setBackgroundResource(
                if (isDarkTheme) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
            )

            val primaryColor = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_primary else R.color.light_text_primary
            )
            val secondaryColor = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_secondary else R.color.light_text_secondary
            )
            val mutedColor = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_muted else R.color.light_text_muted
            )
            val accentTeal = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_accent_teal else R.color.light_accent_teal
            )
            val accentGold = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_accent_gold else R.color.light_accent_gold
            )
            val greenColor = ContextCompat.getColor(ctx, R.color.success_green)

            tvBadge.text = key
            tvBadge.setTextColor(
                when {
                    isThisAyahFocused -> accentTeal
                    isRead -> greenColor
                    else -> accentGold
                }
            )

            tvJuzuk.text = ctx.getString(R.string.reader_juzuk_badge, ayah.juzukNumber)
            tvJuzuk.setTextColor(mutedColor)

            when {
                isThisAyahPlaying -> {
                    tvReadTag.visibility = View.VISIBLE
                    tvReadTag.setText(R.string.reader_playing_tag)
                    tvReadTag.setTextColor(accentTeal)
                }
                isRead -> {
                    tvReadTag.visibility = View.VISIBLE
                    tvReadTag.setText(R.string.reader_read_tag)
                    tvReadTag.setTextColor(greenColor)
                }
                else -> {
                    tvReadTag.visibility = View.GONE
                }
            }

            // Butang Main / Jeda Audio
            if (isThisAyahPlaying) {
                btnPlay.setImageResource(R.drawable.ic_pause_circle)
                ImageViewCompat.setImageTintList(btnPlay, ColorStateList.valueOf(accentTeal))
            } else {
                btnPlay.setImageResource(R.drawable.ic_play_circle)
                ImageViewCompat.setImageTintList(
                    btnPlay,
                    ColorStateList.valueOf(if (isThisAyahFocused) accentGold else accentTeal)
                )
            }

            // Butang Muat Turun Offline Ikut Ayat
            when {
                isDownloaded -> {
                    btnDownload.setImageResource(R.drawable.ic_download_done)
                    ImageViewCompat.setImageTintList(btnDownload, ColorStateList.valueOf(greenColor))
                    btnDownload.alpha = 1.0f
                }
                isDownloading -> {
                    btnDownload.setImageResource(R.drawable.ic_download)
                    ImageViewCompat.setImageTintList(btnDownload, ColorStateList.valueOf(accentGold))
                    btnDownload.alpha = 0.55f
                }
                else -> {
                    btnDownload.setImageResource(R.drawable.ic_download)
                    ImageViewCompat.setImageTintList(btnDownload, ColorStateList.valueOf(mutedColor))
                    btnDownload.alpha = 1.0f
                }
            }

            if (isRead) {
                btnReadCheck.setImageResource(R.drawable.ic_check_circle)
                ImageViewCompat.setImageTintList(btnReadCheck, ColorStateList.valueOf(greenColor))
            } else {
                btnReadCheck.setImageResource(R.drawable.ic_check_outline)
                ImageViewCompat.setImageTintList(btnReadCheck, ColorStateList.valueOf(mutedColor))
            }

            val effectiveSp = if (isKidsMode) (arabicFontSp + 4).coerceAtMost(46) else arabicFontSp
            tvArabic.typeface = arabicTypeface
            tvArabic.setTextSize(TypedValue.COMPLEX_UNIT_SP, effectiveSp.toFloat())
            tvArabic.setLineSpacing(0f, if (isKidsMode) 1.85f else 1.6f)
            tvArabic.setTextColor(primaryColor)
            tvArabic.text = ayah.arabicText

            if (showRumi && ayah.rumiText.isNotBlank()) {
                tvRumi.visibility = View.VISIBLE
                tvRumi.text = ayah.rumiText
                tvRumi.setTextColor(accentTeal)
            } else {
                tvRumi.visibility = View.GONE
            }

            tvTranslation.text = ayah.malayTranslation
            tvTranslation.setTextColor(secondaryColor)
            tvTranslation.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isKidsMode) 15f else 14f)

            ImageViewCompat.setImageTintList(
                btnLastRead,
                ColorStateList.valueOf(if (isLastRead) accentTeal else mutedColor)
            )

            if (isBookmarked) {
                btnBookmark.setImageResource(R.drawable.ic_bookmark_filled)
                ImageViewCompat.setImageTintList(btnBookmark, ColorStateList.valueOf(accentGold))
            } else {
                btnBookmark.setImageResource(R.drawable.ic_bookmark)
                ImageViewCompat.setImageTintList(btnBookmark, ColorStateList.valueOf(mutedColor))
            }

            ImageViewCompat.setImageTintList(btnCopy, ColorStateList.valueOf(mutedColor))

            btnPlay.setOnClickListener { onPlayClick(ayah) }
            btnDownload.setOnClickListener { onDownloadClick(ayah) }
            btnReadCheck.setOnClickListener { onReadToggleClick(ayah) }
            btnBookmark.setOnClickListener { onBookmarkClick(ayah) }
            btnLastRead.setOnClickListener { onSetLastReadClick(ayah) }
            btnCopy.setOnClickListener { onCopyClick(ayah) }
            cardRoot.setOnLongClickListener {
                onCardLongClick(ayah)
                true
            }
        }
    }
}

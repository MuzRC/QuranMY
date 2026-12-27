package com.muzrc.quranmy.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.R
import com.muzrc.quranmy.model.SurahInfo

class SurahAdapter(
    private val onSurahClick: (SurahInfo) -> Unit,
    private val onPlayClick: (SurahInfo) -> Unit,
    private val onPinClick: (SurahInfo) -> Unit
) : RecyclerView.Adapter<SurahAdapter.SurahViewHolder>() {

    private var items: List<SurahInfo> = emptyList()
    private var pinnedSet: Set<Int> = emptySet()
    private var readCountProvider: (Int) -> Int = { 0 }
    private var isDarkTheme: Boolean = true
    private var isKidsMode: Boolean = false

    fun submitData(
        newItems: List<SurahInfo>,
        pinned: Set<Int>,
        darkTheme: Boolean,
        kidsMode: Boolean = false,
        surahReadCountProvider: (Int) -> Int
    ) {
        items = newItems
        pinnedSet = pinned
        isDarkTheme = darkTheme
        isKidsMode = kidsMode
        readCountProvider = surahReadCountProvider
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SurahViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_surah_card, parent, false)
        return SurahViewHolder(view)
    }

    override fun onBindViewHolder(holder: SurahViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class SurahViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardRoot: View = itemView.findViewById(R.id.cardSurahRoot)
        private val ivStarBg: ImageView = itemView.findViewById(R.id.ivSurahStarBg)
        private val tvNumber: TextView = itemView.findViewById(R.id.tvSurahNumber)
        private val ivKidsStar: ImageView = itemView.findViewById(R.id.ivSurahKidsStar)
        private val tvName: TextView = itemView.findViewById(R.id.tvSurahName)
        private val tvMeta: TextView = itemView.findViewById(R.id.tvSurahMeta)
        private val tvMeaning: TextView = itemView.findViewById(R.id.tvSurahMeaning)
        private val tvProgressBadge: TextView = itemView.findViewById(R.id.tvSurahProgressBadge)
        private val btnPlay: ImageView = itemView.findViewById(R.id.btnSurahPlay)
        private val btnPin: ImageView = itemView.findViewById(R.id.btnSurahPin)
        private val progressSurah: ProgressBar = itemView.findViewById(R.id.progressSurah)

        fun bind(surah: SurahInfo) {
            val ctx = itemView.context
            val isPinned = pinnedSet.contains(surah.number)
            val readCount = readCountProvider(surah.number).coerceIn(0, surah.ayahCount)
            val pct = if (surah.ayahCount > 0) ((readCount * 100) / surah.ayahCount).coerceIn(0, 100) else 0
            val isCompleted = readCount >= surah.ayahCount && surah.ayahCount > 0

            cardRoot.setBackgroundResource(
                when {
                    isCompleted && isDarkTheme -> R.drawable.bg_card_read_dark
                    isCompleted && !isDarkTheme -> R.drawable.bg_card_read_light
                    isDarkTheme -> R.drawable.bg_card_dark
                    else -> R.drawable.bg_card_light
                }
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
            val amberColor = ContextCompat.getColor(ctx, R.color.streak_amber)

            if (isCompleted && isKidsMode) {
                tvNumber.visibility = View.GONE
                ivKidsStar.visibility = View.VISIBLE
                ImageViewCompat.setImageTintList(ivStarBg, ColorStateList.valueOf(amberColor))
            } else if (isCompleted) {
                tvNumber.visibility = View.VISIBLE
                ivKidsStar.visibility = View.GONE
                tvNumber.text = surah.number.toString()
                tvNumber.setTextColor(greenColor)
                ImageViewCompat.setImageTintList(ivStarBg, ColorStateList.valueOf(greenColor))
            } else {
                tvNumber.visibility = View.VISIBLE
                ivKidsStar.visibility = View.GONE
                tvNumber.text = surah.number.toString()
                tvNumber.setTextColor(accentGold)
                ImageViewCompat.setImageTintList(ivStarBg, null)
            }

            tvName.text = "${surah.number} • ${surah.rumiName} (${surah.arabicName})"
            tvName.setTextColor(primaryColor)

            tvMeta.text = ctx.getString(R.string.surah_meta_format, surah.ayahCount, surah.revelationType)
            tvMeta.setTextColor(secondaryColor)

            tvMeaning.text = surah.malayMeaning
            tvMeaning.setTextColor(mutedColor)

            when {
                isCompleted && isKidsMode -> {
                    tvProgressBadge.visibility = View.VISIBLE
                    tvProgressBadge.setText(R.string.surah_progress_kids_star)
                    tvProgressBadge.setTextColor(amberColor)
                }
                isCompleted -> {
                    tvProgressBadge.visibility = View.VISIBLE
                    tvProgressBadge.setText(R.string.surah_progress_done)
                    tvProgressBadge.setTextColor(greenColor)
                }
                readCount > 0 -> {
                    tvProgressBadge.visibility = View.VISIBLE
                    tvProgressBadge.text = ctx.getString(R.string.surah_progress_ratio, readCount, surah.ayahCount)
                    tvProgressBadge.setTextColor(accentTeal)
                }
                else -> {
                    tvProgressBadge.visibility = View.GONE
                }
            }

            ImageViewCompat.setImageTintList(btnPlay, ColorStateList.valueOf(accentTeal))

            if (isPinned) {
                btnPin.setImageResource(R.drawable.ic_pin_filled)
                ImageViewCompat.setImageTintList(btnPin, ColorStateList.valueOf(accentGold))
            } else {
                btnPin.setImageResource(R.drawable.ic_pin)
                ImageViewCompat.setImageTintList(btnPin, ColorStateList.valueOf(mutedColor))
            }

            progressSurah.progress = pct
            progressSurah.visibility = if (readCount > 0) View.VISIBLE else View.GONE

            cardRoot.setOnClickListener { onSurahClick(surah) }
            btnPlay.setOnClickListener { onPlayClick(surah) }
            btnPin.setOnClickListener { onPinClick(surah) }
        }
    }
}

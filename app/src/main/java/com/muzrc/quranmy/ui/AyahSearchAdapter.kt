package com.muzrc.quranmy.ui

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.R
import com.muzrc.quranmy.model.AyahSearchResult

class AyahSearchAdapter(
    private val arabicTypeface: Typeface,
    private val onResultClick: (AyahSearchResult) -> Unit
) : RecyclerView.Adapter<AyahSearchAdapter.SearchViewHolder>() {

    private var items: List<AyahSearchResult> = emptyList()
    private var isDarkTheme: Boolean = true

    fun submitData(newItems: List<AyahSearchResult>, darkTheme: Boolean) {
        items = newItems
        isDarkTheme = darkTheme
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SearchViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ayah_search, parent, false)
        return SearchViewHolder(view)
    }

    override fun onBindViewHolder(holder: SearchViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class SearchViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardRoot: View = itemView.findViewById(R.id.cardSearchAyahRoot)
        private val tvRef: TextView = itemView.findViewById(R.id.tvSearchAyahRef)
        private val tvArabic: TextView = itemView.findViewById(R.id.tvSearchAyahArabic)
        private val tvMalay: TextView = itemView.findViewById(R.id.tvSearchAyahMalay)

        fun bind(item: AyahSearchResult) {
            val ctx = itemView.context
            cardRoot.setBackgroundResource(
                if (isDarkTheme) R.drawable.bg_card_dark else R.drawable.bg_card_light
            )

            val primaryText = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_primary else R.color.light_text_primary
            )
            val secondaryText = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_secondary else R.color.light_text_secondary
            )
            val accentGold = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_accent_gold else R.color.light_accent_gold
            )

            tvRef.text = "${item.surahNumber}. ${item.surahName} • Ayat ${item.ayahNumber}"
            tvRef.setTextColor(accentGold)

            tvArabic.typeface = arabicTypeface
            tvArabic.text = item.arabicText
            tvArabic.setTextColor(primaryText)

            tvMalay.text = item.malayTranslation
            tvMalay.setTextColor(secondaryText)

            cardRoot.setOnClickListener { onResultClick(item) }
        }
    }
}

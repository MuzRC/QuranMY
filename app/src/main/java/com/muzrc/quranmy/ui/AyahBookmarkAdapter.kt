package com.muzrc.quranmy.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.R
import com.muzrc.quranmy.model.AyahBookmark

class AyahBookmarkAdapter(
    private val onItemClick: (AyahBookmark) -> Unit,
    private val onDeleteClick: (AyahBookmark) -> Unit
) : RecyclerView.Adapter<AyahBookmarkAdapter.BookmarkViewHolder>() {

    private var items: List<AyahBookmark> = emptyList()
    private var isDarkTheme: Boolean = true

    fun submitData(newItems: List<AyahBookmark>, darkTheme: Boolean) {
        items = newItems
        isDarkTheme = darkTheme
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookmarkViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ayah_bookmark, parent, false)
        return BookmarkViewHolder(view)
    }

    override fun onBindViewHolder(holder: BookmarkViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class BookmarkViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardRoot: View = itemView.findViewById(R.id.cardBookmarkAyahRoot)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvBmTitle)
        private val tvSnippet: TextView = itemView.findViewById(R.id.tvBmSnippet)
        private val btnDelete: ImageView = itemView.findViewById(R.id.btnBmDelete)

        fun bind(item: AyahBookmark) {
            val ctx = itemView.context
            cardRoot.setBackgroundResource(
                if (isDarkTheme) R.drawable.bg_card_dark else R.drawable.bg_card_light
            )

            val accentTeal = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_accent_teal else R.color.light_accent_teal
            )
            val secondaryText = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_secondary else R.color.light_text_secondary
            )
            val mutedText = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_muted else R.color.light_text_muted
            )

            tvTitle.text = "${item.surahName} • Ayat ${item.ayahNumber}"
            tvTitle.setTextColor(accentTeal)

            tvSnippet.text = item.snippet
            tvSnippet.setTextColor(secondaryText)

            ImageViewCompat.setImageTintList(btnDelete, ColorStateList.valueOf(mutedText))

            cardRoot.setOnClickListener { onItemClick(item) }
            btnDelete.setOnClickListener { onDeleteClick(item) }
        }
    }
}

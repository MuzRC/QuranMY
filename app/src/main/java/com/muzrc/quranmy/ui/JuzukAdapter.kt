package com.muzrc.quranmy.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.muzrc.quranmy.R
import com.muzrc.quranmy.model.JuzukInfo

class JuzukAdapter(
    private val onJuzukClick: (JuzukInfo) -> Unit
) : RecyclerView.Adapter<JuzukAdapter.JuzukViewHolder>() {

    private var items: List<JuzukInfo> = emptyList()
    private var isDarkTheme: Boolean = true

    fun submitData(newItems: List<JuzukInfo>, darkTheme: Boolean) {
        items = newItems
        isDarkTheme = darkTheme
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JuzukViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_juzuk_card, parent, false)
        return JuzukViewHolder(view)
    }

    override fun onBindViewHolder(holder: JuzukViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class JuzukViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardRoot: View = itemView.findViewById(R.id.cardJuzukRoot)
        private val tvNumber: TextView = itemView.findViewById(R.id.tvJuzukNumber)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvJuzukTitle)
        private val tvStart: TextView = itemView.findViewById(R.id.tvJuzukStart)
        private val tvArabic: TextView = itemView.findViewById(R.id.tvJuzukArabic)

        fun bind(juzuk: JuzukInfo) {
            val ctx = itemView.context

            cardRoot.setBackgroundResource(
                if (isDarkTheme) R.drawable.bg_card_dark else R.drawable.bg_card_light
            )

            val primaryColor = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_primary else R.color.light_text_primary
            )
            val secondaryColor = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_text_secondary else R.color.light_text_secondary
            )
            val accentTeal = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_accent_teal else R.color.light_accent_teal
            )
            val accentGold = ContextCompat.getColor(
                ctx, if (isDarkTheme) R.color.dark_accent_gold else R.color.light_accent_gold
            )

            tvNumber.text = juzuk.number.toString()
            tvNumber.setTextColor(accentGold)

            tvTitle.text = ctx.getString(R.string.juzuk_title_format, juzuk.number, juzuk.rumiTitle)
            tvTitle.setTextColor(primaryColor)

            tvStart.text = ctx.getString(R.string.juzuk_start_format, juzuk.startLabel)
            tvStart.setTextColor(secondaryColor)

            tvArabic.text = juzuk.arabicTitle
            tvArabic.setTextColor(accentTeal)

            cardRoot.setOnClickListener { onJuzukClick(juzuk) }
        }
    }
}

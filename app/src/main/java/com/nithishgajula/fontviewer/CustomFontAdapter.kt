package com.nithishgajula.fontviewer

import android.content.Context
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import android.content.ClipData
import android.content.ClipboardManager

data class FontItem(
    val fileName: String,
    val filePath: String,   // absolute path in cache (we used this to create Typeface)
    val typeface: Typeface
)

class CustomFontAdapter(
    private val context: Context,
    private var fonts: List<FontItem>,
    private var textToShow: String
) : RecyclerView.Adapter<CustomFontAdapter.FontViewHolder>() {

    fun setText(newText: String) {
        textToShow = newText
        notifyDataSetChanged()
    }

    fun setFonts(newFonts: List<FontItem>) {
        fonts = newFonts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FontViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.font_text_item, parent, false)
        return FontViewHolder(v)
    }

    override fun getItemCount(): Int = fonts.size

    override fun onBindViewHolder(holder: FontViewHolder, position: Int) {
        val item = fonts[position]
        holder.sampleText.text = textToShow.ifBlank { "Sample Text" }

        // apply Typeface
        holder.sampleText.typeface = item.typeface

        // optional: show filename in small textview if your item layout has it (I used id font_file_name)
        holder.fileName?.text = item.fileName
        // make file name invisible by default, or visible if you want:
        // holder.fileName?.visibility = View.VISIBLE

        // long press shows filename toast
//        holder.itemView.setOnLongClickListener {
//            Toast.makeText(context, item.fileName, Toast.LENGTH_SHORT).show()
//            true
//        }

        holder.itemView.setOnLongClickListener {
            val textToCopy = textToShow.ifBlank { "Sample Text" }

            // 1) Plain text copy (most compatible)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val plainClip = ClipData.newPlainText("FontViewerText", textToCopy)
            clipboard.setPrimaryClip(plainClip)

            // 2) Optional: also provide HTML fallback (some apps might use this)
            // NOTE: this does NOT embed the actual font file. Receiving app must have font to render it.
            val html = "<span style=\"font-family:${escapeFontName(item.fileName)};\">${escapeHtml(textToCopy)}</span>"
            val htmlClip = ClipData.newHtmlText("FontViewerHTML", textToCopy, html)
            // You can choose to set htmlClip instead of plainClip. Here we keep plainClip as main,
            // and also set htmlClip so some richer pastes may use it:
            clipboard.setPrimaryClip(htmlClip) // if you prefer HTML as primary; otherwise comment out

            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            true
        }

    }

    class FontViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val sampleText: TextView = itemView.findViewById(R.id.font_text_view)
        val fileName: TextView? = itemView.findViewById(R.id.font_file_name) // optional
    }

    private fun escapeHtml(s: String): String {
        return s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    private fun escapeFontName(fileName: String): String {
        // Try to derive a sensible font-family name from filename (remove extension)
        return fileName.substringBeforeLast('.').replace('_', ' ')
    }
}

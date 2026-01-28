package com.nithishgajula.fontviewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView

class FontAdapter(
    private val context: Context,
    private var fontResIds: List<Int>,
    private var textToShow: String
) : RecyclerView.Adapter<FontAdapter.FontViewHolder>() {

    // cache to avoid reloading typefaces repeatedly
    private val typefaceCache = mutableMapOf<Int, Typeface?>()

    fun setText(newText: String) {
        textToShow = newText
        notifyDataSetChanged()
    }

    fun setFonts(newFontResIds: List<Int>) {
        fontResIds = newFontResIds
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FontViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.font_text_item, parent, false)
        return FontViewHolder(v)
    }

    override fun getItemCount(): Int = fontResIds.size

    override fun onBindViewHolder(holder: FontViewHolder, position: Int) {
        val resId = fontResIds[position]

        // load the Typeface (cached)
        val tf = typefaceCache.getOrPut(resId) {
            try {
                ResourcesCompat.getFont(context, resId)
            } catch (e: Exception) {
                null
            }
        }

        // preview text
        val preview = if (textToShow.isBlank()) "Sample Text" else textToShow
        holder.textView.text = preview
        tf?.let { holder.textView.typeface = it }

        // resource entry name (file name without extension) e.g. "my_font_regular"
        val resName = try {
            context.resources.getResourceEntryName(resId)
        } catch (e: Exception) {
            // fallback to resource id string if name can't be resolved
            resId.toString()
        }

        // show filename in the small text view
        holder.fileName.text = resName

        // long press -> copy preview text to clipboard (plain text)
        holder.itemView.setOnLongClickListener {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("FontPreview", preview)
            clipboard.setPrimaryClip(clip)

            Toast.makeText(context, "Copied text from: $resName", Toast.LENGTH_SHORT).show()
            true
        }
    }

    class FontViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textView: TextView = itemView.findViewById(R.id.font_text_view)
        val fileName: TextView = itemView.findViewById(R.id.font_file_name)
    }
}

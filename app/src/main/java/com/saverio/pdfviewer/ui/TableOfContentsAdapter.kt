package com.saverio.pdfviewer.ui

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.saverio.pdfviewer.R

/**
 * Flat list of the PDF outline ("table of contents"). Nested entries are
 * shown indented according to their [Entry.level]. Each entry has a button
 * to add its page to (or remove it from) the bookmarks.
 */
class TableOfContentsAdapter(
    private val entries: List<Entry>,
    private val currentIndex: Int,
    private val isPageBookmarked: (Int) -> Boolean,
    private val onToggleBookmark: (Entry) -> Unit,
    private val onOpen: (Entry) -> Unit
) : RecyclerView.Adapter<TableOfContentsAdapter.ViewHolder>() {

    /** One outline item. [pageIndex] is the 0-based (logical) page. */
    data class Entry(val title: String, val pageIndex: Int, val level: Int)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.table_of_contents_item, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = entries[position]
        val context = holder.itemView.context
        val pageNumber = entry.pageIndex + 1
        val isCurrent = position == currentIndex

        holder.title.text = entry.title
        holder.title.setTypeface(null, if (entry.level == 0) Typeface.BOLD else Typeface.NORMAL)
        holder.page.text = pageNumber.toString()
        holder.currentMarker.visibility = if (isCurrent) View.VISIBLE else View.GONE

        // Indent nested entries (capped so deep outlines stay readable).
        val density = context.resources.displayMetrics.density
        val indentPx = (entry.level.coerceAtMost(MAX_INDENT_LEVEL) * INDENT_STEP_DP * density).toInt()
        (holder.itemView.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val baseMargin = (BASE_MARGIN_DP * density).toInt()
            if (lp.marginStart != baseMargin + indentPx) {
                lp.marginStart = baseMargin + indentPx
                holder.itemView.layoutParams = lp
            }
        }

        val description = context.getString(
            R.string.table_of_contents_item_content_description,
            entry.title,
            pageNumber
        )
        holder.foreground.contentDescription = if (isCurrent) {
            context.getString(R.string.option_selected_content_description, description)
        } else {
            description
        }
        holder.foreground.setOnClickListener { onOpen(entry) }

        val bookmarked = isPageBookmarked(entry.pageIndex)
        holder.bookmark.setImageResource(
            if (bookmarked) R.drawable.ic_yes_bookmark else R.drawable.ic_no_bookmark
        )
        holder.bookmark.contentDescription = context.getString(
            if (bookmarked) R.string.table_of_contents_remove_bookmark
            else R.string.table_of_contents_add_bookmark,
            pageNumber
        )
        holder.bookmark.setOnClickListener {
            val position = holder.adapterPosition
            if (position == RecyclerView.NO_POSITION) return@setOnClickListener
            val clicked = entries[position]
            onToggleBookmark(clicked)
            // Several entries can point to the same page: refresh all of them.
            entries.forEachIndexed { index, other ->
                if (other.pageIndex == clicked.pageIndex) notifyItemChanged(index)
            }
        }
    }

    override fun getItemCount(): Int = entries.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val foreground: View = itemView.findViewById(R.id.tableOfContentsItemForeground)
        val title: TextView = itemView.findViewById(R.id.textTableOfContentsTitle)
        val page: TextView = itemView.findViewById(R.id.textTableOfContentsPage)
        val currentMarker: View = itemView.findViewById(R.id.viewTableOfContentsCurrent)
        val bookmark: ImageView = itemView.findViewById(R.id.buttonTableOfContentsBookmark)
    }

    companion object {
        private const val BASE_MARGIN_DP = 10f
        private const val INDENT_STEP_DP = 16f
        private const val MAX_INDENT_LEVEL = 4
    }
}

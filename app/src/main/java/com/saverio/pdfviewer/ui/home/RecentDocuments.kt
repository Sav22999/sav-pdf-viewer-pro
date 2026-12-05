package com.saverio.pdfviewer.ui.home

import android.content.Context
import com.saverio.pdfviewer.DocumentNameResolver
import com.saverio.pdfviewer.R
import com.saverio.pdfviewer.ViewerDefaultsStore
import com.saverio.pdfviewer.db.DatabaseHandler
import com.saverio.pdfviewer.db.FilesModel
import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Sorting and age-based cleanup of the recent documents list. */
object RecentDocuments {

    // Same format PDFViewer.getNow() uses when storing dates: zero-padded and
    // most-significant first, so plain string comparison orders chronologically.
    private const val STORED_DATE_PATTERN = "yyyy/MM/dd HH:mm:ss"

    private fun FilesModel.lastOpened(): String = lastUpdate.ifBlank { date }

    // Display names resolved through the ContentResolver, keyed by stored path:
    // the home screen re-sorts the list every refresh, so avoid re-querying.
    private val displayNameCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun displayName(context: Context, file: FilesModel): String {
        val key = file.path + "\u0000" + file.id
        return displayNameCache.getOrPut(key) {
            DocumentNameResolver.resolveDisplayName(context, file.path, file.id)
        }
    }

    /** Sort labels, in the same order as [ViewerDefaultsStore.RECENTS_SORT_OPTIONS]. */
    fun sortLabel(context: Context, sort: String): String = context.getString(
        when (sort) {
            ViewerDefaultsStore.RECENTS_SORT_OLDEST_OPENED -> R.string.recents_sort_oldest_opened
            ViewerDefaultsStore.RECENTS_SORT_DATE_ADDED -> R.string.recents_sort_date_added
            ViewerDefaultsStore.RECENTS_SORT_NAME_ASC -> R.string.recents_sort_name_asc
            ViewerDefaultsStore.RECENTS_SORT_NAME_DESC -> R.string.recents_sort_name_desc
            else -> R.string.recents_sort_last_opened
        }
    )

    /** Label of a "remove older than" choice (days, 0 = never). */
    fun maxAgeLabel(context: Context, days: Int): String = context.getString(
        when (days) {
            7 -> R.string.settings_recents_max_age_1_week
            30 -> R.string.settings_recents_max_age_1_month
            90 -> R.string.settings_recents_max_age_3_months
            180 -> R.string.settings_recents_max_age_6_months
            365 -> R.string.settings_recents_max_age_1_year
            else -> R.string.settings_recents_max_age_never
        }
    )

    fun sort(context: Context, files: List<FilesModel>, sort: String): List<FilesModel> {
        return when (sort) {
            ViewerDefaultsStore.RECENTS_SORT_OLDEST_OPENED -> files.sortedBy { it.lastOpened() }
            ViewerDefaultsStore.RECENTS_SORT_DATE_ADDED ->
                files.sortedByDescending { it.date.ifBlank { it.lastUpdate } }

            ViewerDefaultsStore.RECENTS_SORT_NAME_ASC,
            ViewerDefaultsStore.RECENTS_SORT_NAME_DESC -> {
                val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
                val byName = files
                    .map { it to displayName(context, it) }
                    .sortedWith { a, b -> collator.compare(a.second, b.second) }
                    .map { it.first }
                if (sort == ViewerDefaultsStore.RECENTS_SORT_NAME_DESC) byName.reversed() else byName
            }

            else -> files.sortedByDescending { it.lastOpened() }
        }
    }

    /**
     * Removes the recent documents not opened for longer than the configured
     * maximum age (see [ViewerDefaultsStore.loadRecentsMaxAgeDays]).
     * Returns the number of removed entries.
     */
    fun removeExpired(context: Context): Int {
        val maxAgeDays = ViewerDefaultsStore.loadRecentsMaxAgeDays(context)
        if (maxAgeDays <= ViewerDefaultsStore.RECENTS_MAX_AGE_NEVER) return 0

        val cutoff = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -maxAgeDays) }
        val cutoffText = SimpleDateFormat(STORED_DATE_PATTERN, Locale.US).format(cutoff.time)

        val database = DatabaseHandler(context)
        var removed = 0
        database.getFiles().forEach { file ->
            val lastOpened = file.lastOpened()
            // Entries without a (valid) date are kept: their age is unknown.
            if (lastOpened.length == STORED_DATE_PATTERN.length && lastOpened < cutoffText) {
                database.deleteFile(file.id)
                removed++
            }
        }
        return removed
    }
}

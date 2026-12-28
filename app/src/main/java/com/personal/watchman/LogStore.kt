package com.personal.watchman

import android.content.Context
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LogStore {
    private const val PREFS = "watchman_logs"
    private const val KEY_ENTRIES = "entries"

    fun appendEntry(context: Context, domain: String, source: String) {
        val time = SimpleDateFormat("h:mm a", Locale.US).format(Date())
        val line = "• $time — $domain (via ${source.substringAfterLast('.')})"
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_ENTRIES, "") ?: ""
        val updated = if (existing.isBlank()) line else "$existing\n$line"
        prefs.edit { putString(KEY_ENTRIES, updated) }
    }

    fun consumeEntries(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entries = prefs.getString(KEY_ENTRIES, null)
        if (!entries.isNullOrBlank()) prefs.edit { remove(KEY_ENTRIES) }
        return entries
    }
}

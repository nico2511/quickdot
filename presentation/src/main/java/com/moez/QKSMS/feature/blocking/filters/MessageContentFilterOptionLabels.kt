package dev.octoshrimpy.quik.feature.blocking.filters

import android.content.Context
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.model.MessageContentFilter

object MessageContentFilterOptionLabels {

    fun summarize(context: Context, filter: MessageContentFilter): String? {
        val parts = mutableListOf<String>()
        if (filter.caseSensitive) {
            parts += context.getString(R.string.message_content_filter_option_case)
        }
        if (filter.isRegex) {
            parts += context.getString(R.string.message_content_filter_option_regex)
        }
        if (filter.includeContacts) {
            parts += context.getString(R.string.message_content_filter_option_contacts)
        }
        if (parts.isEmpty()) return null
        val sep = context.getString(R.string.message_content_filter_options_separator)
        return parts.joinToString(separator = sep)
    }
}
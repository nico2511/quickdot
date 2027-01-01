package dev.octoshrimpy.quik.feature.conversations

import android.view.View
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import dev.octoshrimpy.quik.R

internal fun bindConversationListAccessibility(
    row: View,
    contentDescription: CharSequence,
    archiveLabel: String,
    readLabel: String,
    onArchive: () -> Unit,
    onToggleRead: () -> Unit,
) {
    row.contentDescription = contentDescription
    ViewCompat.setAccessibilityDelegate(row, object : AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.contentDescription = contentDescription
            info.addAction(
                AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                    R.id.accessibility_action_archive,
                    archiveLabel,
                ),
            )
            info.addAction(
                AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                    R.id.accessibility_action_toggle_read,
                    readLabel,
                ),
            )
        }

        override fun performAccessibilityAction(host: View, action: Int, args: android.os.Bundle?): Boolean {
            return when (action) {
                R.id.accessibility_action_archive -> {
                    onArchive()
                    true
                }
                R.id.accessibility_action_toggle_read -> {
                    onToggleRead()
                    true
                }
                else -> super.performAccessibilityAction(host, action, args)
            }
        }
    })
}
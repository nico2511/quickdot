package dev.octoshrimpy.quik.common.util

import android.view.View
import androidx.annotation.StringRes
import com.google.android.material.snackbar.Snackbar
import dev.octoshrimpy.quik.R

object UndoSnackbar {

    fun show(anchor: View, themeColor: Int, @StringRes message: Int, onUndo: () -> Unit) {
        Snackbar.make(anchor, message, Snackbar.LENGTH_LONG)
            .setAction(R.string.button_undo) { onUndo() }
            .setActionTextColor(themeColor)
            .show()
    }
}
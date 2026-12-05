/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.common.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import android.widget.ImageView
import androidx.core.graphics.drawable.toBitmap
import dev.octoshrimpy.quik.R
object QdIconLayers {

    val unreadAccent: Pair<Int, Int> = R.drawable.qd_unread to R.drawable.qd_unread_accent
    val swatchAccent: Pair<Int, Int> = R.drawable.qd_swatch to R.drawable.qd_swatch_accent
    val speakUnseenAccent: Pair<Int, Int> =
        R.drawable.ic_speak_unseen_widget to R.drawable.ic_speak_unseen_widget_accent

    fun layeredDrawable(
        context: Context,
        @DrawableRes base: Int,
        @DrawableRes accent: Int,
        baseTint: Int,
        accentTint: Int,
    ): Drawable {
        val baseLayer = requireDrawable(context, base).mutate().tinted(baseTint)
        val accentLayer = requireDrawable(context, accent).mutate().tinted(accentTint)
        return LayerDrawable(arrayOf(baseLayer, accentLayer))
    }

    fun layeredBitmap(
        context: Context,
        @DrawableRes base: Int,
        @DrawableRes accent: Int,
        baseTint: Int,
        accentTint: Int,
        sizePx: Int,
    ): Bitmap {
        return layeredDrawable(context, base, accent, baseTint, accentTint)
            .toBitmap(sizePx, sizePx)
    }

    private fun requireDrawable(context: Context, @DrawableRes id: Int): Drawable {
        return ContextCompat.getDrawable(context, id)
            ?: error("Missing drawable $id")
    }

    private fun Drawable.tinted(color: Int): Drawable {
        val wrapped = DrawableCompat.wrap(this).mutate()
        DrawableCompat.setTint(wrapped, color)
        return wrapped
    }

    fun ImageView.setLayeredQdIcon(
        @DrawableRes base: Int,
        @DrawableRes accent: Int,
        baseTint: Int,
        accentTint: Int,
    ) {
        imageTintList = null
        setImageDrawable(layeredDrawable(context, base, accent, baseTint, accentTint))
    }
}
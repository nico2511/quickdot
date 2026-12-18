/*
 * Copyright (C) 2026
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Menu
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import dev.octoshrimpy.quik.R

/** Thin circular outlines for back, call, and overflow on the conversation toolbar. */
object ComposeToolbarChrome {

    fun applyNavigation(toolbar: Toolbar, context: Context, tint: Int) {
        val back = ContextCompat.getDrawable(context, R.drawable.qd_back) ?: return
        toolbar.navigationIcon = iconInThinCircle(context, back, tint)
    }

    fun wrapActionMenuIcons(context: Context, menu: Menu, tint: Int) {
        setCircledIcon(context, menu, R.id.call, R.drawable.qd_call, tint)
        setCircledIcon(context, menu, R.id.info, R.drawable.qd_more, tint)
    }

    private fun setCircledIcon(context: Context, menu: Menu, itemId: Int, @DrawableRes iconRes: Int, tint: Int) {
        val item = menu.findItem(itemId) ?: return
        val base = ContextCompat.getDrawable(context, iconRes) ?: return
        item.icon = iconInThinCircle(context, base, tint)
    }

    fun iconInThinCircle(context: Context, source: Drawable, tint: Int): Drawable {
        val density = context.resources.displayMetrics.density
        val circleSize = (40 * density).toInt().coerceAtLeast(1)
        val iconSize = (22 * density).toInt().coerceAtLeast(1)
        val stroke = (1 * density).toInt().coerceAtLeast(1)

        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(stroke, tint)
            setBounds(0, 0, circleSize, circleSize)
        }

        val icon = DrawableCompat.wrap(source.mutate()).apply {
            DrawableCompat.setTint(this, tint)
            setBounds(0, 0, iconSize, iconSize)
        }

        val inset = (circleSize - iconSize) / 2
        return LayerDrawable(arrayOf(ring, icon)).apply {
            setLayerSize(0, circleSize, circleSize)
            setLayerSize(1, iconSize, iconSize)
            setLayerInset(1, inset, inset, inset, inset)
            setBounds(0, 0, circleSize, circleSize)
        }
    }
}
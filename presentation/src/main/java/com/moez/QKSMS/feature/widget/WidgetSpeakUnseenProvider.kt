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

package dev.octoshrimpy.quik.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.widget.RemoteViews
import dagger.android.AndroidInjection
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.AccentPaint
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.QdIconLayers
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.receiver.SpeakThreadsReceiver
import dev.octoshrimpy.quik.util.Preferences
import javax.inject.Inject

class WidgetSpeakUnseenProvider : AppWidgetProvider() {

    @Inject lateinit var prefs: Preferences
    @Inject lateinit var colors: Colors

    override fun onReceive(context: Context, intent: Intent) {
        AndroidInjection.inject(this, context)
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)

        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, appWidgetId: Int) {
        val remoteViews = RemoteViews(context.packageName, R.layout.widget_speak_unseen)

        val systemNight = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        val night = AccentPaint.night(prefs.nightMode.get(), prefs.night.get(), systemNight)
        remoteViews.setInt(R.id.speakUnseenBackground, "setColorFilter", context.getColorCompat(when (night) {
            true -> R.color.backgroundDark
            false -> R.color.white
        }))
        val iconTint = context.getColorCompat(when (night) {
            true -> R.color.textPrimaryDark
            false -> R.color.textPrimary
        })
        val accent = colors.accentColor()
        val iconSize = 72.dpToPx(context)
        val layered = QdIconLayers.layeredBitmap(
            context,
            QdIconLayers.speakUnseenAccent.first,
            QdIconLayers.speakUnseenAccent.second,
            iconTint,
            accent,
            iconSize,
        )
        remoteViews.setImageViewBitmap(R.id.speakUnseenImage, layered)

        val speakUnseenPendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, SpeakThreadsReceiver::class.java)
                .putExtra("threadId", -1L),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        remoteViews.setOnClickPendingIntent(R.id.speakUnseenRoot, speakUnseenPendingIntent)

        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, remoteViews)
    }

}
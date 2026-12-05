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
package dev.octoshrimpy.quik.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import dev.octoshrimpy.quik.manager.WidgetManager
import dev.octoshrimpy.quik.manager.scheduleMessageAlarm
import dev.octoshrimpy.quik.receiver.NightModeReceiver
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NightModeManager @Inject constructor(
    private val context: Context,
    private val prefs: Preferences,
    private val widgetManager: WidgetManager
) {

    fun updateCurrentTheme() {
        when (prefs.nightMode.get()) {
            Preferences.NIGHT_MODE_SYSTEM -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }

            Preferences.NIGHT_MODE_OFF -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }

            Preferences.NIGHT_MODE_ON -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }

            Preferences.NIGHT_MODE_AUTO -> {
                val night = NightModeSchedule.isScheduledNight(
                    prefs.nightStart.get(),
                    prefs.nightEnd.get()
                )
                prefs.night.set(night)
                AppCompatDelegate.setDefaultNightMode(when (night) {
                    true -> AppCompatDelegate.MODE_NIGHT_YES
                    false -> AppCompatDelegate.MODE_NIGHT_NO
                })
            }
        }
        widgetManager.updateTheme()
        scheduleAutoAlarmsIfNeeded()
    }

    fun updateNightMode(mode: Int) {
        prefs.nightMode.set(mode)

        if (mode != Preferences.NIGHT_MODE_AUTO) {
            prefs.night.set(mode == Preferences.NIGHT_MODE_ON)
        }

        updateCurrentTheme()
    }

    fun setNightStart(hour: Int, minute: Int) {
        prefs.nightStart.set("$hour:$minute")
        updateCurrentTheme()
    }

    fun setNightEnd(hour: Int, minute: Int) {
        prefs.nightEnd.set("$hour:$minute")
        updateCurrentTheme()
    }

    fun parseTime(time: String): Calendar = NightModeSchedule.parseTime(time)

    private fun scheduleAutoAlarmsIfNeeded() {
        val dayIntent = pendingNightModeIntent(0)
        val nightIntent = pendingNightModeIntent(1)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (prefs.nightMode.get() != Preferences.NIGHT_MODE_AUTO) {
            alarmManager.cancel(dayIntent)
            alarmManager.cancel(nightIntent)
            return
        }

        val now = System.currentTimeMillis()
        val dayMs = NightModeSchedule.nextInstanceOfTime(prefs.nightEnd.get(), now).timeInMillis
        val nightMs = NightModeSchedule.nextInstanceOfTime(prefs.nightStart.get(), now).timeInMillis
        scheduleMessageAlarm(context, dayMs, dayIntent)
        scheduleMessageAlarm(context, nightMs, nightIntent)
    }

    private fun pendingNightModeIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, NightModeReceiver::class.java)
        return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
package com.enzatech.habitos.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.enzatech.habitos.R

object NotificationChannels {
    const val REMINDERS = "reminders"
    const val FOCUS = "focus"
    const val SUMMARY = "summary"

    fun createAll(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val reminders = NotificationChannel(
            REMINDERS,
            context.getString(R.string.channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_reminders_desc)
        }

        val focus = NotificationChannel(
            FOCUS,
            context.getString(R.string.channel_focus_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_focus_desc)
        }

        val summary = NotificationChannel(
            SUMMARY,
            context.getString(R.string.channel_summary_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.channel_summary_desc)
        }

        manager.createNotificationChannels(listOf(reminders, focus, summary))
    }
}
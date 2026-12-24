package com.enzatech.habitos.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.enzatech.habitos.MainActivity
import com.enzatech.habitos.R
import com.enzatech.habitos.notifications.NotificationChannels

class WeeklyResetWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        postWeeklyResetNotification()
        RecoveryWorkScheduler.scheduleWeeklyReset(applicationContext)
        return Result.success()
    }

    private fun postWeeklyResetNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_WEEKLY_RESET, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            WEEKLY_RESET_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            NotificationChannels.SUMMARY,
        )
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(applicationContext.getString(R.string.weekly_reset_notif_title))
            .setContentText(applicationContext.getString(R.string.weekly_reset_notif_body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(WEEKLY_RESET_NOTIFICATION_ID, notification)
    }

    companion object {
        private const val WEEKLY_RESET_NOTIFICATION_ID = 9001
    }
}
package com.enzatech.habitos.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.enzatech.habitos.domain.RecoveryRules
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object RecoveryWorkScheduler {
    private const val ROLLOVER_WORK_NAME = "habitos_daily_rollover"
    private const val WEEKLY_RESET_WORK_NAME = "habitos_weekly_reset"

    fun scheduleAll(context: Context) {
        scheduleDailyRollover(context)
        scheduleWeeklyReset(context)
    }

    fun scheduleDailyRollover(context: Context) {
        val request = PeriodicWorkRequestBuilder<RolloverWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            ROLLOVER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun scheduleWeeklyReset(context: Context) {
        val delayMs = RecoveryRules.nextSunday18DelayMillis(ZonedDateTime.now())
        val request = OneTimeWorkRequestBuilder<WeeklyResetWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WEEKLY_RESET_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
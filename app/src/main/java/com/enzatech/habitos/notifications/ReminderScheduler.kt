package com.enzatech.habitos.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.enzatech.habitos.MainActivity
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskDao
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.domain.ReminderKind
import com.enzatech.habitos.domain.computeReminderTimes
import kotlinx.coroutines.flow.first

class ReminderScheduler(
    private val context: Context,
    private val taskDao: TaskDao,
    private val settingsStore: SettingsStore,
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    suspend fun scheduleFor(task: TaskEntity) {
        if (task.id == 0L) return
        cancelFor(task.id)
        if (!task.reminderEnabled || task.status != TaskStatus.PLANNED) return

        val settings = settingsStore.settingsFlow.first()
        val reminders = computeReminderTimes(
            task = task,
            settings = settings,
            nowMillis = System.currentTimeMillis(),
        )
        reminders.forEach { item ->
            val pi = buildAlarmPendingIntent(
                taskId = task.id,
                title = task.title,
                kind = item.kind,
            )
            scheduleExactOrFallback(item.triggerAtMillis, pi)
        }
    }

    fun cancelFor(taskId: Long) {
        val manager = alarmManager ?: return
        ReminderKind.entries.forEach { kind ->
            val pi = buildAlarmPendingIntent(taskId = taskId, title = "", kind = kind)
            manager.cancel(pi)
        }
    }

    fun scheduleSnooze(taskId: Long, title: String, delayMinutes: Int = 5) {
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        val pi = buildAlarmPendingIntent(taskId = taskId, title = title, kind = ReminderKind.START)
        scheduleExactOrFallback(triggerAt, pi)
    }

    fun scheduleForRoutine(routineId: Long, name: String, triggerAtMillis: Long) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_ROUTINE_REMINDER
            putExtra(ReminderReceiver.EXTRA_ROUTINE_ID, routineId)
            putExtra(ReminderReceiver.EXTRA_TITLE, name)
        }
        val reqCode = routineRequestCode(routineId)
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        scheduleExactOrFallback(triggerAtMillis, pi)
    }

    fun cancelForRoutine(routineId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_ROUTINE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            routineRequestCode(routineId),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarmManager?.cancel(pi)
    }

    suspend fun rescheduleAllFuture() {
        val tasks = taskDao.getAll()
        tasks.filter {
            it.parentTaskId == null &&
                it.status == TaskStatus.PLANNED &&
                it.reminderEnabled &&
                it.scheduledEpochDay != null &&
                it.startMinute != null
        }.forEach { task ->
            scheduleFor(task)
        }
    }

    @SuppressLint("MissingPermission")
    fun showFocusFinishedNotification(title: String, plannedMin: Int) {
        if (!hasNotificationPermission()) return
        val displayTitle = title.ifBlank { context.getString(R.string.focus_default_title) }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            FOCUS_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.FOCUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.focus_finished_title, plannedMin))
            .setContentText(displayTitle)
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(FOCUS_NOTIFICATION_ID, notification)
    }

    fun canScheduleExact(): Boolean {
        val manager = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun scheduleExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val manager = alarmManager ?: return
        if (canScheduleExact()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun buildAlarmPendingIntent(
        taskId: Long,
        title: String,
        kind: ReminderKind,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TASK_REMINDER
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_KIND, kind.name)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(taskId, kind),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    companion object {
        private const val FOCUS_NOTIFICATION_ID = 900_001

        fun requestCodeFor(taskId: Long, kind: ReminderKind): Int {
            var hash = taskId.hashCode()
            hash = 31 * hash + kind.ordinal
            return hash
        }

        fun routineRequestCode(routineId: Long): Int = (routineId.hashCode() * 31) + 777
    }
}
package com.enzatech.habitos.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.enzatech.habitos.HabitOSApp
import com.enzatech.habitos.MainActivity
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.domain.ReminderKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? HabitOSApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_TASK_REMINDER -> handleTaskReminder(context, app, intent)
                    ACTION_SNOOZE -> handleSnooze(context, app, intent)
                    ACTION_SKIP -> handleSkip(context, app, intent)
                    ACTION_ROUTINE_REMINDER -> handleRoutineReminder(context, intent)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleTaskReminder(context: Context, app: HabitOSApp, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        if (taskId == 0L) return
        val kindName = intent.getStringExtra(EXTRA_KIND) ?: ReminderKind.START.name
        val kind = runCatching { ReminderKind.valueOf(kindName) }.getOrDefault(ReminderKind.START)

        val task = app.container.database.taskDao().getById(taskId) ?: return
        if (task.status != TaskStatus.PLANNED || !task.reminderEnabled) return

        // NUDGE only fires if the user has not started focusing on this task
        if (kind == ReminderKind.NUDGE) {
            val activeSession = app.container.focusRepository.observeActiveSession().first()
            if (activeSession?.taskId == taskId) return
        }

        val message = when (kind) {
            ReminderKind.LEAD -> context.getString(R.string.notif_lead_body, task.title)
            ReminderKind.START -> context.getString(R.string.notif_start_body, task.title)
            ReminderKind.NUDGE -> context.getString(R.string.notif_nudge_body, task.title)
            ReminderKind.WRAP_UP -> context.getString(R.string.notif_wrapup_body, task.title)
        }

        postTaskNotification(context, taskId, task.title, message, kind)
    }

    private fun handleSnooze(context: Context, app: HabitOSApp, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, taskId.toInt())
        NotificationManagerCompat.from(context).cancel(notifId)
        if (taskId != 0L) {
            app.container.reminderScheduler.scheduleSnooze(taskId, title, delayMinutes = 5)
        }
    }

    private suspend fun handleSkip(context: Context, app: HabitOSApp, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, taskId.toInt())
        NotificationManagerCompat.from(context).cancel(notifId)
        if (taskId != 0L) {
            val task = app.container.taskRepository.getById(taskId)
            if (task != null) {
                app.container.taskRepository.update(task.copy(status = TaskStatus.SKIPPED))
            }
            app.container.reminderScheduler.cancelFor(taskId)
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleRoutineReminder(context: Context, intent: Intent) {
        if (!hasNotificationPermission(context)) return
        val routineId = intent.getLongExtra(EXTRA_ROUTINE_ID, 0L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            ReminderScheduler.routineRequestCode(routineId),
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.notif_start_body, title))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ReminderScheduler.routineRequestCode(routineId), notification)
    }

    @SuppressLint("MissingPermission")
    private fun postTaskNotification(
        context: Context,
        taskId: Long,
        title: String,
        message: String,
        kind: ReminderKind,
    ) {
        if (!hasNotificationPermission(context)) return
        val notifId = ReminderScheduler.requestCodeFor(taskId, kind)

        val startIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_FOCUS_TASK_ID, taskId)
        }
        val startPi = PendingIntent.getActivity(
            context,
            notifId + 1,
            startIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            snoozeIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val skipIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SKIP
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val skipPi = PendingIntent.getBroadcast(
            context,
            notifId + 3,
            skipIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(startPi)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.notif_action_start), startPi)
            .addAction(0, context.getString(R.string.notif_action_snooze), snoozePi)
            .addAction(0, context.getString(R.string.notif_action_skip), skipPi)
            .build()

        NotificationManagerCompat.from(context).notify(notifId, notification)
    }

    private fun hasNotificationPermission(context: Context): Boolean {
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
        const val ACTION_TASK_REMINDER = "com.enzatech.habitos.ACTION_TASK_REMINDER"
        const val ACTION_SNOOZE = "com.enzatech.habitos.ACTION_SNOOZE"
        const val ACTION_SKIP = "com.enzatech.habitos.ACTION_SKIP"
        const val ACTION_ROUTINE_REMINDER = "com.enzatech.habitos.ACTION_ROUTINE_REMINDER"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_ROUTINE_ID = "extra_routine_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
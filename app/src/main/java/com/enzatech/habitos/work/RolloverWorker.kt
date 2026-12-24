package com.enzatech.habitos.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.enzatech.habitos.HabitOSApp

class RolloverWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HabitOSApp ?: return Result.success()
        app.container.rolloverUseCase.run()
        return Result.success()
    }
}
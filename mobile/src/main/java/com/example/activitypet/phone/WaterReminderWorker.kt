package com.example.activitypet.phone

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class WaterReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {
    override fun doWork(): Result {
        val context = applicationContext
        if (!WaterReminderScheduler.isEnabled(context)) return Result.success()
        WaterReminderScheduler.createChannel(context)
        if (WaterReminderScheduler.shouldNotifyNow(context)) {
            WaterReminderScheduler.notify(context)
        }
        WaterReminderScheduler.schedule(context)
        return Result.success()
    }
}

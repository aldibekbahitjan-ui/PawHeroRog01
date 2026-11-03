package com.example.activitypet.phone

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WaterReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == WaterReminderScheduler.ACTION_ADD_WATER) {
            val appContext = context.applicationContext
            PhoneRepository.get(appContext).addWater(200)
            PhoneRepository.get(appContext).syncNow()
            WaterReminderScheduler.cancelCurrentNotification(appContext)
            WaterReminderScheduler.schedule(appContext)
        }
    }
}

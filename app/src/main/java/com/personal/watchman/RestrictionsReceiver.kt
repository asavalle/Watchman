package com.personal.watchman

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class RestrictionsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED ->
                WatchmanApp.scheduleDailyDigest(context, ExistingPeriodicWorkPolicy.KEEP)
            Intent.ACTION_APPLICATION_RESTRICTIONS_CHANGED ->
                WatchmanApp.scheduleDailyDigest(context, ExistingPeriodicWorkPolicy.UPDATE)
            "com.personal.watchman.TEST_SMS" -> {
                val request = OneTimeWorkRequestBuilder<DailySmsWorker>().build()
                WorkManager.getInstance(context).enqueue(request)
            }
        }
    }
}

package com.personal.watchman

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.RestrictionsManager
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

class WatchmanApp : Application() {

    override fun onCreate() {
        super.onCreate()
        scheduleDailyDigest(this, ExistingPeriodicWorkPolicy.KEEP)

        // Automatically reschedule if you edit the time in ManageEngine MDM Plus
        val filter = IntentFilter(Intent.ACTION_APPLICATION_RESTRICTIONS_CHANGED)
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    scheduleDailyDigest(context, ExistingPeriodicWorkPolicy.UPDATE)
                }
            },
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    companion object {
        fun scheduleDailyDigest(context: Context, policy: ExistingPeriodicWorkPolicy) {
            val rm = context.getSystemService(RESTRICTIONS_SERVICE) as RestrictionsManager
            val rawTime = rm.applicationRestrictions.getString("daily_sms_time")?.trim() ?: "21:00"

            val parts = rawTime.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.takeIf { (it in 0..23) } ?: 21
            val minute = parts.getOrNull(1)?.toIntOrNull()?.takeIf { (it in 0..59) } ?: 0

            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }

            val initialDelay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<DailySmsWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "watchman_daily_accountability_sms",
                policy,
                request,
            )
        }
    }
}

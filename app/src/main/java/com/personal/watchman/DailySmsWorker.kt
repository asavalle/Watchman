package com.personal.watchman

import android.content.Context
import android.content.RestrictionsManager
import android.telephony.SmsManager
import androidx.work.Worker
import androidx.work.WorkerParameters

class DailySmsWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val logs = LogStore.consumeEntries(applicationContext) ?: "No links opened today."
        val rm = applicationContext.getSystemService(Context.RESTRICTIONS_SERVICE) as RestrictionsManager
        val partnerNumber = rm.applicationRestrictions.getString("accountability_phone_number")?.trim()

        if (partnerNumber.isNullOrBlank()) return Result.success()

        try {
            @Suppress("DEPRECATION")
            val smsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                applicationContext.getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            }

            if (smsManager == null) return Result.failure()

            val message = "Watchman Daily Link Log:\n$logs"
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(partnerNumber, null, parts, null, null)
            return Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }
}

package com.personal.watchman

import android.content.Context
import android.content.RestrictionsManager
import android.telephony.SmsManager
import androidx.work.Worker
import androidx.work.WorkerParameters

class DailySmsWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val logs = LogStore.consumeEntries(applicationContext) ?: return Result.success()
        val rm = applicationContext.getSystemService(Context.RESTRICTIONS_SERVICE) as RestrictionsManager
        val partnerNumber = rm.applicationRestrictions.getString("accountability_phone_number")?.trim()

        if (partnerNumber.isNullOrBlank()) return Result.success()

        val smsManager = applicationContext.getSystemService(SmsManager::class.java)
        val parts = smsManager.divideMessage("Watchman Daily Link Log:\n$logs")
        smsManager.sendMultipartTextMessage(partnerNumber, null, parts, null, null)
        return Result.success()
    }
}

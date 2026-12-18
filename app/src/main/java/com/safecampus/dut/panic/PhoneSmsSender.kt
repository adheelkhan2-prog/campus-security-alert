package com.safecampus.dut.panic

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.safecampus.dut.data.repo.SmsSender

/** Sends SOS texts in the background with SmsManager. Without the SMS permission it sends nothing. */
class PhoneSmsSender(private val context: Context) : SmsSender {
    fun hasPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    override fun send(phone: String, text: String): Boolean {
        if (!hasPermission()) return false
        val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        } ?: return false
        return runCatching {
            val parts = manager.divideMessage(text)
            manager.sendMultipartTextMessage(phone, null, parts, null, null)
            true
        }.getOrDefault(false)
    }
}

package com.uom.vvdmc.dr.reminder

import android.app.Activity
import android.os.Bundle

/**
 * Trampoline-safe transparent Activity launched directly from notification actions
 * (compliant with Android 12+ notification trampoline restrictions).
 * Marks the shift reminder as sent, stops any active voice/repeat alarms,
 * opens WhatsApp with the prepared message, and immediately finishes.
 */
class WhatsAppSendProxyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val shiftNumber = intent?.getIntExtra(DailyReminderHelper.EXTRA_SHIFT_NUMBER, 0) ?: 0
        val reportDate = intent?.getStringExtra(DailyReminderHelper.EXTRA_REPORT_DATE).orEmpty()
        val message = intent?.getStringExtra(DailyReminderHelper.EXTRA_WA_MESSAGE).orEmpty()

        if (shiftNumber in 1..3 && reportDate.isNotBlank()) {
            DailyReminderHelper.markShiftWaSent(this, reportDate, shiftNumber)
        } else {
            ShiftVoiceAlertHelper.stop()
        }

        if (message.isNotBlank()) {
            ShiftWhatsAppFormatter.shareToWhatsApp(this, message)
        }

        finish()
    }
}

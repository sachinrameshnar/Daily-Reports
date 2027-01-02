package com.uom.vvdmc.dr.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.uom.vvdmc.dr.MainActivity
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.ReportRepository
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.security.RoleAccessController
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action == EmployeeAlertServiceController.ACTION_RESTART_EMPLOYEE_ALERT_SERVICE) {
            RoleAccessController.sanitizeSession(context)
            EmployeeAlertServiceController.stop(context)
            if (RoleAccessController.isEmployeeSession(context)) {
                AllowanceAlertWorkScheduler.ensureScheduled(context, triggerImmediateCheck = true)
            } else {
                AllowanceAlertWorkScheduler.cancel(context)
            }
            return
        }

        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            RoleAccessController.sanitizeSession(context)
            val isAdminEnabled = DailyReminderHelper.isReminderEnabled(context) && DailyReminderHelper.isAdminLoggedIn(context)
            if (isAdminEnabled) {
                DailyReminderHelper.scheduleShiftDutyAlerts(context)
            } else {
                DailyReminderHelper.cancelDailyReminder(context)
            }
            if (RoleAccessController.isEmployeeSession(context)) {
                DailyReminderHelper.scheduleShiftWaReminders(context)
                EmployeeAlertServiceController.startIfEmployee(context)
                AllowanceAlertWorkScheduler.ensureScheduled(context, triggerImmediateCheck = true)
            } else {
                if (!isAdminEnabled) {
                    DailyReminderHelper.cancelShiftWaReminders(context)
                }
                EmployeeAlertServiceController.stop(context)
                AllowanceAlertWorkScheduler.cancel(context)
            }
            return
        }

        val shiftNumber = intent?.getIntExtra(DailyReminderHelper.EXTRA_SHIFT_NUMBER, 0) ?: 0
        if (action == DailyReminderHelper.ACTION_SHIFT_WA_MARK_SENT) {
            val reportDate = intent.getStringExtra(DailyReminderHelper.EXTRA_REPORT_DATE).orEmpty()
            if (shiftNumber in 1..3) {
                DailyReminderHelper.markShiftWaSent(context, reportDate, shiftNumber)
            } else {
                ShiftVoiceAlertHelper.stop()
            }
            return
        }

        if (action == DailyReminderHelper.ACTION_SHIFT_WA_REMINDER ||
            action == DailyReminderHelper.ACTION_SHIFT_WA_REPEAT
        ) {
            val isRepeat = action == DailyReminderHelper.ACTION_SHIFT_WA_REPEAT
            val isAdminEnabled = DailyReminderHelper.isReminderEnabled(context) && DailyReminderHelper.isAdminLoggedIn(context)
            val isEmployee = RoleAccessController.isEmployeeSession(context)
            if (isAdminEnabled || isEmployee) {
                if (!isRepeat) {
                    if (shiftNumber in 1..3) {
                        DailyReminderHelper.scheduleSingleShiftWaAlarm(context, shiftNumber, forceNextDay = true)
                    } else {
                        DailyReminderHelper.scheduleShiftWaReminders(context)
                    }
                }
                val pendingResult = goAsync()
                val finished = AtomicBoolean(false)
                val completeOnce = {
                    if (finished.compareAndSet(false, true)) {
                        try {
                            pendingResult.finish()
                        } catch (_: Exception) {
                            // Ignore if already finished
                        }
                    }
                }
                val shown = DailyReminderHelper.showShiftWhatsAppReminderNotification(
                    context = context,
                    requestedShiftNumber = shiftNumber,
                    isRepeat = isRepeat,
                    onVoiceComplete = completeOnce
                )
                if (!shown) {
                    completeOnce()
                }
            } else {
                DailyReminderHelper.cancelShiftWaReminders(context)
            }
            return
        }

        if (DailyReminderHelper.isReminderEnabled(context) && DailyReminderHelper.isAdminLoggedIn(context)) {
            DailyReminderHelper.showShiftDutyNotification(context, shiftNumber)
            if (shiftNumber in 1..3) {
                DailyReminderHelper.scheduleSingleShiftAlarm(context, shiftNumber, forceNextDay = true)
            } else {
                DailyReminderHelper.scheduleShiftDutyAlerts(context)
            }
        } else {
            DailyReminderHelper.cancelDailyReminder(context)
        }
    }
}

object ShiftWhatsAppFormatter {
    const val DEFAULT_LOCATION_NAME = "तळेरे"

    fun getLocationName(context: Context): String {
        val raw = context.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE)
            .getString(DailyReminderHelper.KEY_WA_LOCATION_NAME, DEFAULT_LOCATION_NAME)
            ?.trim()
            .orEmpty()
        return raw.ifBlank { DEFAULT_LOCATION_NAME }
    }

    fun shiftTimeLabel(shiftNumber: Int): String = when (shiftNumber) {
        1 -> "०७:०० ते ०३:००"
        2 -> "०३:०० ते ११:००"
        else -> "११:०० ते ०७:००"
    }

    fun buildMessage(
        shiftTime: String,
        staffList: List<String>,
        locationName: String = DEFAULT_LOCATION_NAME
    ): String {
        val resolvedLocation = locationName.trim().ifBlank { DEFAULT_LOCATION_NAME }
        val lines = staffList
            .map { it.replace("\n", " ").trim() }
            .filter { it.isNotBlank() }
            .map { raw ->
                val isOt = raw.contains("(OFF OT)", ignoreCase = true) ||
                    raw.contains("(OT)", ignoreCase = true) ||
                    Regex("""\b(OFF\s+OT|OT)\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw)
                val marathiFull = EmployeeNameMapper.toMarathiPdfName(raw)
                val cleanName = marathiFull
                    .replace(Regex("""\s*\([^)]*\)\s*"""), " ")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                    .ifBlank { raw }
                val role = if (isOt) "ओटी" else "ड्युटी"
                "*$cleanName* ($role)"
            }

        return buildString {
            appendLine("*$resolvedLocation* - *$shiftTime*")
            if (lines.isNotEmpty()) {
                appendLine()
                append(lines.joinToString("\n"))
            }
        }
    }

    fun buildDirectSendIntent(context: Context, message: String): Intent {
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        val waIntent = Intent(baseIntent).setPackage("com.whatsapp")
        if (waIntent.resolveActivity(pm) != null) return waIntent
        val waBusinessIntent = Intent(baseIntent).setPackage("com.whatsapp.w4b")
        if (waBusinessIntent.resolveActivity(pm) != null) return waBusinessIntent
        return Intent.createChooser(baseIntent, "Send Shift on WhatsApp").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun shareToWhatsApp(context: Context, message: String) {
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            context.startActivity(Intent(baseIntent).setPackage("com.whatsapp"))
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(baseIntent).setPackage("com.whatsapp.w4b"))
            } catch (_: ActivityNotFoundException) {
                try {
                    context.startActivity(Intent.createChooser(baseIntent, "Send Shift on WhatsApp"))
                } catch (_: Exception) {
                    Toast.makeText(context, "WhatsApp आढळले नाही", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

object ShiftVoiceAlertHelper {
    private const val TAG = "ShiftVoiceAlert"
    private const val UTTERANCE_PREFIX = "wa_shift_voice_"
    private const val MAX_HOLD_MS = 18_000L
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var pendingInitTts: TextToSpeech? = null
    @Volatile
    private var activeUtteranceId: String? = null
    @Volatile
    private var activeCallback: (() -> Unit)? = null
    private var timeoutRunnable: Runnable? = null

    fun speak(
        context: Context,
        message: String,
        forceMediaStream: Boolean = false,
        onStatusError: ((String) -> Unit)? = null,
        onComplete: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (forceMediaStream) {
            val musicVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1
            if (musicVol <= 0) {
                onStatusError?.invoke("मीडिया आवाज (Volume) बंद आहे — कृपया आवाज वाढवा.")
                onComplete?.invoke()
                return
            }
        } else {
            val notifVol = audioManager?.getStreamVolume(AudioManager.STREAM_NOTIFICATION) ?: 1
            if (notifVol <= 0) {
                Log.i(TAG, "Notification stream volume is 0; skipping voice alert.")
                onComplete?.invoke()
                return
            }
        }

        val myUtteranceId = "$UTTERANCE_PREFIX${System.currentTimeMillis()}"
        val doneGuard = AtomicBoolean(false)
        val finishNow: () -> Unit = {
            if (doneGuard.compareAndSet(false, true)) {
                timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                timeoutRunnable = null
                if (activeUtteranceId == myUtteranceId) {
                    activeUtteranceId = null
                    activeCallback = null
                }
                onComplete?.invoke()
            }
        }

        mainHandler.post {
            stopOnMainThread()
            activeUtteranceId = myUtteranceId
            activeCallback = finishNow

            val timeout = Runnable {
                Log.w(TAG, "Voice alert timed out for utterance $myUtteranceId")
                finishNow()
            }
            timeoutRunnable = timeout
            mainHandler.postDelayed(timeout, MAX_HOLD_MS)

            val speakBlock: (TextToSpeech) -> Unit = { engine ->
                try {
                    val chosenLocale = applyBestLanguage(engine)
                    if (chosenLocale == null) {
                        Log.w(TAG, "No supported Marathi/Hindi TTS voice installed.")
                        onStatusError?.invoke("फोनवर मराठी/हिंदी Voice पॅक नाही. Settings > Text-to-Speech मधून डाउनलोड करा.")
                        finishNow()
                    } else {
                        Log.d(TAG, "Speaking with locale=$chosenLocale, forceMedia=$forceMediaStream")
                        engine.setSpeechRate(0.95f)
                        engine.setPitch(1.0f)
                        val streamType = if (forceMediaStream) {
                            AudioManager.STREAM_MUSIC
                        } else {
                            AudioManager.STREAM_NOTIFICATION
                        }
                        val usage = if (forceMediaStream) {
                            AudioAttributes.USAGE_MEDIA
                        } else {
                            AudioAttributes.USAGE_NOTIFICATION
                        }
                        engine.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(usage)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        engine.setOnUtteranceProgressListener(
                            object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) = Unit
                                override fun onDone(utteranceId: String?) {
                                    if (utteranceId == myUtteranceId) {
                                        mainHandler.post { finishNow() }
                                    }
                                }
                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    if (utteranceId == myUtteranceId) {
                                        mainHandler.post {
                                            onStatusError?.invoke("Voice वाजवताना त्रुटी आली.")
                                            finishNow()
                                        }
                                    }
                                }
                                override fun onError(utteranceId: String?, errorCode: Int) {
                                    if (utteranceId == myUtteranceId) {
                                        Log.w(TAG, "TTS errorCode=$errorCode")
                                        mainHandler.post {
                                            onStatusError?.invoke("Voice वाजवताना त्रुटी आली (कोड: $errorCode).")
                                            finishNow()
                                        }
                                    }
                                }
                            }
                        )
                        val params = Bundle().apply {
                            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, streamType)
                            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                        }
                        val speakText = if (chosenLocale.language == "en") {
                            "Attention! Time to send your duty report on WhatsApp group."
                        } else {
                            message
                        }
                        val res = engine.speak(speakText, TextToSpeech.QUEUE_FLUSH, params, myUtteranceId)
                        if (res != TextToSpeech.SUCCESS) {
                            Log.w(TAG, "TTS speak() returned $res")
                            onStatusError?.invoke("Voice सुरू करता आला नाही (TTS Error).")
                            finishNow()
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "TTS speak exception", e)
                    onStatusError?.invoke("Voice त्रुटी: ${e.localizedMessage ?: "Unknown"}")
                    finishNow()
                }
            }

            val existing = tts
            if (existing != null) {
                speakBlock(existing)
            } else {
                initTtsAndSpeak(appCtx, triedGoogleFallback = false, speakBlock = speakBlock) { errMsg ->
                    onStatusError?.invoke(errMsg)
                    finishNow()
                }
            }
        }
    }

    private fun initTtsAndSpeak(
        appCtx: Context,
        triedGoogleFallback: Boolean,
        speakBlock: (TextToSpeech) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val engineRef = arrayOfNulls<TextToSpeech>(1)
            val listener = TextToSpeech.OnInitListener { status ->
                mainHandler.post {
                    val engine = engineRef[0] ?: pendingInitTts
                    pendingInitTts = null
                    if (status == TextToSpeech.SUCCESS && engine != null) {
                        tts = engine
                        speakBlock(engine)
                    } else {
                        Log.w(TAG, "TTS init failed status=$status, triedGoogleFallback=$triedGoogleFallback")
                        try {
                            engine?.shutdown()
                        } catch (_: Exception) {
                            // Ignore shutdown failure
                        }
                        if (!triedGoogleFallback) {
                            initTtsAndSpeak(appCtx, triedGoogleFallback = true, speakBlock = speakBlock, onError = onError)
                        } else {
                            onError("फोनवर Text-to-Speech (Google Speech) उपलब्ध नाही.")
                        }
                    }
                }
            }
            val instance = if (triedGoogleFallback) {
                TextToSpeech(appCtx, listener, "com.google.android.tts")
            } else {
                TextToSpeech(appCtx, listener)
            }
            engineRef[0] = instance
            pendingInitTts = instance
        } catch (e: Exception) {
            Log.w(TAG, "TTS constructor failed", e)
            onError("Text-to-Speech सुरू करता आला नाही.")
        }
    }

    fun stop() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            stopOnMainThread()
        } else {
            mainHandler.post { stopOnMainThread() }
        }
    }

    private fun stopOnMainThread() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
        activeUtteranceId = null
        try {
            tts?.stop()
        } catch (_: Exception) {
            // Ignore TTS stop failures
        }
        val cb = activeCallback
        activeCallback = null
        cb?.invoke()
    }

    private fun applyBestLanguage(engine: TextToSpeech): Locale? {
        val candidates = listOf(
            Locale.forLanguageTag("mr-IN"),
            Locale.forLanguageTag("hi-IN"),
            Locale.forLanguageTag("en-IN"),
            Locale.ENGLISH
        )
        for (locale in candidates) {
            val res = engine.setLanguage(locale)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return locale
            }
        }
        return null
    }
}

object DailyReminderHelper {
    private const val PREFS_NAME = "pdf_bills_prefs"
    private const val KEY_REMINDER_ENABLED = "daily_reminder_enabled"
    private const val KEY_REMINDER_HOUR = "daily_reminder_hour"
    private const val KEY_REMINDER_MINUTE = "daily_reminder_minute"
    const val KEY_WA_LEAD_MINUTES = "wa_reminder_lead_minutes"
    const val KEY_WA_LOCATION_NAME = "wa_location_name"
    const val KEY_WA_VOICE_ENABLED = "wa_voice_reminder_enabled"
    private const val KEY_WA_SENT_PREFIX = "wa_sent_"
    private const val WA_REPEAT_INTERVAL_MS = 10L * 60L * 1000L
    const val WA_VOICE_MESSAGE = "लक्ष द्या! तुमचा आजचा ड्युटी रिपोर्ट पाठवण्याची वेळ झाली आहे. कृपया तुमची शिफ्ट माहिती WhatsApp ग्रुपवर पाठवा."
    const val DEFAULT_WA_LEAD_MINUTES = 30
    val ALLOWED_WA_LEAD_MINUTES = listOf(15, 30, 45, 60)

    private const val CHANNEL_ID = "admin_shift_duty_alert_channel_v2"
    private const val LEGACY_CHANNEL_ID = "admin_shift_duty_alert_channel"
    private const val WA_CHANNEL_ID = "admin_shift_wa_reminder_channel_v1"
    private const val ACTION_SHIFT_DUTY_ALERT = "com.uom.vvdmc.dr.ACTION_SHIFT_DUTY_ALERT"
    const val ACTION_SHIFT_WA_REMINDER = "com.uom.vvdmc.dr.ACTION_SHIFT_WA_REMINDER"
    const val ACTION_SHIFT_WA_REPEAT = "com.uom.vvdmc.dr.ACTION_SHIFT_WA_REPEAT"
    const val ACTION_SHIFT_WA_MARK_SENT = "com.uom.vvdmc.dr.ACTION_SHIFT_WA_MARK_SENT"
    const val EXTRA_SHIFT_NUMBER = "extra_shift_number"
    const val EXTRA_REPORT_DATE = "extra_report_date"
    const val EXTRA_WA_MESSAGE = "extra_wa_message"

    private const val REQUEST_CODE_SHIFT_1 = 1001
    private const val REQUEST_CODE_SHIFT_2 = 1002
    private const val REQUEST_CODE_SHIFT_3 = 1003

    private const val REQUEST_CODE_WA_SHIFT_1 = 1101
    private const val REQUEST_CODE_WA_SHIFT_2 = 1102
    private const val REQUEST_CODE_WA_SHIFT_3 = 1103

    private const val REQUEST_CODE_WA_REPEAT_1 = 1201
    private const val REQUEST_CODE_WA_REPEAT_2 = 1202
    private const val REQUEST_CODE_WA_REPEAT_3 = 1203

    private data class ShiftTiming(
        val shiftNumber: Int,
        val hour: Int,
        val minute: Int,
        val title: String,
        val requestCode: Int
    )

    private val SHIFT_TIMINGS = listOf(
        ShiftTiming(1, 7, 0, "Shift 1 Duty Alert (07:00 - 15:00)", REQUEST_CODE_SHIFT_1),
        ShiftTiming(2, 15, 0, "Shift 2 Duty Alert (15:00 - 23:00)", REQUEST_CODE_SHIFT_2),
        ShiftTiming(3, 23, 0, "Shift 3 Duty Alert (23:00 - 07:00)", REQUEST_CODE_SHIFT_3)
    )

    // Lead time before each shift starts is configurable (15 / 30 / 45 / 60 min)
    private val WA_REMINDER_TIMINGS = listOf(
        ShiftTiming(1, 6, 30, "Shift 1 WhatsApp Reminder", REQUEST_CODE_WA_SHIFT_1),
        ShiftTiming(2, 14, 30, "Shift 2 WhatsApp Reminder", REQUEST_CODE_WA_SHIFT_2),
        ShiftTiming(3, 22, 30, "Shift 3 WhatsApp Reminder", REQUEST_CODE_WA_SHIFT_3)
    )

    fun isVoiceReminderEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_WA_VOICE_ENABLED, true)
    }

    fun setVoiceReminderEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_WA_VOICE_ENABLED, enabled)
        }
        if (!enabled) {
            ShiftVoiceAlertHelper.stop()
        }
    }

    private fun waSentKey(dateStr: String, shiftNumber: Int): String {
        val normDate = normalizeDigits(dateStr.trim()).replace('/', '-')
        return "${KEY_WA_SENT_PREFIX}${normDate}_s$shiftNumber"
    }

    fun isShiftWaSent(context: Context, dateStr: String, shiftNumber: Int): Boolean {
        if (dateStr.isBlank() || shiftNumber !in 1..3) return false
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(waSentKey(dateStr, shiftNumber), false)
    }

    fun markShiftWaSent(context: Context, dateStr: String, shiftNumber: Int) {
        if (shiftNumber !in 1..3) return
        val effectiveDate = dateStr.trim().ifBlank {
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        }
        val normToday = normalizeDigits(LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")))
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            // Keep preferences compact by clearing older sent flags
            prefs.all.keys
                .filter { it.startsWith(KEY_WA_SENT_PREFIX) && !it.startsWith("${KEY_WA_SENT_PREFIX}${normToday}_") }
                .forEach { remove(it) }
            putBoolean(waSentKey(effectiveDate, shiftNumber), true)
        }
        cancelShiftWaRepeat(context, shiftNumber)
        ShiftVoiceAlertHelper.stop()
        WA_REMINDER_TIMINGS.find { it.shiftNumber == shiftNumber }?.let { shift ->
            NotificationManagerCompat.from(context).cancel(shift.requestCode)
        }
    }

    private fun shiftStartMillisToday(shiftNumber: Int): Long {
        val startHour = when (shiftNumber) {
            1 -> 7
            2 -> 15
            else -> 23
        }
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, startHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun waRepeatRequestCode(shiftNumber: Int): Int = when (shiftNumber) {
        1 -> REQUEST_CODE_WA_REPEAT_1
        2 -> REQUEST_CODE_WA_REPEAT_2
        else -> REQUEST_CODE_WA_REPEAT_3
    }

    private fun shiftWaRepeatPendingIntent(context: Context, shiftNumber: Int): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_SHIFT_WA_REPEAT
            putExtra(EXTRA_SHIFT_NUMBER, shiftNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            waRepeatRequestCode(shiftNumber),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleNextShiftWaRepeat(context: Context, shiftNumber: Int) {
        if (shiftNumber !in 1..3) return
        val nextAt = System.currentTimeMillis() + WA_REPEAT_INTERVAL_MS
        val shiftStartAt = shiftStartMillisToday(shiftNumber)
        if (nextAt >= shiftStartAt) {
            cancelShiftWaRepeat(context, shiftNumber)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = shiftWaRepeatPendingIntent(context, shiftNumber)
        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAt, pi)
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle alarm
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAt, pi)
    }

    private fun cancelShiftWaRepeat(context: Context, shiftNumber: Int) {
        if (shiftNumber !in 1..3) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(shiftWaRepeatPendingIntent(context, shiftNumber))
    }

    fun getWaLeadMinutes(context: Context): Int {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_WA_LEAD_MINUTES, DEFAULT_WA_LEAD_MINUTES)
        return if (raw in ALLOWED_WA_LEAD_MINUTES) raw else DEFAULT_WA_LEAD_MINUTES
    }

    fun setWaLeadMinutes(context: Context, minutes: Int) {
        val valid = if (minutes in ALLOWED_WA_LEAD_MINUTES) minutes else DEFAULT_WA_LEAD_MINUTES
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_WA_LEAD_MINUTES, valid)
        }
        val isAdminEnabled = isReminderEnabled(context) && isAdminLoggedIn(context)
        val isEmployee = RoleAccessController.isEmployeeSession(context)
        if (isAdminEnabled || isEmployee) {
            scheduleShiftWaReminders(context)
        }
    }

    fun getWaLocationName(context: Context): String {
        return ShiftWhatsAppFormatter.getLocationName(context)
    }

    fun setWaLocationName(context: Context, locationName: String): String {
        val cleaned = locationName.trim().ifBlank { ShiftWhatsAppFormatter.DEFAULT_LOCATION_NAME }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_WA_LOCATION_NAME, cleaned)
        }
        return cleaned
    }

    fun waReminderHourMinute(shiftNumber: Int, leadMinutes: Int): Pair<Int, Int> {
        val shiftStartTotalMinutes = when (shiftNumber) {
            1 -> 7 * 60
            2 -> 15 * 60
            else -> 23 * 60
        }
        val total = (shiftStartTotalMinutes - leadMinutes + 24 * 60) % (24 * 60)
        return (total / 60) to (total % 60)
    }

    fun formatWaTime12h(shiftNumber: Int, leadMinutes: Int): String {
        val (hour24, minute) = waReminderHourMinute(shiftNumber, leadMinutes)
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }

    fun isAdminLoggedIn(context: Context): Boolean {
        return RoleAccessController.isAdminSession(context)
    }

    fun isReminderEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMINDER_ENABLED, true)
    }

    fun getReminderTime(context: Context): Pair<Int, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hour = prefs.getInt(KEY_REMINDER_HOUR, 7).coerceIn(0, 23)
        val minute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
        return hour to minute
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun setShiftAlertsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_REMINDER_ENABLED, enabled)
        }
        if (enabled && isAdminLoggedIn(context)) {
            scheduleShiftDutyAlerts(context)
        } else {
            cancelDailyReminder(context)
        }
    }

    fun saveReminderSettings(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_REMINDER_ENABLED, enabled)
            putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23))
            putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 59))
        }
        if (enabled && isAdminLoggedIn(context)) {
            scheduleShiftDutyAlerts(context)
        } else {
            cancelDailyReminder(context)
        }
    }

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Duty Alert (Admin)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies Admin at each shift start time (07:00, 15:00, 23:00)."
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(channel)
        }
        if (manager.getNotificationChannel(WA_CHANNEL_ID) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val waChannel = NotificationChannel(
                WA_CHANNEL_ID,
                "Shift WhatsApp Reminder (Admin)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminds Admin 30 min before each shift (06:30, 14:30, 22:30) to send duty message on WhatsApp."
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(waChannel)
        }
    }

    fun scheduleDailyReminder(context: Context, @Suppress("UNUSED_PARAMETER") hour: Int, @Suppress("UNUSED_PARAMETER") minute: Int) {
        scheduleShiftDutyAlerts(context)
    }

    fun scheduleShiftDutyAlerts(context: Context) {
        if (!isReminderEnabled(context) || !isAdminLoggedIn(context)) {
            cancelDailyReminder(context)
            return
        }
        ensureNotificationChannel(context)
        SHIFT_TIMINGS.forEach { shift ->
            scheduleSingleShiftAlarm(context, shift.shiftNumber, forceNextDay = false)
        }
        scheduleShiftWaReminders(context)
    }

    fun scheduleShiftWaReminders(context: Context) {
        val isAdminEnabled = isReminderEnabled(context) && isAdminLoggedIn(context)
        val isEmployee = RoleAccessController.isEmployeeSession(context)
        if (!isAdminEnabled && !isEmployee) {
            cancelShiftWaReminders(context)
            return
        }
        ensureNotificationChannel(context)
        WA_REMINDER_TIMINGS.forEach { shift ->
            scheduleSingleShiftWaAlarm(context, shift.shiftNumber, forceNextDay = false)
        }
    }

    fun scheduleSingleShiftWaAlarm(context: Context, shiftNumber: Int, forceNextDay: Boolean = false) {
        val isAdminEnabled = isReminderEnabled(context) && isAdminLoggedIn(context)
        val isEmployee = RoleAccessController.isEmployeeSession(context)
        if (!isAdminEnabled && !isEmployee) return
        val shift = WA_REMINDER_TIMINGS.find { it.shiftNumber == shiftNumber } ?: return
        val leadMinutes = getWaLeadMinutes(context)
        val (alarmHour, alarmMinute) = waReminderHourMinute(shift.shiftNumber, leadMinutes)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = shiftWaPendingIntent(context, shift)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarmHour)
            set(Calendar.MINUTE, alarmMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle alarm
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            pendingIntent
        )
    }

    fun scheduleSingleShiftAlarm(context: Context, shiftNumber: Int, forceNextDay: Boolean = false) {
        if (!isAdminLoggedIn(context)) return
        val shift = SHIFT_TIMINGS.find { it.shiftNumber == shiftNumber } ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = shiftPendingIntent(context, shift)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, shift.hour)
            set(Calendar.MINUTE, shift.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle alarm
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            pendingIntent
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        SHIFT_TIMINGS.forEach { shift ->
            alarmManager.cancel(shiftPendingIntent(context, shift))
        }
        if (!RoleAccessController.isEmployeeSession(context)) {
            cancelShiftWaReminders(context)
        }
        // Also cancel any legacy single-alarm PendingIntent
        val legacyIntent = Intent(context, DailyReminderReceiver::class.java)
        val legacyPi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SHIFT_1,
            legacyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(legacyPi)
    }

    fun cancelShiftWaReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        WA_REMINDER_TIMINGS.forEach { shift ->
            alarmManager.cancel(shiftWaPendingIntent(context, shift))
            cancelShiftWaRepeat(context, shift.shiftNumber)
        }
        ShiftVoiceAlertHelper.stop()
    }

    @SuppressLint("MissingPermission")
    fun showShiftDutyNotification(context: Context, requestedShiftNumber: Int): Boolean {
        if (!isAdminLoggedIn(context)) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        ensureNotificationChannel(context)

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val effectiveShiftNumber = if (requestedShiftNumber in 1..3) {
            requestedShiftNumber
        } else {
            when (currentHour) {
                in 7..14 -> 1
                in 15..22 -> 2
                else -> 3
            }
        }
        val shift = SHIFT_TIMINGS.find { it.shiftNumber == effectiveShiftNumber } ?: SHIFT_TIMINGS.first()

        val today = LocalDate.now()
        val todayStr = today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        val dayOfWeekStr = today.dayOfWeek.name.lowercase(Locale.ENGLISH)
            .replaceFirstChar { it.titlecase(Locale.ENGLISH) }

        val reports = ReportRepository(context).getAllReports()
        val todayReport = reports.find { normalizeDigits(it.date.trim()) == todayStr }

        val dutyGuards: List<String> = if (todayReport != null) {
            when (effectiveShiftNumber) {
                1 -> todayReport.shift1Staff
                2 -> todayReport.shift2Staff
                else -> todayReport.shift3Staff
            }.map { EmployeeNameMapper.toEnglishDisplayName(it.trim()) }.filter { it.isNotBlank() }
        } else {
            val assignments = StaffRepository(context).getShiftAssignmentsForDate(todayStr, dayOfWeekStr)
            when (effectiveShiftNumber) {
                1 -> assignments.shift1Guards
                2 -> assignments.shift2Guards
                else -> assignments.shift3Guards
            }.map { EmployeeNameMapper.toEnglishDisplayName(it.trim()) }.filter { it.isNotBlank() }
        }

        val statusNote = if (todayReport == null) {
            "Daily report pending — tap to enter"
        } else {
            "Daily report saved"
        }
        val bodyText = if (dutyGuards.isNotEmpty()) {
            "On Duty: ${dutyGuards.joinToString(", ")}\nDate: $todayStr • $statusNote"
        } else {
            "Shift ${shift.shiftNumber} started ($todayStr) • $statusNote"
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            shift.requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_daily_entry)
            .setContentTitle(shift.title)
            .setContentText(
                if (dutyGuards.isNotEmpty()) {
                    "On Duty: ${dutyGuards.joinToString(", ")}"
                } else {
                    "Shift ${shift.shiftNumber} started ($todayStr)"
                }
            )
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(shift.requestCode, notification)
        return true
    }

    fun sendTestShiftAlert(context: Context): Boolean {
        return showShiftDutyNotification(context, 0)
    }

    @SuppressLint("MissingPermission")
    fun showShiftWhatsAppReminderNotification(
        context: Context,
        requestedShiftNumber: Int,
        isRepeat: Boolean = false,
        onVoiceComplete: (() -> Unit)? = null
    ): Boolean {
        val isAdmin = isAdminLoggedIn(context)
        val isEmployee = RoleAccessController.isEmployeeSession(context)
        if (!isAdmin && !isEmployee) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        ensureNotificationChannel(context)

        val isTest = requestedShiftNumber !in 1..3
        val nowCal = Calendar.getInstance()
        val minutesNow = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val effectiveShiftNumber = if (!isTest) {
            requestedShiftNumber
        } else {
            when {
                minutesNow < 11 * 60 -> 1
                minutesNow < 19 * 60 -> 2
                else -> 3
            }
        }
        val shift = WA_REMINDER_TIMINGS.find { it.shiftNumber == effectiveShiftNumber } ?: WA_REMINDER_TIMINGS.first()
        val shiftTime = ShiftWhatsAppFormatter.shiftTimeLabel(effectiveShiftNumber)

        val today = LocalDate.now()
        val todayStr = today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        val dayOfWeekStr = today.dayOfWeek.name.lowercase(Locale.ENGLISH)
            .replaceFirstChar { it.titlecase(Locale.ENGLISH) }

        if (!isTest) {
            if (isShiftWaSent(context, todayStr, effectiveShiftNumber)) {
                cancelShiftWaRepeat(context, effectiveShiftNumber)
                return false
            }
            if (System.currentTimeMillis() >= shiftStartMillisToday(effectiveShiftNumber)) {
                cancelShiftWaRepeat(context, effectiveShiftNumber)
                return false
            }
        }

        val reports = ReportRepository(context).getAllReports()
        val todayReport = reports.find { normalizeDigits(it.date.trim()) == todayStr }

        val rawStaff: List<String> = if (todayReport != null) {
            when (effectiveShiftNumber) {
                1 -> todayReport.shift1Staff
                2 -> todayReport.shift2Staff
                else -> todayReport.shift3Staff
            }
        } else {
            val assignments = StaffRepository(context).getShiftAssignmentsForDate(todayStr, dayOfWeekStr)
            when (effectiveShiftNumber) {
                1 -> assignments.shift1Guards
                2 -> assignments.shift2Guards
                else -> assignments.shift3Guards
            }
        }.filter { it.isNotBlank() }

        // Strict employee targeting: send notification ONLY to employees actually assigned to this shift
        var isCurrentEmpOt = false
        if (isEmployee) {
            val empId = RoleAccessController.currentEmployeeId(context) ?: run {
                if (!isTest) cancelShiftWaRepeat(context, effectiveShiftNumber)
                return false
            }
            val currentMember = StaffRepository(context).getStaffMembers().find { it.id == empId } ?: run {
                if (!isTest) cancelShiftWaRepeat(context, effectiveShiftNumber)
                return false
            }
            val matchedEntry = rawStaff.firstOrNull { entry ->
                EmployeeNameMapper.matchesSamePerson(entry, currentMember.fullName)
            } ?: run {
                if (!isTest) cancelShiftWaRepeat(context, effectiveShiftNumber)
                return false
            }
            isCurrentEmpOt = matchedEntry.contains("(OFF OT)", ignoreCase = true) ||
                matchedEntry.contains("(OT)", ignoreCase = true) ||
                Regex("""\b(OFF\s+OT|OT)\b""", RegexOption.IGNORE_CASE).containsMatchIn(matchedEntry)
        }

        val leadMinutes = getWaLeadMinutes(context)
        val locationName = ShiftWhatsAppFormatter.getLocationName(context)
        val waMessage = ShiftWhatsAppFormatter.buildMessage(shiftTime, rawStaff, locationName)

        val waProxyIntent = Intent(context, WhatsAppSendProxyActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SHIFT_NUMBER, if (isTest) 0 else shift.shiftNumber)
            putExtra(EXTRA_REPORT_DATE, todayStr)
            putExtra(EXTRA_WA_MESSAGE, waMessage)
        }
        val waPendingIntent = PendingIntent.getActivity(
            context,
            shift.requestCode + 100,
            waProxyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markSentIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_SHIFT_WA_MARK_SENT
            putExtra(EXTRA_SHIFT_NUMBER, shift.shiftNumber)
            putExtra(EXTRA_REPORT_DATE, todayStr)
        }
        val markSentPendingIntent = PendingIntent.getBroadcast(
            context,
            shift.requestCode + 200,
            markSentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            shift.requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationTitle = if (isEmployee) {
            val dutyWord = if (isCurrentEmpOt) "ओटी" else "ड्युटी"
            "तुमची Shift ${shift.shiftNumber} $dutyWord ($shiftTime)"
        } else {
            "${shift.title} ($shiftTime)"
        }
        val shortPreview = when {
            rawStaff.isEmpty() -> "$leadMinutes मिनिटांत Shift ${shift.shiftNumber} सुरू ($shiftTime) — कर्मचारी नोंद नाही"
            isRepeat -> "रिमाइंडर: अद्याप WhatsApp वर पाठवलेले नाही — पाठवण्यासाठी टॅप करा"
            else -> "$leadMinutes मिनिटांत Shift ${shift.shiftNumber} सुरू — WhatsApp वर पाठवण्यासाठी टॅप करा"
        }
        val statusFooter = if (todayReport == null) "\n(आजचा रिपोर्ट सेव्ह नाही — शेड्यूलनुसार यादी)" else ""

        val builder = NotificationCompat.Builder(context, WA_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_daily_entry)
            .setContentTitle(notificationTitle)
            .setContentText(shortPreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$waMessage$statusFooter"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(if (rawStaff.isNotEmpty()) waPendingIntent else openAppPendingIntent)

        if (rawStaff.isNotEmpty()) {
            builder.addAction(
                R.drawable.ic_daily_entry,
                "Send WhatsApp",
                waPendingIntent
            )
            if (!isTest) {
                builder.addAction(
                    R.drawable.ic_daily_entry,
                    "पाठवले ✓",
                    markSentPendingIntent
                )
            }
        }

        NotificationManagerCompat.from(context).notify(shift.requestCode, builder.build())

        if (!isTest && rawStaff.isNotEmpty()) {
            scheduleNextShiftWaRepeat(context, effectiveShiftNumber)
        }

        if (rawStaff.isNotEmpty() && isVoiceReminderEnabled(context)) {
            ShiftVoiceAlertHelper.speak(
                context = context,
                message = WA_VOICE_MESSAGE,
                forceMediaStream = isTest,
                onComplete = onVoiceComplete
            )
        } else {
            onVoiceComplete?.invoke()
        }
        return true
    }

    fun sendTestShiftWhatsAppReminder(context: Context): Boolean {
        return showShiftWhatsAppReminderNotification(context, 0)
    }

    private fun shiftPendingIntent(context: Context, shift: ShiftTiming): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_SHIFT_DUTY_ALERT
            putExtra(EXTRA_SHIFT_NUMBER, shift.shiftNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            shift.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun shiftWaPendingIntent(context: Context, shift: ShiftTiming): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_SHIFT_WA_REMINDER
            putExtra(EXTRA_SHIFT_NUMBER, shift.shiftNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            shift.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun normalizeDigits(input: String): String {
        val devanagariDigits = "०१२३४५६७८९"
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = devanagariDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return sb.toString()
    }
}

data class PaidAllowanceAlert(
    val key: String,
    val employeeName: String,
    val title: String,
    val monthTitle: String,
    val amount: Int,
    val paidDate: String,
    val timestamp: Long
)

object AllowanceNotificationHelper {
    const val EXTRA_OPEN_ALLOWANCE_TAB = "extra_open_allowance_tab"
    private const val PREFS_NAME = "allowance_notifications_prefs"
    private const val KEY_PENDING_ALERTS = "pending_employee_alerts"
    private const val KEY_NOTIFIED_ALERT_KEYS = "notified_alert_keys"
    private const val CHANNEL_ID = "allowance_paid_channel_v2"
    private const val LEGACY_CHANNEL_ID = "allowance_paid_channel"

    private val alertLock = Any()

    internal fun alertToken(key: String, timestamp: Long): String = "$key|$timestamp"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "भत्ता पेमेंट सूचना",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "OT किंवा Food Allowance Paid झाल्यावर सूचना देते."
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun recordPaidAllowanceAndNotify(
        context: Context,
        key: String,
        employeeName: String,
        title: String,
        monthTitle: String,
        amount: Int,
        paidDate: String
    ) {
        if (!RoleAccessController.isAdminSession(context)) return
        val alert = PaidAllowanceAlert(
            key = key,
            employeeName = employeeName,
            title = title,
            monthTitle = monthTitle,
            amount = amount,
            paidDate = paidDate,
            timestamp = System.currentTimeMillis()
        )
        synchronized(alertLock) {
            val list = loadAllAlerts(context).filterNot { it.key == key }.toMutableList()
            list.add(alert)
            saveAllAlerts(context, list)
        }
        FirestoreSyncManager.pushAllowanceAlert(alert)
        showPaidNotification(context, alert)
    }

    fun removePendingAlert(context: Context, key: String) {
        if (!RoleAccessController.isAdminSession(context)) return
        synchronized(alertLock) {
            val list = loadAllAlerts(context).filterNot { it.key == key }
            saveAllAlerts(context, list)
            removeNotifiedKeys(context, setOf(key))
        }
        FirestoreSyncManager.deleteAllowanceAlerts(setOf(key))
        val notificationId = 2000 + (key.hashCode() and 0x7FFF)
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun getAllPendingAlerts(context: Context): List<PaidAllowanceAlert> {
        synchronized(alertLock) {
            return loadAllAlerts(context)
        }
    }

    fun replacePendingAlertsFromCloud(context: Context, cloudAlerts: List<PaidAllowanceAlert>): Boolean {
        synchronized(alertLock) {
            val existing = loadAllAlerts(context).sortedBy { it.key }
            val sortedCloud = cloudAlerts.sortedBy { it.key }
            val activeTokens = cloudAlerts.map { alertToken(it.key, it.timestamp) }.toSet()
            val activeKeys = cloudAlerts.map { it.key }.toSet()
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prevNotified = prefs.getStringSet(KEY_NOTIFIED_ALERT_KEYS, emptySet()).orEmpty()
            val pruned = prevNotified.filter { entry ->
                entry in activeTokens || entry in activeKeys
            }.toSet()
            if (pruned.size != prevNotified.size) {
                prefs.edit { putStringSet(KEY_NOTIFIED_ALERT_KEYS, pruned) }
            }
            if (existing == sortedCloud) return false
            saveAllAlerts(context, cloudAlerts)
            return true
        }
    }

    fun getPendingAlertsForEmployee(context: Context, employeeName: String): List<PaidAllowanceAlert> {
        val cleanEmp = employeeName.trim()
        if (cleanEmp.isBlank()) return emptyList()
        synchronized(alertLock) {
            return loadAllAlerts(context).filter { alert ->
                EmployeeNameMapper.matchesSamePerson(alert.employeeName, cleanEmp)
            }
        }
    }

    fun notifyActiveEmployeeForPendingAlerts(context: Context) {
        val appContext = context.applicationContext
        RoleAccessController.sanitizeSession(appContext)
        if (!RoleAccessController.isEmployeeSession(appContext)) return
        val empId = RoleAccessController.currentEmployeeId(appContext) ?: return
        val empName = StaffRepository(appContext).getStaffMembers()
            .find { it.id == empId && it.isActive }
            ?.fullName
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return
        val alerts = getPendingAlertsForEmployee(appContext, empName)
        if (alerts.isNotEmpty()) {
            notifyUnnotifiedAlertsForEmployee(appContext, alerts)
        }
    }

    fun notifyUnnotifiedAlertsForEmployee(context: Context, alerts: List<PaidAllowanceAlert>) {
        if (alerts.isEmpty()) return
        val appContext = context.applicationContext
        synchronized(alertLock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val notified = prefs.getStringSet(KEY_NOTIFIED_ALERT_KEYS, emptySet()).orEmpty().toMutableSet()
            var added = false
            alerts.forEach { alert ->
                val token = alertToken(alert.key, alert.timestamp)
                val alreadyNotified = token in notified || alert.key in notified
                if (!alreadyNotified && showPaidNotification(appContext, alert)) {
                    notified.add(token)
                    added = true
                }
            }
            if (added) {
                prefs.edit { putStringSet(KEY_NOTIFIED_ALERT_KEYS, notified) }
            }
        }
    }

    fun markAlertsSeen(context: Context, keys: Set<String>) {
        if (keys.isEmpty()) return
        val appContext = context.applicationContext
        val allowedKeys: Set<String>
        synchronized(alertLock) {
            val allAlerts = loadAllAlerts(appContext)
            allowedKeys = if (RoleAccessController.isAdminSession(appContext)) {
                keys
            } else {
                val empId = RoleAccessController.currentEmployeeId(appContext) ?: return
                val empName = StaffRepository(appContext).getStaffMembers()
                    .find { it.id == empId && it.isActive }
                    ?.fullName
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: return
                allAlerts
                    .filter { it.key in keys && EmployeeNameMapper.matchesSamePerson(it.employeeName, empName) }
                    .map { it.key }
                    .toSet()
            }
            if (allowedKeys.isEmpty()) return
            val remaining = allAlerts.filterNot { it.key in allowedKeys }
            saveAllAlerts(appContext, remaining)
            removeNotifiedKeys(appContext, allowedKeys)
        }
        allowedKeys.forEach { key ->
            val notificationId = 2000 + (key.hashCode() and 0x7FFF)
            NotificationManagerCompat.from(appContext).cancel(notificationId)
        }
        FirestoreSyncManager.deleteAllowanceAlerts(allowedKeys)
    }

    private fun removeNotifiedKeys(context: Context, keysToRemove: Set<String>) {
        if (keysToRemove.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_NOTIFIED_ALERT_KEYS, emptySet()).orEmpty()
        val updated = current.filterNot { entry ->
            entry in keysToRemove || keysToRemove.any { key -> entry.startsWith("$key|") }
        }.toSet()
        if (updated.size != current.size) {
            prefs.edit { putStringSet(KEY_NOTIFIED_ALERT_KEYS, updated) }
        }
    }

    @SuppressLint("MissingPermission")
    fun showPaidNotification(context: Context, alert: PaidAllowanceAlert): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        ensureChannel(appContext)

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ALLOWANCE_TAB, true)
        }
        val notificationId = 2000 + (alert.key.hashCode() and 0x7FFF)
        val contentIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayEmpName = EmployeeNameMapper.toEnglishDisplayName(alert.employeeName)
        val body = "$displayEmpName यांचा ${alert.monthTitle} चा ${alert.title} (₹${alert.amount}) Paid झाला आहे (${alert.paidDate})."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_allowance)
            .setContentTitle("भत्ता जमा झाला (Paid)")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(appContext).notify(notificationId, notification)
        return true
    }

    private fun loadAllAlerts(context: Context): List<PaidAllowanceAlert> {
        val raw = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PENDING_ALERTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<PaidAllowanceAlert>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    PaidAllowanceAlert(
                        key = obj.optString("key"),
                        employeeName = obj.optString("employeeName"),
                        title = obj.optString("title"),
                        monthTitle = obj.optString("monthTitle"),
                        amount = obj.optInt("amount", 0),
                        paidDate = obj.optString("paidDate"),
                        timestamp = obj.optLong("timestamp", 0L)
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAllAlerts(context: Context, alerts: List<PaidAllowanceAlert>) {
        val arr = JSONArray()
        alerts.forEach { alert ->
            val obj = JSONObject()
            obj.put("key", alert.key)
            obj.put("employeeName", alert.employeeName)
            obj.put("title", alert.title)
            obj.put("monthTitle", alert.monthTitle)
            obj.put("amount", alert.amount)
            obj.put("paidDate", alert.paidDate)
            obj.put("timestamp", alert.timestamp)
            arr.put(obj)
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_PENDING_ALERTS, arr.toString())
        }
    }
}

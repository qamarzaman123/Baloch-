package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesManager
import com.example.engine.ActionExecutor
import com.example.engine.AutomationCoordinator
import com.example.engine.VoiceCommandParser
import com.example.model.ListeningState
import com.example.model.VoiceCommand
import java.util.Locale

class VoiceListeningService : Service(), RecognitionListener, TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private lateinit var prefs: PreferencesManager

    private var serviceRunning = false
    private var activeCommandMode = false
    private var activeModeExpiresAt = 0L
    private var isCurrentlyListening = false

    private val restartRunnable = Runnable {
        if (serviceRunning) {
            checkActiveModeExpiry()
            startSpeechCycle()
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = PreferencesManager(this)
        createNotificationChannel()
        try {
            textToSpeech = TextToSpeech(this, this)
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            updateTtsLocale()
        }
    }

    private fun updateTtsLocale() {
        val locale = when (prefs.selectedLanguage.code) {
            "ur-PK" -> Locale.forLanguageTag("ur-PK")
            else -> Locale.forLanguageTag("en-IN")
        }
        try {
            val result = textToSpeech?.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                textToSpeech?.setLanguage(Locale.US)
            }
        } catch (_: Exception) {
            // Ignore TTS locale failures on devices lacking voice packs
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                stopAll()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_UPDATE_LANGUAGE -> {
                updateTtsLocale()
                if (serviceRunning) {
                    scheduleRestart(150L)
                }
                return START_STICKY
            }

            ACTION_TRIGGER_ACTIVE -> {
                if (!hasMicPermission()) {
                    AutomationCoordinator.recordActionResult(
                        spokenText = "",
                        actionText = "Microphone permission allow karein",
                        category = "Permission",
                        success = false
                    )
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureForeground()
                serviceRunning = true
                enterActiveCommandMode(speakPrompt = false)
                scheduleRestart(80L)
                return START_STICKY
            }

            else -> {
                if (!hasMicPermission()) {
                    AutomationCoordinator.updateListeningState(ListeningState.IDLE)
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureForeground()
                serviceRunning = true
                if (!activeCommandMode) {
                    AutomationCoordinator.updateListeningState(ListeningState.STANDBY_WAKE_WORD)
                }
                updateNotification()
                scheduleRestart(120L)
                return START_STICKY
            }
        }
    }

    private fun ensureForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    private fun initSpeechRecognizerIfNeeded() {
        if (speechRecognizer != null) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            AutomationCoordinator.recordActionResult(
                spokenText = "",
                actionText = "Is phone par Speech Recognition available nahi hai",
                category = "System",
                success = false
            )
            return
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(this@VoiceListeningService)
        }
    }

    private fun startSpeechCycle() {
        if (!serviceRunning || !hasMicPermission()) return
        mainHandler.removeCallbacks(restartRunnable)

        try {
            initSpeechRecognizerIfNeeded()
            val recognizer = speechRecognizer ?: return
            if (isCurrentlyListening) {
                try {
                    recognizer.cancel()
                } catch (_: Exception) {
                }
            }

            val langCode = prefs.selectedLanguage.code
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            }

            AutomationCoordinator.updateListeningState(
                if (activeCommandMode) ListeningState.ACTIVE_COMMAND else ListeningState.STANDBY_WAKE_WORD
            )
            isCurrentlyListening = true
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isCurrentlyListening = false
            recreateRecognizer()
            scheduleRestart(800L)
        }
    }

    private fun recreateRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun enterActiveCommandMode(speakPrompt: Boolean) {
        activeCommandMode = true
        activeModeExpiresAt = System.currentTimeMillis() + ACTIVE_MODE_WINDOW_MS
        AutomationCoordinator.updateListeningState(ListeningState.ACTIVE_COMMAND)
        vibratePulse()
        updateNotification()
        if (speakPrompt) {
            speakIfEnabled("Ji Boss, hukam karein")
        }
    }

    private fun exitActiveCommandMode() {
        activeCommandMode = false
        activeModeExpiresAt = 0L
        if (prefs.alwaysListeningEnabled && serviceRunning) {
            AutomationCoordinator.updateListeningState(ListeningState.STANDBY_WAKE_WORD)
            updateNotification()
        } else {
            stopAll()
            stopSelf()
        }
    }

    private fun checkActiveModeExpiry() {
        if (activeCommandMode && System.currentTimeMillis() > activeModeExpiresAt) {
            exitActiveCommandMode()
        }
    }

    private fun handleRecognizedText(matches: List<String>) {
        if (matches.isEmpty()) {
            scheduleRestart(250L)
            return
        }
        val best = matches.first().trim()
        if (best.isBlank()) {
            scheduleRestart(250L)
            return
        }

        val wakeDetected = matches.any { VoiceCommandParser.containsWakeWord(it) }

        if (!activeCommandMode) {
            if (wakeDetected) {
                val matchedWakeText = matches.firstOrNull { VoiceCommandParser.containsWakeWord(it) } ?: best
                val command = VoiceCommandParser.parse(matchedWakeText, stripWakePrefix = true)
                AutomationCoordinator.updateTranscript(matchedWakeText)
                if (command is VoiceCommand.WakeWord) {
                    enterActiveCommandMode(speakPrompt = true)
                    AutomationCoordinator.recordActionResult(
                        spokenText = matchedWakeText,
                        actionText = "Active ho gaya! Ab apni command bolein.",
                        category = "Wake",
                        success = true
                    )
                    scheduleRestart(750L)
                } else {
                    executeAndRespond(matchedWakeText, command)
                }
            } else {
                // Ignore unrelated chatter while waiting for "Hello Boss"
                scheduleRestart(200L)
            }
            return
        }

        // Active command mode: parse best matching hypothesis
        val parsed = matches
            .map { it to VoiceCommandParser.parse(it, stripWakePrefix = true) }
            .firstOrNull { it.second !is VoiceCommand.Unknown }
            ?: (best to VoiceCommandParser.parse(best, stripWakePrefix = true))

        if (parsed.second is VoiceCommand.WakeWord) {
            activeModeExpiresAt = System.currentTimeMillis() + ACTIVE_MODE_WINDOW_MS
            AutomationCoordinator.updateTranscript(parsed.first)
            speakIfEnabled("Ji Boss")
            scheduleRestart(500L)
            return
        }

        executeAndRespond(parsed.first, parsed.second)
    }

    private fun executeAndRespond(spokenText: String, command: VoiceCommand) {
        AutomationCoordinator.updateListeningState(ListeningState.PROCESSING)
        vibratePulse()
        val result = ActionExecutor.execute(this, command)
        AutomationCoordinator.recordActionResult(
            spokenText = spokenText,
            actionText = result.summary,
            category = result.category,
            success = result.success
        )
        if (result.success) {
            speakIfEnabled(
                when (command) {
                    is VoiceCommand.OpenApp -> "${command.appName} khol raha hun"
                    is VoiceCommand.PhoneCall -> "${command.contactName} ko call laga raha hun"
                    is VoiceCommand.WhatsAppCall -> "${command.contactName} ko WhatsApp call laga raha hun"
                    is VoiceCommand.WhatsAppMessage -> "${command.contactName} ko message bhej raha hun"
                    else -> "Ho gaya Boss"
                }
            )
        } else {
            speakIfEnabled("Maaf kijiye Boss, samajh nahi aaya")
        }

        activeCommandMode = false
        activeModeExpiresAt = 0L

        if (prefs.alwaysListeningEnabled && serviceRunning) {
            updateNotification()
            scheduleRestart(1400L)
        } else {
            mainHandler.postDelayed({
                stopAll()
                stopSelf()
            }, 900L)
        }
    }

    private fun speakIfEnabled(phrase: String) {
        if (!prefs.ttsEnabled || !ttsReady) return
        try {
            textToSpeech?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "vb_${System.currentTimeMillis()}")
        } catch (_: Exception) {
        }
    }

    private fun vibratePulse() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(45L)
            }
        } catch (_: Exception) {
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        if (serviceRunning) {
            mainHandler.postDelayed(restartRunnable, delayMs)
        }
    }

    private fun stopAll() {
        serviceRunning = false
        activeCommandMode = false
        isCurrentlyListening = false
        mainHandler.removeCallbacks(restartRunnable)
        recreateRecognizer()
        AutomationCoordinator.updateListeningState(ListeningState.IDLE)
    }

    override fun onDestroy() {
        stopAll()
        try {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        }
        textToSpeech = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ---- RecognitionListener ----

    override fun onReadyForSpeech(params: Bundle?) {
        isCurrentlyListening = true
    }

    override fun onBeginningOfSpeech() {}

    override fun onRmsChanged(rmsdB: Float) {
        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        AutomationCoordinator.updateRmsLevel(normalized)
    }

    override fun onBufferReceived(buffer: ByteArray?) {}

    override fun onEndOfSpeech() {
        isCurrentlyListening = false
        AutomationCoordinator.updateRmsLevel(0f)
    }

    override fun onError(error: Int) {
        isCurrentlyListening = false
        AutomationCoordinator.updateRmsLevel(0f)
        if (!serviceRunning) return

        checkActiveModeExpiry()
        val delayMs = when (error) {
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 250L
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 900L
            SpeechRecognizer.ERROR_AUDIO -> {
                recreateRecognizer()
                1000L
            }
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                AutomationCoordinator.recordActionResult(
                    spokenText = "",
                    actionText = "Microphone permission darkaar hai",
                    category = "Permission",
                    success = false
                )
                stopAll()
                stopSelf()
                return
            }
            else -> {
                recreateRecognizer()
                1200L
            }
        }
        scheduleRestart(delayMs)
    }

    override fun onResults(results: Bundle?) {
        isCurrentlyListening = false
        AutomationCoordinator.updateRmsLevel(0f)
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        handleRecognizedText(matches)
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val partial = partialResults
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            .orEmpty()
        if (partial.isBlank()) return

        if (activeCommandMode) {
            AutomationCoordinator.updateTranscript(partial)
        } else if (VoiceCommandParser.containsWakeWord(partial)) {
            AutomationCoordinator.updateTranscript(partial)
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {}

    // ---- Notifications ----

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java)
            ?.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val listenIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, VoiceListeningService::class.java).setAction(ACTION_TRIGGER_ACTIVE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, VoiceListeningService::class.java).setAction(ACTION_STOP_SERVICE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (activeCommandMode) {
            getString(R.string.notification_title_active)
        } else {
            getString(R.string.notification_title_standby)
        }
        val text = if (activeCommandMode) {
            getString(R.string.notification_text_active)
        } else {
            getString(R.string.notification_text_standby)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.notification_action_listen), listenIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "voice_boss_listening"
        private const val NOTIFICATION_ID = 4401
        private const val ACTIVE_MODE_WINDOW_MS = 10_000L

        const val ACTION_START_STANDBY = "com.example.action.START_STANDBY"
        const val ACTION_TRIGGER_ACTIVE = "com.example.action.TRIGGER_ACTIVE"
        const val ACTION_STOP_SERVICE = "com.example.action.STOP_SERVICE"
        const val ACTION_UPDATE_LANGUAGE = "com.example.action.UPDATE_LANGUAGE"

        fun startStandby(context: Context) {
            val intent = Intent(context, VoiceListeningService::class.java).setAction(ACTION_START_STANDBY)
            ContextCompat.startForegroundService(context, intent)
        }

        fun triggerActiveListening(context: Context) {
            val intent = Intent(context, VoiceListeningService::class.java).setAction(ACTION_TRIGGER_ACTIVE)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, VoiceListeningService::class.java).setAction(ACTION_STOP_SERVICE)
            context.startService(intent)
        }

        fun notifyLanguageChanged(context: Context) {
            val intent = Intent(context, VoiceListeningService::class.java).setAction(ACTION_UPDATE_LANGUAGE)
            context.startService(intent)
        }
    }
}

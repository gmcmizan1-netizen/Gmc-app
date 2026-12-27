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
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FeuDatabase
import com.example.data.FeuRepository
import com.example.system.FeuCommandEngine
import com.example.system.FeuDeviceController
import com.example.voice.FeuTtsManager
import com.example.voice.FeuVoiceRecognizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FeuVoiceService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var repository: FeuRepository
    private lateinit var deviceController: FeuDeviceController
    private lateinit var commandEngine: FeuCommandEngine
    private lateinit var ttsManager: FeuTtsManager
    private lateinit var voiceRecognizer: FeuVoiceRecognizer

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return
        }

        repository = FeuRepository(FeuDatabase.getInstance(this).feuDao())
        deviceController = FeuDeviceController(this)
        commandEngine = FeuCommandEngine(deviceController)
        ttsManager = FeuTtsManager(this)

        voiceRecognizer = FeuVoiceRecognizer(
            context = this,
            onTranscript = { text, _ -> handleTranscript(text) },
            onWakeDetected = {
                FeuOverlayService.notifyBubble(this, "জি বস! বলুন, শুনছি...")
                ttsManager.speak("জি বস, বলুন!", forceSpeak = true)
            },
            onErrorMessage = { /* stay quiet in background loop */ }
        )

        startForegroundNotification()
        FeuEventBus.setVoiceServiceRunning(true)
        voiceRecognizer.startWakeWordLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun handleTranscript(text: String) {
        scope.launch {
            val customCommands = repository.getEnabledCommands()
            val result = commandEngine.executeOffline(
                rawInput = text,
                customCommands = customCommands,
                deferAppLaunch = false
            )
            if (result.handled) {
                repository.addLog(
                    userInput = text,
                    assistantReply = result.replyBn,
                    source = result.source,
                    actionLabel = result.actionLabel
                )
                FeuOverlayService.notifyBubble(
                    this@FeuVoiceService,
                    result.replyBn,
                    enterApp = result.launchedPackage != null
                )
                ttsManager.speak(result.replyBn, forceSpeak = false)
                FeuEventBus.emitCommandEvent(
                    FeuServiceEvent(
                        userInput = text,
                        replyBn = result.replyBn,
                        source = result.source,
                        actionLabel = result.actionLabel
                    )
                )
            } else {
                // Keep background loop fully offline-safe
                val reply = "বস, এই কথাটা অনলাইনে অ্যাপ খুলে বললে দারুণ উত্তর দেবো!"
                FeuOverlayService.notifyBubble(this@FeuVoiceService, reply)
                ttsManager.speak(reply, forceSpeak = false)
            }
        }
    }

    private fun startForegroundNotification() {
        val channelId = "feu_voice_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.voice_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            20,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            21,
            Intent(this, FeuVoiceService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.voice_notification_title))
            .setContentText(getString(R.string.voice_notification_text))
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::voiceRecognizer.isInitialized) voiceRecognizer.stopAll()
        if (::ttsManager.isInitialized) ttsManager.shutdown()
        scope.cancel()
        FeuEventBus.setVoiceServiceRunning(false)
    }

    companion object {
        private const val NOTIFICATION_ID = 7002
        const val ACTION_STOP = "com.example.action.STOP_VOICE"

        fun start(context: Context) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) return
            val intent = Intent(context, FeuVoiceService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FeuVoiceService::class.java))
        }
    }
}

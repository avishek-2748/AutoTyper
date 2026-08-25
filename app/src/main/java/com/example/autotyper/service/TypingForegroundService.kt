package com.example.autotyper.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.autotyper.MainActivity
import com.example.autotyper.engine.TypingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class TypingForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "typing_channel"
        const val NOTIF_ID = 42
        const val ACTION_PAUSE = "com.example.autotyper.PAUSE"
        const val ACTION_RESUME = "com.example.autotyper.RESUME"
        const val ACTION_STOP = "com.example.autotyper.STOP"
        const val ACTION_START_TYPING = "com.example.autotyper.START_TYPING"
    }

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_TYPING -> {
                startForeground(NOTIF_ID, buildNotification("Preparing...", isPlaying = false))
                startTyping()
            }
            ACTION_PAUSE -> {
                TypingEngine.pauseTyping()
                updateNotification(isPaused = true)
            }
            ACTION_RESUME -> {
                startTyping()
                updateNotification(isPaused = false)
            }
            ACTION_STOP -> {
                TypingEngine.stopTyping()
                stopSelf()
            }
            else -> {
                startForeground(NOTIF_ID, buildNotification("Ready", isPlaying = false))
            }
        }
        return START_STICKY
    }

    private fun startTyping() {
        serviceScope.launch {
            // Give user time to switch apps and focus a text field
            for (i in 3 downTo 1) {
                val notifManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                notifManager.notify(NOTIF_ID, buildNotification("Starting in $i seconds... Switch app!", isPlaying = true))
                kotlinx.coroutines.delay(1000)
            }
            
            updateNotification(isPaused = false)

            TypingEngine.startTyping()
            // When done, update notification
            if (!TypingEngine.isPlaying.value) {
                val progress = TypingEngine.progress.value
                if (progress >= 1f) {
                    updateNotification(isDone = true)
                }
            }
        }

        // Launch a coroutine to keep notification progress updated
        serviceScope.launch {
            TypingEngine.progress.collect { prog ->
                if (TypingEngine.isPlaying.value) {
                    val notifManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    notifManager.notify(NOTIF_ID, buildNotification(
                        text = "${(prog * 100).toInt()}% typed",
                        isPlaying = true
                    ))
                }
            }
        }
    }

    private fun updateNotification(isPaused: Boolean = false, isDone: Boolean = false, textOverride: String? = null) {
        val notifManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val text = textOverride ?: when {
            isDone -> "✅ Typing complete!"
            isPaused -> "⏸ Paused at ${(TypingEngine.progress.value * 100).toInt()}%"
            else -> "▶ Typing... ${(TypingEngine.progress.value * 100).toInt()}%"
        }
        notifManager.notify(NOTIF_ID, buildNotification(text, isPlaying = !isPaused && !isDone))

        if (isDone) {
            serviceScope.launch {
                kotlinx.coroutines.delay(3000)
                stopSelf()
            }
        }
    }

    private fun buildNotification(text: String, isPlaying: Boolean) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Auto Typer")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0,
                    Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .apply {
                if (isPlaying) {
                    addAction(
                        android.R.drawable.ic_media_pause, "Pause",
                        actionIntent(ACTION_PAUSE)
                    )
                } else {
                    addAction(
                        android.R.drawable.ic_media_play, "Resume",
                        actionIntent(ACTION_RESUME)
                    )
                }
                addAction(
                    android.R.drawable.ic_delete, "Stop",
                    actionIntent(ACTION_STOP)
                )
            }
            .build()

    private fun actionIntent(action: String): PendingIntent {
        val intent = Intent(this, TypingForegroundService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this, action.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Auto Typer Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls for the Auto Typer typing session"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        TypingEngine.stopTyping()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

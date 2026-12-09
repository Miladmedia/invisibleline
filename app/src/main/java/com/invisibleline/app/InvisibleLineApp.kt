package com.invisibleline.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.invisibleline.app.data.local.AppDatabase
import com.invisibleline.app.data.network.MqttSignalingClient
import com.invisibleline.app.data.network.WebRtcP2PManager
import com.invisibleline.app.data.preferences.UserPreferencesRepository
import com.invisibleline.app.domain.crypto.E2EECryptoManager
import com.invisibleline.app.haptic.HapticPulseEngine
import com.invisibleline.app.worker.WindowScheduler

class InvisibleLineApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var preferences: UserPreferencesRepository
        private set
    lateinit var cryptoManager: E2EECryptoManager
        private set
    lateinit var hapticEngine: HapticPulseEngine
        private set
    lateinit var mqttClient: MqttSignalingClient
        private set
    lateinit var webRtcManager: WebRtcP2PManager
        private set
    lateinit var windowScheduler: WindowScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        database = AppDatabase.getInstance(this)
        preferences = UserPreferencesRepository(this)
        cryptoManager = E2EECryptoManager()
        hapticEngine = HapticPulseEngine(this)
        mqttClient = MqttSignalingClient(this, preferences, cryptoManager)
        webRtcManager = WebRtcP2PManager(this, mqttClient, cryptoManager)
        windowScheduler = WindowScheduler(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val windowChannel = NotificationChannel(
                CHANNEL_TIME_WINDOW,
                getString(R.string.channel_window_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "اعلان باز شدن دریچه زمانی خط نامرئی"
            }

            val capsuleChannel = NotificationChannel(
                CHANNEL_CAPSULE,
                getString(R.string.channel_capsule_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "اعلان باز شدن کپسول زمان شبانه"
            }

            val pulseChannel = NotificationChannel(
                CHANNEL_PULSE,
                getString(R.string.channel_pulse_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "به‌روزرسانی رادار وضعیت جوی و پالس لمسی"
            }

            manager.createNotificationChannels(listOf(windowChannel, capsuleChannel, pulseChannel))
        }
    }

    companion object {
        const val CHANNEL_TIME_WINDOW = "invisible_line_window"
        const val CHANNEL_CAPSULE = "invisible_line_capsule"
        const val CHANNEL_PULSE = "invisible_line_pulse"
    }
}

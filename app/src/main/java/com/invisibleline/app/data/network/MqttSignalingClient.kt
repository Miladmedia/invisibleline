package com.invisibleline.app.data.network

import android.content.Context
import com.invisibleline.app.data.local.AppDatabase
import com.invisibleline.app.data.local.CapsuleItemEntity
import com.invisibleline.app.data.media.MediaCompressor
import com.invisibleline.app.data.preferences.UserPreferencesRepository
import com.invisibleline.app.domain.crypto.E2EECryptoManager
import com.invisibleline.app.domain.model.CapsuleContentType
import com.invisibleline.app.domain.model.P2PPacket
import com.invisibleline.app.haptic.HapticPulseEngine
import com.invisibleline.app.widget.MoodRadarWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

/**
 * لایه سیگنالینگ و انتقال سبک MQTT با رمزنگاری E2EE.
 * این لایه هم به عنوان سیگنالینگ WebRTC و هم به عنوان کانال مستقل (بدون نیاز به فایربیس) عمل می‌کند.
 */
class MqttSignalingClient(
    private val context: Context,
    private val preferences: UserPreferencesRepository,
    private val cryptoManager: E2EECryptoManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private var client: MqttClient? = null

    private val _webrtcSignals = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val webrtcSignals: SharedFlow<String> = _webrtcSignals

    fun connectIfPaired() {
        scope.launch {
            val settings = preferences.settingsFlow.first()
            val roomId = settings.roomId ?: return@launch
            val peerId = settings.localPeerId ?: return@launch
            val secret = settings.sharedSecret ?: return@launch

            if (client?.isConnected == true) return@launch

            runCatching {
                val mqttClient = MqttClient(PUBLIC_BROKER_URL, "il_$peerId", MemoryPersistence())
                val options = MqttConnectOptions().apply {
                    isAutomaticReconnect = true
                    isCleanSession = false
                    keepAliveInterval = 45
                }
                mqttClient.setCallback(object : MqttCallback {
                    override fun connectionLost(cause: Throwable?) {}
                    override fun deliveryComplete(token: IMqttDeliveryToken?) {}
                    override fun messageArrived(topic: String?, message: MqttMessage?) {
                        val payload = message?.payload ?: return
                        if (topic?.endsWith("/$peerId") == true) return
                        handleIncomingEncryptedPayload(payload, secret, topic ?: "")
                    }
                })
                mqttClient.connect(options)
                mqttClient.subscribe("invisibleline/$roomId/data/#", 1)
                mqttClient.subscribe("invisibleline/$roomId/webrtc/#", 1)
                client = mqttClient
            }
        }
    }

    fun sendPacket(packet: P2PPacket) {
        scope.launch {
            val settings = preferences.settingsFlow.first()
            val roomId = settings.roomId ?: return@launch
            val peerId = settings.localPeerId ?: return@launch
            val secret = settings.sharedSecret ?: return@launch

            if (client?.isConnected != true) {
                connectIfPaired()
            }

            val rawJson = json.encodeToString(packet).toByteArray(Charsets.UTF_8)
            val encrypted = cryptoManager.encrypt(rawJson, secret)

            runCatching {
                val message = MqttMessage(encrypted).apply { qos = 1 }
                client?.publish("invisibleline/$roomId/data/$peerId", message)
            }
        }
    }

    fun sendWebRtcSignal(signalJson: String) {
        scope.launch {
            val settings = preferences.settingsFlow.first()
            val roomId = settings.roomId ?: return@launch
            val peerId = settings.localPeerId ?: return@launch
            val secret = settings.sharedSecret ?: return@launch

            val encrypted = cryptoManager.encrypt(signalJson.toByteArray(Charsets.UTF_8), secret)
            runCatching {
                client?.publish("invisibleline/$roomId/webrtc/$peerId", MqttMessage(encrypted))
            }
        }
    }

    private fun handleIncomingEncryptedPayload(payload: ByteArray, secret: String, topic: String) {
        scope.launch {
            runCatching {
                val decrypted = cryptoManager.decrypt(payload, secret).toString(Charsets.UTF_8)
                if (topic.contains("/webrtc/")) {
                    _webrtcSignals.emit(decrypted)
                    return@launch
                }

                val packet = json.decodeFromString<P2PPacket>(decrypted)
                val settings = preferences.settingsFlow.first()

                when (packet) {
                    is P2PPacket.MoodUpdate -> {
                        preferences.updatePartnerMood(
                            id = packet.moodId,
                            title = packet.title,
                            subtitle = packet.subtitle,
                            accentHex = packet.accentHex
                        )
                        MoodRadarWidget.updateAllWidgets(context)
                    }

                    is P2PPacket.HapticSignal -> {
                        HapticPulseEngine(context).triggerRaw(
                            timings = packet.timings.toLongArray(),
                            amplitudes = packet.amplitudes.toIntArray(),
                            bypassSilent = settings.bypassSilentForHaptic
                        )
                    }

                    is P2PPacket.CapsuleDrop -> {
                        val localPath = packet.mediaBase64?.let {
                            MediaCompressor.savePrivateWebPFromBase64(context, it)
                        }
                        val type = runCatching { CapsuleContentType.valueOf(packet.type) }
                            .getOrDefault(CapsuleContentType.EMOJI_WORD)
                        AppDatabase.getInstance(context).capsuleDao().insert(
                            CapsuleItemEntity(
                                id = packet.id,
                                type = type,
                                textContent = packet.textContent,
                                localFilePath = localPath,
                                isFromPartner = true,
                                createdAtMillis = packet.createdAtMillis,
                                isUnlocked = false
                            )
                        )
                    }

                    is P2PPacket.GoldenCardSpend -> {
                        AppDatabase.getInstance(context).capsuleDao().insert(
                            CapsuleItemEntity(
                                id = "gc_${System.currentTimeMillis()}",
                                type = CapsuleContentType.GOLDEN_CARD,
                                textContent = "کارت طلایی خرج شد: ${packet.cardTitle} — ${packet.senderNote}",
                                localFilePath = null,
                                isFromPartner = true,
                                createdAtMillis = System.currentTimeMillis(),
                                isUnlocked = true
                            )
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val PUBLIC_BROKER_URL = "tcp://broker.hivemq.com:1883"
    }
}

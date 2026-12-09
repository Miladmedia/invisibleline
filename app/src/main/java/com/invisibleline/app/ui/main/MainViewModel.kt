package com.invisibleline.app.ui.main

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.invisibleline.app.InvisibleLineApp
import com.invisibleline.app.data.local.CapsuleItemEntity
import com.invisibleline.app.data.local.CustomMoodEntity
import com.invisibleline.app.data.local.GoldenCardEntity
import com.invisibleline.app.data.media.MediaCompressor
import com.invisibleline.app.data.preferences.UserSettings
import com.invisibleline.app.domain.model.CapsuleContentType
import com.invisibleline.app.domain.model.HapticPattern
import com.invisibleline.app.domain.model.MoodWeather
import com.invisibleline.app.domain.model.P2PPacket
import com.invisibleline.app.domain.model.PairingPayload
import com.invisibleline.app.domain.model.PromptTone
import com.invisibleline.app.domain.model.QuietHours
import com.invisibleline.app.domain.model.TransportMode
import com.invisibleline.app.domain.model.WindowDuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val customMoods: List<MoodWeather> = emptyList(),
    val capsuleItems: List<CapsuleItemEntity> = emptyList(),
    val goldenCards: List<GoldenCardEntity> = emptyList(),
    val currentPrompt: String = "بدون مرتب کردن محیط، همین الان از روبه‌روت عکس بگیر!"
) {
    val allMoods: List<MoodWeather>
        get() = MoodWeather.DEFAULTS + customMoods

    val isPaired: Boolean
        get() = !settings.roomId.isNullOrBlank() && !settings.sharedSecret.isNullOrBlank()
}

sealed interface MainIntent {
    data class SelectMyMood(val mood: MoodWeather) : MainIntent
    data class AddCustomMood(val title: String, val subtitle: String, val accentHex: Long) : MainIntent
    data class SendHapticPulse(val pattern: HapticPattern) : MainIntent
    data class SendQuickEmojiOrWord(val text: String) : MainIntent
    data class SendInstantPhoto(val bitmap: Bitmap) : MainIntent
    data class SpendGoldenCard(val card: GoldenCardEntity, val note: String) : MainIntent
    data class AddGoldenCard(val title: String, val description: String, val quota: Int) : MainIntent
    data class SaveTimeWindowConfig(val count: Int, val duration: WindowDuration, val quietHours: QuietHours) : MainIntent
    data class SaveCapsuleConfig(val hour: Int, val minute: Int, val autoDelete24h: Boolean) : MainIntent
    data class SavePromptAndHapticConfig(
        val tone: PromptTone,
        val maxVoiceSec: Int,
        val bypassSilent: Boolean,
        val transportMode: TransportMode
    ) : MainIntent
    data object GenerateNewPairingQr : MainIntent
    data class CompletePairingFromQr(val rawQrJson: String) : MainIntent
    data object UnlockCapsuleNowForDemo : MainIntent
    data object OpenTimeWindowNow : MainIntent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as InvisibleLineApp
    private val prefs = app.preferences
    private val db = app.database
    private val json = Json { ignoreUnknownKeys = true }

    private val _pairingQrString = MutableStateFlow<String?>(null)
    val pairingQrString: StateFlow<String?> = _pairingQrString

    val uiState: StateFlow<MainUiState> = combine(
        prefs.settingsFlow,
        db.customMoodDao().observeAll(),
        db.capsuleDao().observeAll(),
        db.goldenCardDao().observeAll()
    ) { settings, customMoods, capsule, cards ->
        MainUiState(
            settings = settings,
            customMoods = customMoods.map {
                MoodWeather(it.id, it.title, it.subtitle, it.iconName, it.accentHex, isCustom = true)
            },
            capsuleItems = capsule,
            goldenCards = cards,
            currentPrompt = pickPromptForTone(settings.promptTone)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    init {
        app.mqttClient.connectIfPaired()
        app.windowScheduler.scheduleDailyWorkers()
    }

    fun onIntent(intent: MainIntent) {
        viewModelScope.launch {
            when (intent) {
                is MainIntent.SelectMyMood -> {
                    app.mqttClient.sendPacket(
                        P2PPacket.MoodUpdate(
                            moodId = intent.mood.id,
                            title = intent.mood.title,
                            subtitle = intent.mood.subtitle,
                            accentHex = intent.mood.accentHex
                        )
                    )
                }

                is MainIntent.AddCustomMood -> {
                    db.customMoodDao().insert(
                        CustomMoodEntity(
                            id = "custom_${UUID.randomUUID()}",
                            title = intent.title,
                            subtitle = intent.subtitle,
                            iconName = "auto_awesome",
                            accentHex = intent.accentHex
                        )
                    )
                }

                is MainIntent.SendHapticPulse -> {
                    app.mqttClient.sendPacket(
                        P2PPacket.HapticSignal(
                            patternId = intent.pattern.id,
                            timings = intent.pattern.timings.toList(),
                            amplitudes = intent.pattern.amplitudes.toList()
                        )
                    )
                    app.hapticEngine.triggerRaw(longArrayOf(0, 45), intArrayOf(0, 150), true)
                }

                is MainIntent.SendQuickEmojiOrWord -> {
                    val id = UUID.randomUUID().toString()
                    val now = System.currentTimeMillis()
                    db.capsuleDao().insert(
                        CapsuleItemEntity(
                            id = id,
                            type = CapsuleContentType.EMOJI_WORD,
                            textContent = intent.text,
                            localFilePath = null,
                            isFromPartner = false,
                            createdAtMillis = now,
                            isUnlocked = false
                        )
                    )
                    app.mqttClient.sendPacket(
                        P2PPacket.CapsuleDrop(
                            id = id,
                            type = CapsuleContentType.EMOJI_WORD.name,
                            textContent = intent.text,
                            mediaBase64 = null,
                            createdAtMillis = now
                        )
                    )
                }

                is MainIntent.SendInstantPhoto -> {
                    val id = UUID.randomUUID().toString()
                    val now = System.currentTimeMillis()
                    val base64Webp = MediaCompressor.compressToBase64WebP(intent.bitmap)
                    val localPath = MediaCompressor.savePrivateWebPFromBase64(app, base64Webp)

                    db.capsuleDao().insert(
                        CapsuleItemEntity(
                            id = id,
                            type = CapsuleContentType.PHOTO_WEBP,
                            textContent = "عکس فوری دریچه",
                            localFilePath = localPath,
                            isFromPartner = false,
                            createdAtMillis = now,
                            isUnlocked = false
                        )
                    )
                    app.mqttClient.sendPacket(
                        P2PPacket.CapsuleDrop(
                            id = id,
                            type = CapsuleContentType.PHOTO_WEBP.name,
                            textContent = "عکس فوری دریچه",
                            mediaBase64 = base64Webp,
                            createdAtMillis = now
                        )
                    )
                }

                is MainIntent.SpendGoldenCard -> {
                    val updated = db.goldenCardDao().spendCard(intent.card.id)
                    if (updated > 0) {
                        app.mqttClient.sendPacket(
                            P2PPacket.GoldenCardSpend(
                                cardTitle = intent.card.title,
                                senderNote = intent.note
                            )
                        )
                    }
                }

                is MainIntent.AddGoldenCard -> {
                    db.goldenCardDao().insert(
                        GoldenCardEntity(
                            id = UUID.randomUUID().toString(),
                            title = intent.title,
                            description = intent.description,
                            remainingQuota = intent.quota,
                            maxQuota = intent.quota,
                            resetPeriod = "WEEKLY"
                        )
                    )
                }

                is MainIntent.SaveTimeWindowConfig -> {
                    prefs.updateTimeWindowConfig(intent.count, intent.duration, intent.quietHours)
                }

                is MainIntent.SaveCapsuleConfig -> {
                    prefs.updateCapsuleConfig(intent.hour, intent.minute, intent.autoDelete24h)
                    app.windowScheduler.scheduleExactNightlyCapsule(intent.hour, intent.minute)
                }

                is MainIntent.SavePromptAndHapticConfig -> {
                    prefs.updatePromptAndHapticConfig(
                        intent.tone,
                        intent.maxVoiceSec,
                        intent.bypassSilent,
                        intent.transportMode
                    )
                }

                MainIntent.GenerateNewPairingQr -> {
                    val roomId = UUID.randomUUID().toString().take(12)
                    val secret = app.cryptoManager.generateSharedSecretBase64()
                    val localPeerId = UUID.randomUUID().toString().take(8)
                    prefs.savePairing(roomId, secret, localPeerId)
                    app.mqttClient.connectIfPaired()

                    val payload = PairingPayload(roomId, secret, localPeerId)
                    _pairingQrString.value = json.encodeToString(payload)
                }

                is MainIntent.CompletePairingFromQr -> {
                    runCatching {
                        val payload = json.decodeFromString<PairingPayload>(intent.rawQrJson)
                        val myPeerId = UUID.randomUUID().toString().take(8)
                        prefs.savePairing(payload.roomId, payload.sharedSecretBase64, myPeerId)
                        app.mqttClient.connectIfPaired()
                    }
                }

                MainIntent.UnlockCapsuleNowForDemo -> {
                    db.capsuleDao().unlockAllPending()
                }

                MainIntent.OpenTimeWindowNow -> {
                    val durationMs = uiState.value.settings.windowDuration.minutes
                        .let { if (it > 0) it * 60_000L else 30 * 60_000L }
                    prefs.setActiveWindowExpiresAt(System.currentTimeMillis() + durationMs)
                }
            }
        }
    }

    private fun pickPromptForTone(tone: PromptTone): String = when (tone) {
        PromptTone.ROMANTIC -> "در ۳ ثانیه، حسی که الان به همسرت داری رو با یک ایموجی یا کلمه بگو."
        PromptTone.PLAYFUL -> "بدون مرتب کردن محیط، همین الان از روبه‌روت عکس بگیر!"
        PromptTone.MIXED -> "ویس کوتاه ۵ ثانیه‌ای یا یک عکس فوری: الان دلت چی می‌خواد؟"
    }
}

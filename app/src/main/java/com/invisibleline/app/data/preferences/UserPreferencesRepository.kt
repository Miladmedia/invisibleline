package com.invisibleline.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.invisibleline.app.domain.model.PromptTone
import com.invisibleline.app.domain.model.QuietHours
import com.invisibleline.app.domain.model.TransportMode
import com.invisibleline.app.domain.model.WindowDuration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "invisible_line_prefs")

data class UserSettings(
    val windowsPerDay: Int = 3, // -1 means unlimited
    val windowDuration: WindowDuration = WindowDuration.FIVE_MINUTES,
    val quietHours: QuietHours = QuietHours(),
    val capsuleUnlockHour: Int = 22,
    val capsuleUnlockMinute: Int = 0,
    val autoDeleteArchive24h: Boolean = true,
    val promptTone: PromptTone = PromptTone.MIXED,
    val maxVoiceSeconds: Int = 10,
    val bypassSilentForHaptic: Boolean = false,
    val transportMode: TransportMode = TransportMode.MQTT_ONLY,
    val roomId: String? = null,
    val sharedSecret: String? = null,
    val localPeerId: String? = null,
    val partnerMoodId: String = "sunny_breeze",
    val partnerMoodTitle: String = "آفتابی با نسیم ملایم",
    val partnerMoodSubtitle: String = "سرحال و در دسترس",
    val partnerMoodAccent: Long = 0xFFFFD166,
    val activeWindowExpiresAtMillis: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val WINDOWS_PER_DAY = intPreferencesKey("windows_per_day")
        val WINDOW_DURATION = stringPreferencesKey("window_duration")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
        val QUIET_START_H = intPreferencesKey("quiet_start_h")
        val QUIET_END_H = intPreferencesKey("quiet_end_h")
        val CAPSULE_HOUR = intPreferencesKey("capsule_hour")
        val CAPSULE_MINUTE = intPreferencesKey("capsule_minute")
        val AUTO_DELETE_24H = booleanPreferencesKey("auto_delete_24h")
        val PROMPT_TONE = stringPreferencesKey("prompt_tone")
        val MAX_VOICE_SEC = intPreferencesKey("max_voice_sec")
        val BYPASS_SILENT = booleanPreferencesKey("bypass_silent")
        val TRANSPORT_MODE = stringPreferencesKey("transport_mode")
        val ROOM_ID = stringPreferencesKey("room_id")
        val SHARED_SECRET = stringPreferencesKey("shared_secret")
        val LOCAL_PEER_ID = stringPreferencesKey("local_peer_id")
        val PARTNER_MOOD_ID = stringPreferencesKey("partner_mood_id")
        val PARTNER_MOOD_TITLE = stringPreferencesKey("partner_mood_title")
        val PARTNER_MOOD_SUBTITLE = stringPreferencesKey("partner_mood_subtitle")
        val PARTNER_MOOD_ACCENT = longPreferencesKey("partner_mood_accent")
        val ACTIVE_WINDOW_EXPIRES = longPreferencesKey("active_window_expires")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            windowsPerDay = prefs[Keys.WINDOWS_PER_DAY] ?: 3,
            windowDuration = prefs[Keys.WINDOW_DURATION]?.let {
                runCatching { WindowDuration.valueOf(it) }.getOrNull()
            } ?: WindowDuration.FIVE_MINUTES,
            quietHours = QuietHours(
                enabled = prefs[Keys.QUIET_ENABLED] ?: true,
                startHour = prefs[Keys.QUIET_START_H] ?: 23,
                endHour = prefs[Keys.QUIET_END_H] ?: 8
            ),
            capsuleUnlockHour = prefs[Keys.CAPSULE_HOUR] ?: 22,
            capsuleUnlockMinute = prefs[Keys.CAPSULE_MINUTE] ?: 0,
            autoDeleteArchive24h = prefs[Keys.AUTO_DELETE_24H] ?: true,
            promptTone = prefs[Keys.PROMPT_TONE]?.let {
                runCatching { PromptTone.valueOf(it) }.getOrNull()
            } ?: PromptTone.MIXED,
            maxVoiceSeconds = prefs[Keys.MAX_VOICE_SEC] ?: 10,
            bypassSilentForHaptic = prefs[Keys.BYPASS_SILENT] ?: false,
            transportMode = prefs[Keys.TRANSPORT_MODE]?.let {
                runCatching { TransportMode.valueOf(it) }.getOrNull()
            } ?: TransportMode.MQTT_ONLY,
            roomId = prefs[Keys.ROOM_ID],
            sharedSecret = prefs[Keys.SHARED_SECRET],
            localPeerId = prefs[Keys.LOCAL_PEER_ID],
            partnerMoodId = prefs[Keys.PARTNER_MOOD_ID] ?: "sunny_breeze",
            partnerMoodTitle = prefs[Keys.PARTNER_MOOD_TITLE] ?: "آفتابی با نسیم ملایم",
            partnerMoodSubtitle = prefs[Keys.PARTNER_MOOD_SUBTITLE] ?: "سرحال و در دسترس",
            partnerMoodAccent = prefs[Keys.PARTNER_MOOD_ACCENT] ?: 0xFFFFD166,
            activeWindowExpiresAtMillis = prefs[Keys.ACTIVE_WINDOW_EXPIRES] ?: 0L
        )
    }

    suspend fun savePairing(roomId: String, sharedSecret: String, localPeerId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ROOM_ID] = roomId
            prefs[Keys.SHARED_SECRET] = sharedSecret
            prefs[Keys.LOCAL_PEER_ID] = localPeerId
        }
    }

    suspend fun updatePartnerMood(id: String, title: String, subtitle: String, accentHex: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PARTNER_MOOD_ID] = id
            prefs[Keys.PARTNER_MOOD_TITLE] = title
            prefs[Keys.PARTNER_MOOD_SUBTITLE] = subtitle
            prefs[Keys.PARTNER_MOOD_ACCENT] = accentHex
        }
    }

    suspend fun updateTimeWindowConfig(count: Int, duration: WindowDuration, quietHours: QuietHours) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WINDOWS_PER_DAY] = count
            prefs[Keys.WINDOW_DURATION] = duration.name
            prefs[Keys.QUIET_ENABLED] = quietHours.enabled
            prefs[Keys.QUIET_START_H] = quietHours.startHour
            prefs[Keys.QUIET_END_H] = quietHours.endHour
        }
    }

    suspend fun updateCapsuleConfig(hour: Int, minute: Int, autoDelete24h: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CAPSULE_HOUR] = hour
            prefs[Keys.CAPSULE_MINUTE] = minute
            prefs[Keys.AUTO_DELETE_24H] = autoDelete24h
        }
    }

    suspend fun updatePromptAndHapticConfig(
        tone: PromptTone,
        maxVoiceSec: Int,
        bypassSilent: Boolean,
        transportMode: TransportMode
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROMPT_TONE] = tone.name
            prefs[Keys.MAX_VOICE_SEC] = maxVoiceSec
            prefs[Keys.BYPASS_SILENT] = bypassSilent
            prefs[Keys.TRANSPORT_MODE] = transportMode.name
        }
    }

    suspend fun setActiveWindowExpiresAt(expiresAtMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_WINDOW_EXPIRES] = expiresAtMillis
        }
    }
}

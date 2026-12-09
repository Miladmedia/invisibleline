package com.invisibleline.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class MoodWeather(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconName: String,
    val accentHex: Long,
    val isCustom: Boolean = false
) {
    companion object {
        val DEFAULTS = listOf(
            MoodWeather(
                id = "sunny_breeze",
                title = "آفتابی با نسیم ملایم",
                subtitle = "سرحال و در دسترس",
                iconName = "wb_sunny",
                accentHex = 0xFFFFD166
            ),
            MoodWeather(
                id = "cloudy_thunder",
                title = "ابری با احتمال رعدوبرق",
                subtitle = "شلوغ و کمی عصبی، با احتیاط نزدیک شوید",
                iconName = "thunderstorm",
                accentHex = 0xFFFF6B6B
            ),
            MoodWeather(
                id = "fog_low_fuel",
                title = "مه غلیظ و کمبود سوخت",
                subtitle = "خسته، نیازمند چای یا یک حرف دلگرم‌کننده",
                iconName = "foggy",
                accentHex = 0xFF8ECAE6
            ),
            MoodWeather(
                id = "hunter_mode",
                title = "حالت شکارچی",
                subtitle = "در انتظار دیدار آخر شب",
                iconName = "nights_stay",
                accentHex = 0xFFC77DFF
            )
        )
    }
}

enum class WindowDuration(val minutes: Int, val label: String) {
    TWO_MINUTES(2, "۲ دقیقه"),
    FIVE_MINUTES(5, "۵ دقیقه"),
    FIFTEEN_MINUTES(15, "۱۵ دقیقه"),
    UNLIMITED(-1, "نامحدود")
}

@Serializable
data class QuietHours(
    val enabled: Boolean = true,
    val startHour: Int = 23,
    val startMinute: Int = 0,
    val endHour: Int = 8,
    val endMinute: Int = 0
)

@Serializable
data class HapticPattern(
    val id: String,
    val name: String,
    val timings: LongArray,
    val amplitudes: IntArray
) {
    companion object {
        val HEARTBEAT = HapticPattern(
            id = "heartbeat",
            name = "ضربان قلب آرام",
            timings = longArrayOf(0, 90, 120, 140, 450),
            amplitudes = intArrayOf(0, 180, 0, 230, 0)
        )
        val EXCITED = HapticPattern(
            id = "excited",
            name = "تپش سریع هیجان",
            timings = longArrayOf(0, 60, 60, 60, 60, 60, 60, 150),
            amplitudes = intArrayOf(0, 255, 0, 255, 0, 255, 0, 255)
        )
        val MORSE_LOVE = HapticPattern(
            id = "morse_love",
            name = "کد مورس کوتاه (دوستت دارم)",
            timings = longArrayOf(0, 80, 80, 220, 80, 80, 180, 220, 80, 220),
            amplitudes = intArrayOf(0, 200, 0, 220, 0, 200, 0, 240, 0, 240)
        )
    }
}

enum class PromptTone(val label: String) {
    ROMANTIC("عاشقانه"),
    PLAYFUL("طنز و کل‌کل"),
    MIXED("ترکیبی")
}

enum class CapsuleContentType {
    PHOTO_WEBP,
    VOICE_AAC,
    EMOJI_WORD,
    GOLDEN_CARD
}

@Serializable
data class PairingPayload(
    val roomId: String,
    val sharedSecretBase64: String,
    val peerId: String
)

enum class TransportMode(val label: String) {
    WEBRTC_AND_MQTT("WebRTC P2P + سیگنالینگ ابری"),
    MQTT_ONLY("MQTT رمزنگاری‌شده مستقل (بدون فایربیس)")
}

@Serializable
sealed class P2PPacket {
    @Serializable
    data class MoodUpdate(val moodId: String, val title: String, val subtitle: String, val accentHex: Long) : P2PPacket()

    @Serializable
    data class HapticSignal(val patternId: String, val timings: List<Long>, val amplitudes: List<Int>) : P2PPacket()

    @Serializable
    data class CapsuleDrop(
        val id: String,
        val type: String,
        val textContent: String?,
        val mediaBase64: String?,
        val createdAtMillis: Long
    ) : P2PPacket()

    @Serializable
    data class GoldenCardSpend(val cardTitle: String, val senderNote: String) : P2PPacket()
}

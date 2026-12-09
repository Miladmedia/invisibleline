package com.invisibleline.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.invisibleline.app.domain.model.PromptTone
import com.invisibleline.app.domain.model.TransportMode
import com.invisibleline.app.domain.model.WindowDuration
import com.invisibleline.app.ui.main.MainIntent
import com.invisibleline.app.ui.main.MainUiState
import com.invisibleline.app.ui.theme.glassCard

@Composable
fun SettingsScreen(
    state: MainUiState,
    onIntent: (MainIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var windowCount by remember(state.settings.windowsPerDay) {
        mutableIntStateOf(state.settings.windowsPerDay.coerceIn(1, 10))
    }
    var quietEnabled by remember(state.settings.quietHours.enabled) {
        mutableStateOf(state.settings.quietHours.enabled)
    }
    var capsuleHour by remember(state.settings.capsuleUnlockHour) {
        mutableIntStateOf(state.settings.capsuleUnlockHour)
    }
    var autoDelete24h by remember(state.settings.autoDeleteArchive24h) {
        mutableStateOf(state.settings.autoDeleteArchive24h)
    }
    var bypassSilent by remember(state.settings.bypassSilentForHaptic) {
        mutableStateOf(state.settings.bypassSilentForHaptic)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "تنظیمات خط نامرئی",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("تعداد دریچه‌ها در روز: $windowCount بار", fontWeight = FontWeight.SemiBold)
            Slider(
                value = windowCount.toFloat(),
                onValueChange = { windowCount = it.toInt() },
                valueRange = 1f..10f,
                steps = 8
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ساعات سکوت شبانه (۲۳ تا ۸ صبح)")
                Switch(checked = quietEnabled, onCheckedChange = { quietEnabled = it })
            }
            Button(
                onClick = {
                    onIntent(
                        MainIntent.SaveTimeWindowConfig(
                            count = windowCount,
                            duration = WindowDuration.FIVE_MINUTES,
                            quietHours = state.settings.quietHours.copy(enabled = quietEnabled)
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("ذخیره تنظیمات دریچه")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ساعت باز شدن کپسول شبانه: $capsuleHour:00", fontWeight = FontWeight.SemiBold)
            Slider(
                value = capsuleHour.toFloat(),
                onValueChange = { capsuleHour = it.toInt() },
                valueRange = 18f..23f,
                steps = 4
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("حذف خودکار آرشیو بعد از ۲۴ ساعت")
                Switch(checked = autoDelete24h, onCheckedChange = { autoDelete24h = it })
            }
            Button(
                onClick = { onIntent(MainIntent.SaveCapsuleConfig(capsuleHour, 0, autoDelete24h)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("ذخیره تنظیمات کپسول")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("اجرای پالس لمسی حتی در حالت سایلنت")
                Switch(checked = bypassSilent, onCheckedChange = { bypassSilent = it })
            }
            Button(
                onClick = {
                    onIntent(
                        MainIntent.SavePromptAndHapticConfig(
                            tone = PromptTone.MIXED,
                            maxVoiceSec = 10,
                            bypassSilent = bypassSilent,
                            transportMode = TransportMode.WEBRTC_AND_MQTT
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("ذخیره تنظیمات پالس و شبکه P2P")
            }
        }
    }
}

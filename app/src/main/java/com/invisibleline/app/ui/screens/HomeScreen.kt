package com.invisibleline.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.invisibleline.app.domain.model.HapticPattern
import com.invisibleline.app.ui.main.MainIntent
import com.invisibleline.app.ui.main.MainUiState
import com.invisibleline.app.ui.theme.CyanAccent
import com.invisibleline.app.ui.theme.WarmGold
import com.invisibleline.app.ui.theme.glassCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: MainUiState,
    onIntent: (MainIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val isWindowOpen = state.settings.activeWindowExpiresAtMillis > System.currentTimeMillis()
    var quickWord by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            onIntent(MainIntent.SendInstantPhoto(bitmap))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isWindowOpen) "دریچه زمانی باز است ✨" else "در انتظار دریچه بعدی...",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isWindowOpen) CyanAccent else Color.LightGray,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onIntent(MainIntent.OpenTimeWindowNow) }) {
                    Text("باز کردن دستی")
                }
            }
            Text(
                text = "تنظیم فعلی: ${if (state.settings.windowsPerDay < 0) "نامحدود" else "${state.settings.windowsPerDay} بار در روز"} • مدت ${state.settings.windowDuration.label}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(18.dp)
        ) {
            Text(
                text = "رادار وضعیت جوی همسر",
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.settings.partnerMoodTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = Color(state.settings.partnerMoodAccent),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = state.settings.partnerMoodSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE2E8F0)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "وضعیت الان تو چطوره؟",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.allMoods.forEach { mood ->
                    Box(
                        modifier = Modifier
                            .background(Color(mood.accentHex).copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .clickable { onIntent(MainIntent.SelectMyMood(mood)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = mood.title,
                            color = Color(mood.accentHex),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ارسال پالس لمسی مخفی",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(HapticPattern.HEARTBEAT, HapticPattern.EXCITED, HapticPattern.MORSE_LOVE).forEach { pattern ->
                    Button(
                        onClick = { onIntent(MainIntent.SendHapticPulse(pattern)) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x3364DFDF)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(pattern.name.split(" ").first(), color = CyanAccent)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "تله عاطفی این لحظه",
                style = MaterialTheme.typography.labelMedium,
                color = WarmGold
            )
            Text(
                text = state.currentPrompt,
                style = MaterialTheme.typography.bodyLarge
            )
            OutlinedTextField(
                value = quickWord,
                onValueChange = { quickWord = it },
                placeholder = { Text("یک کلمه یا ایموجی برای کپسول امشب...") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (quickWord.isNotBlank()) {
                            onIntent(MainIntent.SendQuickEmojiOrWord(quickWord))
                            quickWord = ""
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ارسال به کپسول")
                }
                Button(
                    onClick = { cameraLauncher.launch(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFD166)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("عکس فوری WebP", color = WarmGold)
                }
            }
        }
    }
}

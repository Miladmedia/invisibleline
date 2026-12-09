package com.invisibleline.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.invisibleline.app.ui.main.MainIntent
import com.invisibleline.app.ui.main.MainUiState
import com.invisibleline.app.ui.theme.WarmGold
import com.invisibleline.app.ui.theme.glassCard

@Composable
fun GoldenCardsScreen(
    state: MainUiState,
    onIntent: (MainIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var newTitle by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "کارت‌های طلایی",
            style = MaterialTheme.typography.headlineSmall,
            color = WarmGold,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                placeholder = { Text("متن کارت جدید...") },
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newTitle.isNotBlank()) {
                        onIntent(MainIntent.AddGoldenCard(newTitle, "کارت اختصاصی زوجین", 1))
                        newTitle = ""
                    }
                }
            ) {
                Text("افزودن")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.goldenCards, key = { it.id }) { card ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(card.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(card.description, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        Text(
                            text = "سهمیه باقیمانده: ${card.remainingQuota} از ${card.maxQuota}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmGold
                        )
                    }
                    Button(
                        enabled = card.remainingQuota > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFD166)),
                        onClick = { onIntent(MainIntent.SpendGoldenCard(card, "الان خرج شد!")) }
                    ) {
                        Text("خرج کردن", color = WarmGold)
                    }
                }
            }
        }
    }
}

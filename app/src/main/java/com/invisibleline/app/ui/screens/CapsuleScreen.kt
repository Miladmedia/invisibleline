package com.invisibleline.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.invisibleline.app.data.media.MediaCompressor
import com.invisibleline.app.ui.main.MainIntent
import com.invisibleline.app.ui.main.MainUiState
import com.invisibleline.app.ui.theme.CyanAccent
import com.invisibleline.app.ui.theme.WarmGold
import com.invisibleline.app.ui.theme.glassCard

@Composable
fun CapsuleScreen(
    state: MainUiState,
    onIntent: (MainIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val lockedCount = state.capsuleItems.count { !it.isUnlocked }
    val unlockedItems = state.capsuleItems.filter { it.isUnlocked }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "کپسول زمان شبانه",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ساعت باز شدن: ${state.settings.capsuleUnlockHour}:00 • $lockedCount محتوای معلق",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmGold
                )
            }
            if (lockedCount > 0) {
                TextButton(onClick = { onIntent(MainIntent.UnlockCapsuleNowForDemo) }) {
                    Text("باز کردن الان")
                }
            }
        }

        if (unlockedItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "هنوز کپسول امشب باز نشده یا موردی ثبت نشده است.",
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(unlockedItems, key = { it.id }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = if (item.isFromPartner) "از طرف همسرت" else "از طرف تو",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        item.textContent?.let {
                            Text(text = it, style = MaterialTheme.typography.bodyLarge)
                        }
                        item.localFilePath?.let { path ->
                            val bitmap = remember(path) { MediaCompressor.decodePrivateImage(path) }
                            if (bitmap != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "عکس کپسول",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

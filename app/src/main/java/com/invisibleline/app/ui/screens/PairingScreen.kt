package com.invisibleline.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.invisibleline.app.ui.main.MainIntent
import com.invisibleline.app.ui.theme.CyanAccent
import com.invisibleline.app.ui.theme.glassCard

@Composable
fun PairingScreen(
    isPaired: Boolean,
    roomId: String?,
    qrString: String?,
    onIntent: (MainIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var pastedQrJson by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard()
                .padding(18.dp)
        ) {
            Text(
                text = if (isPaired) "متصل به خط اختصاصی ✅" else "هنوز جفت‌سازی انجام نشده",
                style = MaterialTheme.typography.titleMedium,
                color = if (isPaired) CyanAccent else Color.LightGray,
                fontWeight = FontWeight.Bold
            )
            if (!roomId.isNullOrBlank()) {
                Text("شناسه اتاق رمزنگاری‌شده: $roomId", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }

        Button(
            onClick = { onIntent(MainIntent.GenerateNewPairingQr) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ساخت کد QR و کلید رمزنگاری جدید")
        }

        qrString?.let { data ->
            val qrBitmap = remember(data) { generateQrBitmap(data) }
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = "QR Pairing",
                modifier = Modifier.size(210.dp)
            )
            Text(
                text = "این کد را با گوشی همسرت اسکن کن تا کلید AES-256 منتقل شود.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = pastedQrJson,
            onValueChange = { pastedQrJson = it },
            label = { Text("یا کد جفت‌سازی گوشی اول را اینجا وارد کن") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                if (pastedQrJson.isNotBlank()) {
                    onIntent(MainIntent.CompletePairingFromQr(pastedQrJson))
                    pastedQrJson = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("اتصال با کد جفت‌سازی")
        }
    }
}

private fun generateQrBitmap(content: String, size: Int = 512): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bitmap
}

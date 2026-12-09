package com.invisibleline.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.invisibleline.app.InvisibleLineApp
import com.invisibleline.app.data.preferences.UserPreferencesRepository
import com.invisibleline.app.domain.model.HapticPattern
import com.invisibleline.app.domain.model.P2PPacket
import kotlinx.coroutines.flow.first

class MoodRadarWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = UserPreferencesRepository(context).settingsFlow.first()

        provideContent {
            MoodRadarWidgetContent(
                title = settings.partnerMoodTitle,
                subtitle = settings.partnerMoodSubtitle,
                accentColor = Color(settings.partnerMoodAccent)
            )
        }
    }

    @Composable
    private fun MoodRadarWidgetContent(
        title: String,
        subtitle: String,
        accentColor: Color
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xCC12141A))
                .cornerRadius(24.dp)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "رادار وضعیت همسر",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF94A3B8)),
                        fontSize = 11.sp
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = title,
                style = TextStyle(
                    color = ColorProvider(accentColor),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = subtitle,
                style = TextStyle(
                    color = ColorProvider(Color(0xFFE2E8F0)),
                    fontSize = 12.sp
                )
            )
            Spacer(modifier = GlanceModifier.height(10.dp))
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(Color(0x3364DFDF))
                    .cornerRadius(14.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clickable(actionRunCallback<SendPulseWidgetAction>()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ارسال پالس لمسی ⚡",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF64DFDF)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }

    companion object {
        suspend fun updateAllWidgets(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(MoodRadarWidget::class.java)
            ids.forEach { glanceId ->
                MoodRadarWidget().update(context, glanceId)
            }
        }
    }
}

class SendPulseWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as InvisibleLineApp
        val pattern = HapticPattern.HEARTBEAT
        app.mqttClient.sendPacket(
            P2PPacket.HapticSignal(
                patternId = pattern.id,
                timings = pattern.timings.toList(),
                amplitudes = pattern.amplitudes.toList()
            )
        )
        app.hapticEngine.triggerRaw(longArrayOf(0, 40), intArrayOf(0, 140), bypassSilent = true)
    }
}

class MoodRadarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoodRadarWidget()
}

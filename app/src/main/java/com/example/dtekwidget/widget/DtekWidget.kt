package com.example.dtekwidget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.dtekwidget.sync.ScheduleResponse
import com.example.dtekwidget.sync.SyncWorker
import kotlinx.serialization.json.Json

class DtekWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("dtek_cache", Context.MODE_PRIVATE)
        val raw = prefs.getString("schedule_json", null)
        val schedule = raw?.let {
            runCatching { Json { ignoreUnknownKeys = true }.decodeFromString<ScheduleResponse>(it) }.getOrNull()
        }

        provideContent {
            WidgetContent(context, schedule)
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(DtekWidget::class.java)
            ids.forEach { DtekWidget().update(context, it) }
        }
    }
}

@Composable
private fun WidgetContent(context: Context, schedule: ScheduleResponse?) {
    val slots = schedule?.slots ?: emptyList()
    val header = if (schedule != null) "ДТЕК • Черга ${schedule.queue}" else "ДТЕК • Очікування даних"
    val sub = schedule?.updated_at?.takeLast(8) ?: "натисніть для sync"

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xCC111827)))
            .padding(12.dp)
            .clickable {
                WorkManager.getInstance(context)
                    .enqueue(OneTimeWorkRequestBuilder<SyncWorker>().build())
            }
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = header, style = TextStyle(color = ColorProvider(Color.White)))
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(text = sub, style = TextStyle(color = ColorProvider(Color(0xFF9CA3AF))))
        }
        Spacer(modifier = GlanceModifier.height(10.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val count = if (slots.isNotEmpty()) slots.size else 48
            for (i in 0 until count) {
                val isOff = slots.getOrNull(i)?.state == "off"
                val color = if (isOff) Color(0xFFEF4444) else Color(0xFF22C55E)
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .background(ColorProvider(color))
                ) {}
                if (i < count - 1) Spacer(modifier = GlanceModifier.width(1.dp))
            }
        }
    }
}

class DtekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DtekWidget()
}

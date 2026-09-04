package com.bukojo.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.bukojo.MainActivity
import com.bukojo.data.BukojoDb
import java.time.LocalDate

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

// Today's open tasks at a glance. Any tap opens the app — a widget can't take
// text input, so "quick add" means one tap to the input row.
// Colors are HARDCODED below on purpose: Glance widgets can't read MaterialTheme.
// Keep these hexes in sync with ui/theme/Color.kt by hand (Paper / Ink / InkMuted / Terracotta).
class TodayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val tasks = BukojoDb.get(context).entries().openTasksOn(LocalDate.now().toEpochDay())

        val open = actionStartActivity(Intent(context, MainActivity::class.java))
        provideContent {
            val ink = ColorProvider(Color(0xFF3D3630))
            val muted = ColorProvider(Color(0xFF8A7D6F))
            val terracotta = ColorProvider(Color(0xFFC2724F)) // sync w/ Color.kt Terracotta
            Column(
                GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFFF5EFE6))
                    .padding(14.dp)
                    .clickable(open),
            ) {
                Row(GlanceModifier.fillMaxWidth()) {
                    Text(
                        "Today",
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ink),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Text(
                        "＋",
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, color = terracotta),
                        modifier = GlanceModifier.clickable(open),
                    )
                }
                if (tasks.isEmpty()) {
                    Text(
                        "No open tasks",
                        style = TextStyle(fontSize = 14.sp, color = muted),
                        modifier = GlanceModifier.padding(top = 6.dp),
                    )
                }
                tasks.take(6).forEach { task ->
                    Text(
                        "${task.signifier?.plus(" ") ?: ""}• ${task.text}",
                        style = TextStyle(fontSize = 14.sp, color = ink),
                        maxLines = 1,
                        modifier = GlanceModifier.padding(vertical = 2.dp),
                    )
                }
                if (tasks.size > 6) {
                    Text("+${tasks.size - 6} more", style = TextStyle(fontSize = 12.sp, color = muted))
                }
            }
        }
    }
}

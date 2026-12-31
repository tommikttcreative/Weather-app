package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import com.example.AetherApplication
import com.example.MainActivity
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.WeatherSnapshot
import kotlinx.coroutines.flow.first

private val WidgetBg = Color(0xFF0A1120)
private val WidgetPrimary = Color(0xFFF3F6FC)
private val WidgetSecondary = Color(0xFF9EB0CC)
private val WidgetAccent = Color(0xFF38BDF8)

private suspend fun readCachedSnapshot(context: Context): WeatherSnapshot? = runCatching {
    val app = context.applicationContext as? AetherApplication ?: return@runCatching null
    val settings = runCatching { app.container.settingsDataStore.settingsFlow.first() }.getOrNull()
    val preferredKey = settings?.selectedLocationKey ?: "auto"
    app.container.weatherRepository.getCached(preferredKey)
        ?: app.container.weatherRepository.getMostRecent()
}.getOrNull()

private fun formatIntTemp(tempC: Double): String =
    if (tempC.isFinite()) "${tempC.toInt()}°" else "--°"

class AetherSmallWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = readCachedSnapshot(context)
        provideContent {
            WidgetSmallContent(snapshot)
        }
    }
}

class AetherMediumWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = readCachedSnapshot(context)
        provideContent {
            WidgetMediumContent(snapshot)
        }
    }
}

class AetherLargeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = readCachedSnapshot(context)
        provideContent {
            WidgetLargeContent(snapshot)
        }
    }
}

@Composable
private fun WidgetSmallContent(snapshot: WeatherSnapshot?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBg)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = snapshot?.locationName ?: "AETHER",
            style = TextStyle(color = ColorProvider(WidgetSecondary), fontSize = 12.sp, fontWeight = FontWeight.Medium),
            maxLines = 1
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = snapshot?.let { WeatherFormatter.formatTemperature(it.current.temperatureC, com.example.domain.model.TemperatureUnit.CELSIUS) } ?: "--°",
            style = TextStyle(color = ColorProvider(WidgetPrimary), fontSize = 36.sp, fontWeight = FontWeight.Bold)
        )
        Text(
            text = snapshot?.current?.condition?.labelCs ?: "Otevři aplikaci",
            style = TextStyle(color = ColorProvider(WidgetAccent), fontSize = 12.sp),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetMediumContent(snapshot: WeatherSnapshot?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBg)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = snapshot?.locationName ?: "AETHER Weather",
                    style = TextStyle(color = ColorProvider(WidgetSecondary), fontSize = 12.sp),
                    maxLines = 1
                )
                Text(
                    text = snapshot?.current?.condition?.labelCs ?: "Data z lokální cache",
                    style = TextStyle(color = ColorProvider(WidgetAccent), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
            }
            Text(
                text = snapshot?.let { formatIntTemp(it.current.temperatureC) } ?: "--°",
                style = TextStyle(color = ColorProvider(WidgetPrimary), fontSize = 32.sp, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            snapshot?.hourly?.take(4)?.forEach { hour ->
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = WeatherFormatter.formatIsoHour(hour.timeIso, com.example.domain.model.TimeFormat.H24),
                        style = TextStyle(color = ColorProvider(WidgetSecondary), fontSize = 11.sp)
                    )
                    Text(
                        text = formatIntTemp(hour.temperatureC),
                        style = TextStyle(color = ColorProvider(WidgetPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetLargeContent(snapshot: WeatherSnapshot?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBg)
            .cornerRadius(24.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(16.dp)
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = snapshot?.locationName ?: "AETHER Weather",
                    style = TextStyle(color = ColorProvider(WidgetPrimary), fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Text(
                    text = snapshot?.let {
                        "${it.current.condition.labelCs} · Pocitově ${formatIntTemp(it.current.feelsLikeC)}"
                    } ?: "Čeká na první synchronizaci",
                    style = TextStyle(color = ColorProvider(WidgetAccent), fontSize = 12.sp),
                    maxLines = 1
                )
            }
            Text(
                text = snapshot?.let { formatIntTemp(it.current.temperatureC) } ?: "--°",
                style = TextStyle(color = ColorProvider(WidgetPrimary), fontSize = 36.sp, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(GlanceModifier.height(10.dp))
        snapshot?.hourly?.take(5)?.forEach { hour ->
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = WeatherFormatter.formatIsoHour(hour.timeIso, com.example.domain.model.TimeFormat.H24),
                    style = TextStyle(color = ColorProvider(WidgetSecondary), fontSize = 12.sp),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "${hour.precipitationProbPercent}%",
                    style = TextStyle(color = ColorProvider(WidgetAccent), fontSize = 12.sp),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = formatIntTemp(hour.temperatureC),
                    style = TextStyle(color = ColorProvider(WidgetPrimary), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

class AetherSmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AetherSmallWidget()
}

class AetherMediumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AetherMediumWidget()
}

class AetherLargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AetherLargeWidget()
}

package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.AppLanguage
import com.example.ui.components.AetherLogoMark
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

@Composable
fun AboutDialog(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val isEn = language == AppLanguage.EN

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(22.dp),
            tintAlpha = 0.14f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_dialog")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AetherLogoMark(iconSize = 24.dp, showWordmark = true)
                    Text(
                        text = "v1.0",
                        style = MaterialTheme.typography.labelLarge,
                        color = AetherCyan
                    )
                }

                Text(
                    text = if (isEn) {
                        "Fast, battery-conscious native Android weather dashboard with liquid-glass UI and local caching."
                    } else {
                        "Rychlá a úsporná nativní Android aplikace pro počasí s offline cache a vlastním liquid-glass rozhraním."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherTextSecondary
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                Text(
                    text = if (isEn) "Data sources & limitations" else "Zdroje dat a omezení",
                    style = MaterialTheme.typography.titleSmall,
                    color = AetherTextPrimary
                )
                Text(
                    text = if (isEn) {
                        "• Forecast, 15-min nowcasting, AQI & geocoding: Open-Meteo.com (CC BY 4.0) & CAMS.\n" +
                            "• Radar reflectivity: public RainViewer API (past ~2 h frames, native resolution max zoom 7; higher map zoom is upscaled for orientation only).\n" +
                            "• Official warnings: ČHMÚ warnings are not integrated in this build; custom rules are evaluated locally via WorkManager.\n" +
                            "• Privacy: No account required, no background location tracking, no ads."
                    } else {
                        "• Předpověď, 15min nowcasting, ovzduší a geokódování: Open-Meteo.com (CC BY 4.0) & CAMS.\n" +
                            "• Srážkový radar: veřejné API RainViewer (poslední ~2 h, nativní rozlišení max. zoom 7; větší přiblížení mapy je pouze orientační).\n" +
                            "• Oficiální výstrahy: Výstrahy ČHMÚ nejsou v této verzi přímo napojeny; vlastní pravidla se vyhodnocují lokálně přes WorkManager.\n" +
                            "• Soukromí: Bez účtu, bez sledování polohy na pozadí a bez reklam."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherTextMuted
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("about_dialog_close")
                    ) {
                        Text(if (isEn) "Close" else "Zavřít")
                    }
                }
            }
        }
    }
}

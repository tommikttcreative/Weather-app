package com.example.data.repository

import com.example.domain.model.OfficialAlertsStatus
import com.example.domain.source.AlertDataSource

/**
 * Transparent placeholder implementation for official government warnings (e.g., ČHMÚ CAP).
 * Does NOT fabricate fake warnings from regular Open-Meteo forecasts.
 */
class OfficialAlertDataSourceUnavailable : AlertDataSource {
    override val providerName: String = "ČHMÚ / Oficiální výstrahy"

    override suspend fun fetchOfficialWarnings(latitude: Double, longitude: Double): OfficialAlertsStatus =
        OfficialAlertsStatus.Unavailable(
            reasonCs = "Oficiální výstrahy ČHMÚ nejsou v této verzi přímo napojeny. Běžná předpověď Open-Meteo nenahrazuje oficiální varování.",
            reasonEn = "Official government warnings (e.g., ČHMÚ) are not connected in this build. Regular Open-Meteo forecasts do not replace official alerts.",
            sourceNote = "chmi.cz"
        )
}

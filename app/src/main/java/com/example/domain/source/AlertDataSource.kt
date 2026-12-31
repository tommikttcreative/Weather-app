package com.example.domain.source

import com.example.domain.model.OfficialAlertsStatus

interface AlertDataSource {
    val providerName: String
    suspend fun fetchOfficialWarnings(latitude: Double, longitude: Double): OfficialAlertsStatus
}

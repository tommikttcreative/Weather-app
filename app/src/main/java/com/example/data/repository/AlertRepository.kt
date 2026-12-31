package com.example.data.repository

import com.example.core.database.AlertDao
import com.example.core.database.AlertHistoryEntity
import com.example.core.database.AlertRuleEntity
import com.example.domain.logic.AlertEngine
import com.example.domain.logic.EvaluatedAlert
import com.example.domain.model.AlertConditionType
import com.example.domain.model.AlertHistoryItem
import com.example.domain.model.AlertNotificationMode
import com.example.domain.model.AlertRule
import com.example.domain.model.OfficialAlertsStatus
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.domain.source.AlertDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AlertRepository(
    private val dao: AlertDao,
    private val officialAlertDataSource: AlertDataSource
) {
    val rulesFlow: Flow<List<AlertRule>> = dao.observeRules().map { list -> list.map { it.toDomain() } }
    val historyFlow: Flow<List<AlertHistoryItem>> = dao.observeHistory().map { list -> list.map { it.toDomain() } }

    suspend fun ensureDefaultRulesIfEmpty() {
        if (dao.ruleCount() > 0) return
        val defaults = listOf(
            AlertRule(
                name = "Déšť nad 60 %",
                conditionType = AlertConditionType.RAIN_PROBABILITY,
                threshold = 60.0,
                locationKey = "all",
                locationName = "Všechny lokality",
                enabled = true,
                notificationMode = AlertNotificationMode.NOTIFICATION
            ),
            AlertRule(
                name = "Nárazy větru nad 50 km/h",
                conditionType = AlertConditionType.WIND_GUSTS,
                threshold = 50.0,
                locationKey = "all",
                locationName = "Všechny lokality",
                enabled = true,
                notificationMode = AlertNotificationMode.NOTIFICATION
            ),
            AlertRule(
                name = "Mráz pod 0 °C",
                conditionType = AlertConditionType.FROST,
                threshold = 0.0,
                locationKey = "all",
                locationName = "Všechny lokality",
                enabled = true,
                notificationMode = AlertNotificationMode.NOTIFICATION
            ),
            AlertRule(
                name = "Vysoký UV index",
                conditionType = AlertConditionType.UV_INDEX,
                threshold = 6.0,
                locationKey = "all",
                locationName = "Všechny lokality",
                enabled = false,
                notificationMode = AlertNotificationMode.SILENT
            )
        )
        defaults.forEach { dao.insertRule(it.toEntity()) }
    }

    suspend fun saveRule(rule: AlertRule): Long = dao.insertRule(rule.toEntity())

    suspend fun deleteRule(id: Long) = dao.deleteRuleById(id)

    suspend fun setRuleEnabled(id: Long, enabled: Boolean) = dao.setRuleEnabled(id, enabled)

    suspend fun pauseRuleForHours(id: Long, hours: Int) {
        val pausedUntil = if (hours <= 0) 0L else System.currentTimeMillis() + hours * 3_600_000L
        dao.setRulePausedUntil(id, pausedUntil)
    }

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun fetchOfficialWarnings(latitude: Double, longitude: Double): OfficialAlertsStatus =
        officialAlertDataSource.fetchOfficialWarnings(latitude, longitude)

    suspend fun evaluateAndPersist(
        snapshot: WeatherSnapshot,
        settings: UserSettings,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<EvaluatedAlert> {
        val activeRules = dao.getEnabledRules().map { it.toDomain() }
        val triggered = AlertEngine.evaluateRules(
            rules = activeRules,
            snapshot = snapshot,
            settings = settings,
            nowEpochMs = nowEpochMs
        )
        for (item in triggered) {
            dao.markRuleTriggered(item.rule.id, nowEpochMs, item.signature)
            dao.insertHistory(item.historyItem.toEntity())
        }
        return triggered
    }

    private fun AlertRuleEntity.toDomain() = AlertRule(
        id = id,
        name = name,
        conditionType = runCatching { AlertConditionType.valueOf(conditionType) }
            .getOrDefault(AlertConditionType.RAIN_PROBABILITY),
        threshold = threshold,
        locationKey = locationKey,
        locationName = locationName,
        startHour = startHour,
        endHour = endHour,
        enabled = enabled,
        pausedUntilEpochMs = pausedUntilEpochMs,
        notificationMode = runCatching { AlertNotificationMode.valueOf(notificationMode) }
            .getOrDefault(AlertNotificationMode.NOTIFICATION),
        respectQuietHours = respectQuietHours,
        cooldownMinutes = cooldownMinutes,
        lastTriggeredEpochMs = lastTriggeredEpochMs,
        lastSignature = lastSignature
    )

    private fun AlertRule.toEntity() = AlertRuleEntity(
        id = id,
        name = name,
        conditionType = conditionType.name,
        threshold = threshold,
        locationKey = locationKey,
        locationName = locationName,
        startHour = startHour,
        endHour = endHour,
        enabled = enabled,
        pausedUntilEpochMs = pausedUntilEpochMs,
        notificationMode = notificationMode.name,
        respectQuietHours = respectQuietHours,
        cooldownMinutes = cooldownMinutes,
        lastTriggeredEpochMs = lastTriggeredEpochMs,
        lastSignature = lastSignature
    )

    private fun AlertHistoryEntity.toDomain() = AlertHistoryItem(
        id = id,
        ruleId = ruleId,
        ruleName = ruleName,
        locationName = locationName,
        title = title,
        message = message,
        triggeredValue = triggeredValue,
        triggeredAtEpochMs = triggeredAtEpochMs,
        deliveredAsNotification = deliveredAsNotification
    )

    private fun AlertHistoryItem.toEntity() = AlertHistoryEntity(
        id = id,
        ruleId = ruleId,
        ruleName = ruleName,
        locationName = locationName,
        title = title,
        message = message,
        triggeredValue = triggeredValue,
        triggeredAtEpochMs = triggeredAtEpochMs,
        deliveredAsNotification = deliveredAsNotification
    )
}

package com.example.domain.model

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

enum class WindUnit(val symbol: String) {
    KMH("km/h"),
    MS("m/s"),
    MPH("mph")
}

enum class PressureUnit(val symbol: String) {
    HPA("hPa"),
    MMHG("mmHg"),
    INHG("inHg")
}

enum class TimeFormat {
    H24,
    H12
}

enum class PowerMode(
    val labelCs: String,
    val labelEn: String,
    val refreshIntervalMinutes: Long,
    val cacheTtlMinutes: Long,
    val radarPrefetchFrames: Int,
    val maxAnimationLevel: AnimationQuality
) {
    BATTERY_SAVER(
        labelCs = "Úspora baterie",
        labelEn = "Battery Saver",
        refreshIntervalMinutes = 180L,
        cacheTtlMinutes = 90L,
        radarPrefetchFrames = 1,
        maxAnimationLevel = AnimationQuality.OFF
    ),
    BALANCED(
        labelCs = "Vyvážený",
        labelEn = "Balanced",
        refreshIntervalMinutes = 60L,
        cacheTtlMinutes = 30L,
        radarPrefetchFrames = 3,
        maxAnimationLevel = AnimationQuality.LOW
    ),
    PERFORMANCE(
        labelCs = "Výkon",
        labelEn = "Performance",
        refreshIntervalMinutes = 30L,
        cacheTtlMinutes = 15L,
        radarPrefetchFrames = 5,
        maxAnimationLevel = AnimationQuality.FULL
    )
}

enum class AnimationQuality(val labelCs: String, val labelEn: String) {
    OFF("Vypnuto", "Off"),
    LOW("Nízká", "Low"),
    FULL("Plná", "Full")
}

enum class AppLanguage(val code: String, val label: String) {
    CS("cs", "Čeština"),
    EN("en", "English")
}

data class UserSettings(
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val pressureUnit: PressureUnit = PressureUnit.HPA,
    val timeFormat: TimeFormat = TimeFormat.H24,
    val powerMode: PowerMode = PowerMode.BALANCED,
    val animationQuality: AnimationQuality = AnimationQuality.FULL,
    val adaptiveTheme: Boolean = true,
    val autoLocationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 7,
    val language: AppLanguage = AppLanguage.CS,
    val locationPermissionExplained: Boolean = false,
    val selectedLocationKey: String = "auto"
) {
    /**
     * Effective animation level respects the stricter of user preference and power mode.
     */
    val effectiveAnimationQuality: AnimationQuality
        get() = when {
            powerMode == PowerMode.BATTERY_SAVER -> AnimationQuality.OFF
            powerMode == PowerMode.BALANCED && animationQuality == AnimationQuality.FULL -> AnimationQuality.LOW
            else -> animationQuality
        }
}

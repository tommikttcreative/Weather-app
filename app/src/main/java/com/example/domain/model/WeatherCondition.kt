package com.example.domain.model

/**
 * WMO Weather interpretation codes mapped to semantic AETHER weather categories.
 */
enum class WeatherCategory {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    THUNDERSTORM
}

data class WeatherCondition(
    val wmoCode: Int,
    val isDay: Boolean,
    val category: WeatherCategory,
    val labelCs: String,
    val labelEn: String
) {
    fun label(language: AppLanguage): String = if (language == AppLanguage.EN) labelEn else labelCs

    companion object {
        fun fromWmoCode(code: Int, isDay: Boolean = true): WeatherCondition {
            val (category, cs, en) = when (code) {
                0 -> Triple(
                    WeatherCategory.CLEAR,
                    if (isDay) "Jasno" else "Jasná noc",
                    if (isDay) "Clear sky" else "Clear night"
                )
                1 -> Triple(
                    WeatherCategory.CLEAR,
                    if (isDay) "Skoro jasno" else "Skoro jasno",
                    "Mainly clear"
                )
                2 -> Triple(WeatherCategory.PARTLY_CLOUDY, "Polojasno", "Partly cloudy")
                3 -> Triple(WeatherCategory.CLOUDY, "Zataženo", "Overcast")
                45 -> Triple(WeatherCategory.FOG, "Mlha", "Fog")
                48 -> Triple(WeatherCategory.FOG, "Namrzající mlha", "Depositing rime fog")
                51 -> Triple(WeatherCategory.DRIZZLE, "Slabé mrholení", "Light drizzle")
                53 -> Triple(WeatherCategory.DRIZZLE, "Mrholení", "Moderate drizzle")
                55 -> Triple(WeatherCategory.DRIZZLE, "Husté mrholení", "Dense drizzle")
                56, 57 -> Triple(WeatherCategory.FREEZING_RAIN, "Namrzající mrholení", "Freezing drizzle")
                61 -> Triple(WeatherCategory.RAIN, "Slabý déšť", "Slight rain")
                63 -> Triple(WeatherCategory.RAIN, "Déšť", "Moderate rain")
                65 -> Triple(WeatherCategory.RAIN, "Silný déšť", "Heavy rain")
                66, 67 -> Triple(WeatherCategory.FREEZING_RAIN, "Namrzající déšť", "Freezing rain")
                71 -> Triple(WeatherCategory.SNOW, "Slabé sněžení", "Slight snow")
                73 -> Triple(WeatherCategory.SNOW, "Sněžení", "Moderate snow")
                75 -> Triple(WeatherCategory.SNOW, "Silné sněžení", "Heavy snow")
                77 -> Triple(WeatherCategory.SNOW, "Sněhová zrna", "Snow grains")
                80 -> Triple(WeatherCategory.RAIN, "Slabé přeháňky", "Slight rain showers")
                81 -> Triple(WeatherCategory.RAIN, "Přeháňky", "Rain showers")
                82 -> Triple(WeatherCategory.RAIN, "Silné přeháňky", "Violent rain showers")
                85 -> Triple(WeatherCategory.SNOW, "Sněhové přeháňky", "Slight snow showers")
                86 -> Triple(WeatherCategory.SNOW, "Silné sněhové přeháňky", "Heavy snow showers")
                95 -> Triple(WeatherCategory.THUNDERSTORM, "Bouřka", "Thunderstorm")
                96, 99 -> Triple(WeatherCategory.THUNDERSTORM, "Bouřka s krupobitím", "Thunderstorm with hail")
                else -> Triple(WeatherCategory.CLOUDY, "Proměnlivo", "Variable")
            }
            return WeatherCondition(code, isDay, category, cs, en)
        }
    }
}

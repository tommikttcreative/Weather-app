# AETHER Weather

Prémiová nativní Android aplikace pro počasí v Kotlinu a Jetpack Compose (Material 3), zaměřená na rychlé spouštění (stale-while-revalidate), čitelný dark-premium design, srozumitelný srážkový radar, vlastní Alert Engine a nízkou spotřebu baterie.

## Architektura

Aplikace využívá MVVM + Clean Architecture s manuálním `AppContainer` dependency injection (konstruktorová injekce bez zbytečné složitosti):

- `domain/model/` — Čisté doménové modely (`WeatherSnapshot`, `HourlyForecast`, `DailyForecast`, `AirQualitySnapshot`, `AlertRule`, `RadarTimeline`, `UserSettings`).
- `domain/source/` — Abstrakce poskytovatelů: `WeatherDataSource`, `RadarDataSource`, `AlertDataSource` (připraveno pro výměnu zdroje bez zásahu do UI).
- `domain/logic/` — Čistá testovatelná logika: `WeatherFormatter`, `AlertEngine`, `LocationChangeDetector`, `RadarAnalyzer`.
- `core/network/` — HTTPS-only `Retrofit` + `OkHttp` klient s diskovou cache pro Open-Meteo Forecast, Air Quality, Geocoding, Model Comparison a RainViewer API.
- `core/database/` — `Room` databáze (`weather_cache`, `saved_locations`, `alert_rules`, `alert_history`).
- `core/preferences/` — `DataStore Preferences` pro trvalé uložení nastavení.
- `core/location/` — Úsporný `FusedLocationProviderClient` (preferuje `lastLocation` a `PRIORITY_BALANCED_POWER_ACCURACY`, bez `ACCESS_BACKGROUND_LOCATION`).
- `data/repository/` — `WeatherRepository` (stale-while-revalidate + sloučení souběžných požadavků), `LocationRepository`, `AlertRepository`.
- `background/` — `WorkManager` (`WeatherSyncWorker` s exponenciálním backoffem a omezeními podle `PowerMode`) a `AlertNotificationHelper`.
- `widget/` — 3 widgety přes `Jetpack Glance` (malý, střední, velký), které čtou výhradně ze sdílené lokální `Room` cache.
- `ui/` — Dark premium theme (`Space Grotesk` + `Inter`), adaptivní `AtmosphericBackground`, Canvas grafy a všech 7 obrazovek (`Home`, `Forecast`, `Radar`, `Details`, `Locations`, `Alerts`, `Settings`).

## API poskytovatelé, licence a omezení

| Služba | Použití | Licence & Omezení |
|---|---|---|
| **Open-Meteo Forecast API** | Aktuální počasí, 48h hodinová, 16denní předpověď, porovnání modelů (ECMWF, ICON, GFS) | CC BY 4.0 (nekomerčně zdarma do 10 000 req/den). Vyžaduje atribuci. |
| **Open-Meteo Air Quality API** | European AQI, PM2.5, PM10, O₃, NO₂, SO₂, pyly | Data Copernicus Atmosphere Monitoring Service (CAMS), CC BY 4.0. |
| **Open-Meteo Geocoding API** | Vyhledávání měst a obcí v češtině/angličtině | CC BY 4.0, bez API klíče. |
| **RainViewer Weather Maps API** | Srážkové radarové dlaždice (schéma Universal Blue `color=2`) | Zdarma pro osobní/vzdělávací použití. Omezení: max zoom `7`, pouze minulé snímky (~2 h v 10min kroku), 100 req/min/IP. Nowcast a satelitní IR byly z veřejného API odstraněny. |
| **Oficiální výstrahy ČHMÚ** | Odděleno přes `AlertDataSource` | V této verzi nenapojeno — běžná předpověď Open-Meteo není vydávána za oficiální výstrahu. |

## Oprávnění Androidu (least-privilege)

- `INTERNET`, `ACCESS_NETWORK_STATE` — stažení předpovědi a radarových snímků přes HTTPS.
- `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` — vyžádáno až po vysvětlení, pouze při používání aplikace (lze přeskočit a města vyhledat ručně).
- `POST_NOTIFICATIONS` (API 33+) — pouze při vytváření vlastního upozornění.
- **Nepožaduje** `ACCESS_BACKGROUND_LOCATION` ani permanentní foreground service.

## Režimy úspory baterie

- **Úspora baterie:** WorkManager interval `180 min`, cache TTL `90 min`, radar prefetch `1` snímek, animace vypnuty.
- **Vyvážený:** WorkManager interval `60 min`, cache TTL `30 min`, radar prefetch `3` snímky, adaptivní animace (`LOW`).
- **Výkon:** WorkManager interval `30 min`, cache TTL `15 min`, radar prefetch `5` snímků, plné animace (`FULL`).

Poznámka: `WorkManager` není systém pro doručení upozornění na přesnou minutu — minimální systémový interval Androidu je 15 minut.

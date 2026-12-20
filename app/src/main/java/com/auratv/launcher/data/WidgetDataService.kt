package com.auratv.launcher.data

import com.auratv.launcher.data.model.FootballWidgetSettings
import com.auratv.launcher.data.model.WeatherWidgetSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class FootballMatch(
    val id: String,
    val leagueCode: String,
    val homeName: String,
    val homeLogo: String,
    val homeScore: String,
    val awayName: String,
    val awayLogo: String,
    val awayScore: String,
    val statusText: String,
    val state: String, // "pre", "in", "post"
    val dateMillis: Long
)

data class DailyForecastItem(
    val dayLabel: String,
    val weatherCode: Int,
    val tempMax: Double,
    val tempMin: Double
)

data class WeatherSnapshot(
    val temperature: Double,
    val apparentTemperature: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val windSpeed: Double,
    val humidity: Int,
    val unitLabel: String,
    val windUnitLabel: String,
    val daily: List<DailyForecastItem> = emptyList()
)

class WidgetDataService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchFootballMatches(settings: FootballWidgetSettings): List<FootballMatch> =
        withContext(Dispatchers.IO) {
            val apiFmt = SimpleDateFormat("yyyyMMdd", Locale.US)

            val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val isoFmtAlt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val displayDateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
            val displayTimeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

            val favoritesLower = settings.favoriteTeams.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

            // Query today + next 5 days in parallel across leagues (~10x faster than sequential)
            val dayQueries = (0..5).map { offset ->
                val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
                apiFmt.format(c.time)
            }

            val allMatches = coroutineScope {
                settings.leagues.flatMap { league ->
                    dayQueries.map { day ->
                        async(Dispatchers.IO) {
                            val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$league/scoreboard?dates=$day"
                            val body = executeGet(url) ?: return@async emptyList<FootballMatch>()
                            val found = mutableListOf<FootballMatch>()
                            runCatching {
                                val root = JSONObject(body)
                                val events = root.optJSONArray("events") ?: return@runCatching
                                for (i in 0 until events.length()) {
                                    val ev = events.getJSONObject(i)
                                    val id = ev.optString("id")
                                    val dateStr = ev.optString("date")
                                    val dateMillis = parseIso(dateStr, isoFmt, isoFmtAlt)
                                    val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: continue
                                    val competitors = comp.optJSONArray("competitors") ?: continue
                                    if (competitors.length() < 2) continue

                                    var homeObj: JSONObject? = null
                                    var awayObj: JSONObject? = null
                                    for (c in 0 until competitors.length()) {
                                        val obj = competitors.getJSONObject(c)
                                        if (obj.optString("homeAway") == "home") homeObj = obj else awayObj = obj
                                    }
                                    if (homeObj == null || awayObj == null) continue

                                    val homeTeam = homeObj.optJSONObject("team") ?: continue
                                    val awayTeam = awayObj.optJSONObject("team") ?: continue
                                    val homeName = homeTeam.optString("shortDisplayName")
                                        .ifBlank { homeTeam.optString("displayName") }
                                    val awayName = awayTeam.optString("shortDisplayName")
                                        .ifBlank { awayTeam.optString("displayName") }
                                    val homeFull = homeTeam.optString("displayName").lowercase()
                                    val awayFull = awayTeam.optString("displayName").lowercase()

                                    if (settings.onlyFavorites && favoritesLower.isNotEmpty()) {
                                        val matchesFav = favoritesLower.any { fav ->
                                            homeFull.contains(fav) || awayFull.contains(fav) ||
                                                homeName.lowercase().contains(fav) || awayName.lowercase().contains(fav)
                                        }
                                        if (!matchesFav) continue
                                    }

                                    val statusObj = comp.optJSONObject("status") ?: ev.optJSONObject("status")
                                    val typeObj = statusObj?.optJSONObject("type")
                                    val state = typeObj?.optString("state").orEmpty()
                                    val statusText = when (state) {
                                        "in" -> statusObj?.optString("displayClock").orEmpty().ifBlank { "LIVE" }
                                        "post" -> "FT"
                                        else -> if (dateMillis > 0L) {
                                            "${displayDateFmt.format(dateMillis)}\n${displayTimeFmt.format(dateMillis)}"
                                        } else {
                                            typeObj?.optString("shortDetail").orEmpty()
                                        }
                                    }

                                    found.add(
                                        FootballMatch(
                                            id = id,
                                            leagueCode = league,
                                            homeName = homeName,
                                            homeLogo = homeTeam.optString("logo"),
                                            homeScore = homeObj.optString("score"),
                                            awayName = awayName,
                                            awayLogo = awayTeam.optString("logo"),
                                            awayScore = awayObj.optString("score"),
                                            statusText = statusText,
                                            state = state,
                                            dateMillis = dateMillis
                                        )
                                    )
                                }
                            }
                            found
                        }
                    }
                }.awaitAll().flatten()
            }

            // Sort: live first, then upcoming soonest, then recent finished
            val sorted = allMatches.distinctBy { it.id }.sortedWith(
                compareBy<FootballMatch> {
                    when (it.state) {
                        "in" -> 0
                        "pre" -> 1
                        else -> 2
                    }
                }.thenBy { if (it.state == "post") -it.dateMillis else it.dateMillis }
            )
            sorted.take(settings.maxMatches.coerceIn(1, 8))
        }

    suspend fun fetchWeather(settings: WeatherWidgetSettings): WeatherSnapshot? =
        withContext(Dispatchers.IO) {
            val tempUnit = if (settings.useFahrenheit) "fahrenheit" else "celsius"
            val windUnit = if (settings.useFahrenheit) "mph" else "kmh"
            val url =
                "https://api.open-meteo.com/v1/forecast?latitude=${settings.latitude}&longitude=${settings.longitude}" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,is_day,wind_speed_10m" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=5" +
                    "&temperature_unit=$tempUnit&wind_speed_unit=$windUnit&timezone=auto"
            val body = executeGet(url) ?: return@withContext null
            runCatching {
                val root = JSONObject(body)
                val current = root.getJSONObject("current")
                val dailyObj = root.optJSONObject("daily")
                val dailyList = mutableListOf<DailyForecastItem>()
                if (dailyObj != null) {
                    val times = dailyObj.optJSONArray("time")
                    val codes = dailyObj.optJSONArray("weather_code")
                    val maxs = dailyObj.optJSONArray("temperature_2m_max")
                    val mins = dailyObj.optJSONArray("temperature_2m_min")
                    val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val outFmt = SimpleDateFormat("EEE", Locale.getDefault())
                    if (times != null) {
                        for (i in 0 until times.length()) {
                            val raw = times.optString(i)
                            val label = if (i == 0) "Today" else runCatching {
                                outFmt.format(inFmt.parse(raw)!!)
                            }.getOrDefault(raw)
                            dailyList.add(
                                DailyForecastItem(
                                    dayLabel = label,
                                    weatherCode = codes?.optInt(i, 0) ?: 0,
                                    tempMax = maxs?.optDouble(i, 0.0) ?: 0.0,
                                    tempMin = mins?.optDouble(i, 0.0) ?: 0.0
                                )
                            )
                        }
                    }
                }
                WeatherSnapshot(
                    temperature = current.optDouble("temperature_2m", 0.0),
                    apparentTemperature = current.optDouble("apparent_temperature", 0.0),
                    weatherCode = current.optInt("weather_code", 0),
                    isDay = current.optInt("is_day", 1) == 1,
                    windSpeed = current.optDouble("wind_speed_10m", 0.0),
                    humidity = current.optInt("relative_humidity_2m", 0),
                    unitLabel = if (settings.useFahrenheit) "°F" else "°C",
                    windUnitLabel = if (settings.useFahrenheit) "mph" else "km/h",
                    daily = dailyList
                )
            }.getOrNull()
        }

    private fun executeGet(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "AuraTVLauncher/1.0")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                res.body?.string()
            }
        }.getOrNull()
    }

    private fun parseIso(raw: String, fmt1: SimpleDateFormat, fmt2: SimpleDateFormat): Long {
        if (raw.isBlank()) return 0L
        return runCatching { fmt1.parse(raw)?.time ?: 0L }
            .recoverCatching { fmt2.parse(raw)?.time ?: 0L }
            .getOrDefault(0L)
    }
}

fun weatherCodeDescription(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Partly Cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55, 56, 57 -> "Drizzle"
    61, 63, 65, 66, 67 -> "Rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Showers"
    85, 86 -> "Snow Showers"
    95, 96, 99 -> "Thunderstorm"
    else -> "Cloudy"
}

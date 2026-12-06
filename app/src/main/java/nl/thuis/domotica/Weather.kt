package nl.thuis.domotica

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime

data class Place(val name: String, val detail: String, val lat: Double, val lon: Double)

data class HourWeather(val time: LocalDateTime, val temp: Double, val code: Int, val rainChance: Int?, val day: Boolean)

data class DayWeather(
    val date: LocalDate, val code: Int, val max: Double, val min: Double,
    val rainMm: Double?, val rainChance: Int?, val sunrise: LocalDateTime?, val sunset: LocalDateTime?, val uv: Double?,
)

data class Weather(
    val place: String,
    val temp: Double,
    val feels: Double?,
    val humidity: Int?,
    val precipitation: Double?,
    val code: Int,
    val windKmh: Double?,
    val windDir: Int?,
    val isDay: Boolean,
    val hours: List<HourWeather>,
    val days: List<DayWeather>,
    val fetchedAt: Long = System.currentTimeMillis(),
) {
    val today get() = days.firstOrNull()
}

/** Weerberichten via Open-Meteo (gratis, geen account of sleutel nodig). */
object WeatherService {

    suspend fun search(query: String): List<Place> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val o = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=8&language=nl&format=json"))
        val arr = o.optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { r ->
            Place(
                name = r.optString("name"),
                detail = listOf(r.optString("admin1"), r.optString("country")).filter { it.isNotBlank() }.joinToString(", "),
                lat = r.getDouble("latitude"), lon = r.getDouble("longitude"),
            )
        }
    }

    suspend fun forecast(place: String, lat: Double, lon: Double): Weather {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,wind_direction_10m,is_day" +
            "&hourly=temperature_2m,precipitation_probability,weather_code,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,sunrise,sunset,uv_index_max" +
            "&timezone=auto&forecast_days=7&wind_speed_unit=kmh"
        val o = JSONObject(get(url))
        val c = o.getJSONObject("current")
        val now = runCatching { LocalDateTime.parse(c.getString("time")) }.getOrElse { LocalDateTime.now() }

        val h = o.optJSONObject("hourly")
        val hours = if (h == null) emptyList() else {
            val times = h.getJSONArray("time")
            (0 until times.length()).mapNotNull { i ->
                val t = LocalDateTime.parse(times.getString(i))
                if (t.isBefore(now.withMinute(0))) return@mapNotNull null
                HourWeather(
                    time = t, temp = h.getJSONArray("temperature_2m").optDouble(i),
                    code = h.getJSONArray("weather_code").optInt(i),
                    rainChance = h.optJSONArray("precipitation_probability")?.optIntOrNull(i),
                    day = h.optJSONArray("is_day")?.optInt(i, 1) != 0,
                )
            }.take(24)
        }

        val d = o.getJSONObject("daily")
        val dates = d.getJSONArray("time")
        val days = (0 until dates.length()).map { i ->
            DayWeather(
                date = LocalDate.parse(dates.getString(i)),
                code = d.getJSONArray("weather_code").optInt(i),
                max = d.getJSONArray("temperature_2m_max").optDouble(i),
                min = d.getJSONArray("temperature_2m_min").optDouble(i),
                rainMm = d.optJSONArray("precipitation_sum")?.optDoubleOrNull(i),
                rainChance = d.optJSONArray("precipitation_probability_max")?.optIntOrNull(i),
                sunrise = d.optJSONArray("sunrise")?.optString(i)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
                sunset = d.optJSONArray("sunset")?.optString(i)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
                uv = d.optJSONArray("uv_index_max")?.optDoubleOrNull(i),
            )
        }

        return Weather(
            place = place,
            temp = c.optDouble("temperature_2m"),
            feels = c.optDoubleOrNull("apparent_temperature"),
            humidity = c.optDoubleOrNull("relative_humidity_2m")?.toInt(),
            precipitation = c.optDoubleOrNull("precipitation"),
            code = c.optInt("weather_code"),
            windKmh = c.optDoubleOrNull("wind_speed_10m"),
            windDir = c.optDoubleOrNull("wind_direction_10m")?.toInt(),
            isDay = c.optInt("is_day", 1) != 0,
            hours = hours, days = days,
        )
    }

    private fun JSONObject.optDoubleOrNull(k: String) = if (isNull(k)) null else optDouble(k).takeUnless { it.isNaN() }
    private fun JSONArray.optDoubleOrNull(i: Int) = if (isNull(i)) null else optDouble(i).takeUnless { it.isNaN() }
    private fun JSONArray.optIntOrNull(i: Int) = if (isNull(i)) null else optInt(i)

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 6000; conn.readTimeout = 10000
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("Weerdienst gaf fout $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

/** WMO-weercodes naar Nederlandse tekst en emoji. */
object WeatherCodes {
    fun describe(code: Int): String = when (code) {
        0 -> "Helder"
        1 -> "Overwegend helder"
        2 -> "Half bewolkt"
        3 -> "Bewolkt"
        45, 48 -> "Mist"
        51 -> "Lichte motregen"; 53 -> "Motregen"; 55 -> "Dichte motregen"
        56, 57 -> "Aanvriezende motregen"
        61 -> "Lichte regen"; 63 -> "Regen"; 65 -> "Zware regen"
        66, 67 -> "IJzel"
        71 -> "Lichte sneeuw"; 73 -> "Sneeuw"; 75 -> "Zware sneeuw"
        77 -> "Sneeuwkorrels"
        80 -> "Lichte buien"; 81 -> "Regenbuien"; 82 -> "Zware buien"
        85, 86 -> "Sneeuwbuien"
        95 -> "Onweer"
        96, 99 -> "Onweer met hagel"
        else -> "Onbekend"
    }

    fun emoji(code: Int, day: Boolean = true): String = when (code) {
        0 -> if (day) "☀️" else "🌙"
        1 -> if (day) "🌤️" else "🌙"
        2 -> if (day) "⛅" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57, 80, 81, 82 -> "🌦️"
        61, 63, 65, 66, 67 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "🌨️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    enum class Mood { CLEAR, CLOUDY, RAIN, SNOW, STORM, FOG, NIGHT }

    fun mood(code: Int, day: Boolean): Mood = when {
        code in 95..99 -> Mood.STORM
        !day -> Mood.NIGHT
        code <= 1 -> Mood.CLEAR
        code in 45..48 -> Mood.FOG
        code in 71..77 || code in 85..86 -> Mood.SNOW
        code >= 51 -> Mood.RAIN
        else -> Mood.CLOUDY
    }

    fun compass(deg: Int): String =
        listOf("N", "NO", "O", "ZO", "Z", "ZW", "W", "NW")[((deg % 360 + 360) % 360 + 22) / 45 % 8]

    fun beaufort(kmh: Double): Int =
        listOf(1, 6, 12, 20, 29, 39, 50, 62, 75, 89, 103, 118).indexOfFirst { kmh < it }.let { if (it < 0) 12 else it }
}

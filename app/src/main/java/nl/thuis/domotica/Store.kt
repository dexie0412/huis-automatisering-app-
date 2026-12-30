package nl.thuis.domotica

import android.content.Context
import org.json.JSONArray

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("thuis", Context.MODE_PRIVATE)

    val firstRun get() = !prefs.contains("devices")

    fun clearAll() = prefs.edit().clear().apply()

    fun loadDevices(): List<Device> = parse(prefs.getString("devices", "[]")) { Device.fromJson(it) }
    fun saveDevices(list: List<Device>) = prefs.edit().putString("devices", list.toJsonArray().toString()).apply()

    fun loadScenes(): List<Scene> = parse(prefs.getString("scenes", "[]")) { Scene.fromJson(it) }
    fun saveScenes(list: List<Scene>) = prefs.edit().putString("scenes", list.scenesToJson().toString()).apply()

    fun loadSettings() = Settings(
        haUrl = prefs.getString("haUrl", "") ?: "",
        haToken = prefs.getString("haToken", "") ?: "",
        pollSeconds = prefs.getInt("pollSeconds", 10),
        hueBridge = prefs.getString("hueBridge", "") ?: "",
        hueUser = prefs.getString("hueUser", "") ?: "",
        goveeKey = prefs.getString("goveeKey", "") ?: "",
        solarEdgeKey = prefs.getString("solarEdgeKey", "") ?: "",
        weatherPlace = prefs.getString("weatherPlace", "") ?: "",
        weatherLat = prefs.getString("weatherLat", null)?.toDoubleOrNull(),
        weatherLon = prefs.getString("weatherLon", null)?.toDoubleOrNull(),
    )

    fun saveSettings(s: Settings) = prefs.edit()
        .putString("haUrl", s.haUrl).putString("haToken", s.haToken).putInt("pollSeconds", s.pollSeconds)
        .putString("hueBridge", s.hueBridge).putString("hueUser", s.hueUser)
        .putString("goveeKey", s.goveeKey).putString("solarEdgeKey", s.solarEdgeKey)
        .putString("weatherPlace", s.weatherPlace)
        .putString("weatherLat", s.weatherLat?.toString()).putString("weatherLon", s.weatherLon?.toString()).apply()

    private fun <T> parse(json: String?, f: (org.json.JSONObject) -> T): List<T> = runCatching {
        val arr = JSONArray(json ?: "[]")
        (0 until arr.length()).mapNotNull { i -> runCatching { f(arr.getJSONObject(i)) }.getOrNull() }
    }.getOrDefault(emptyList())
}

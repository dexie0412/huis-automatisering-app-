package nl.thuis.domotica

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DeviceKind(val label: String) {
    LIGHT("Lamp"), PLUG("Stopcontact"), FAN("Ventilator"), COVER("Rolluik / gordijn"),
    CLIMATE("Thermostaat"), SENSOR("Sensor"), SOLAR("Zonnepanelen"), OTHER("Overig");

    val toggleable get() = this != SENSOR && this != SOLAR
}

enum class Protocol(val label: String, val hint: String) {
    DEMO("Demo (simulatie)", "Geen echt apparaat – handig om de app te proberen"),
    SHELLY1("Shelly Gen1", "IP-adres, bijv. 192.168.1.40"),
    SHELLY2("Shelly Gen2 / Plus / Pro", "IP-adres, bijv. 192.168.1.41"),
    TASMOTA("Tasmota", "IP-adres, bijv. 192.168.1.42"),
    HTTP("Eigen HTTP-URL's", "Vul hieronder de URL's voor aan/uit in"),
    HOME_ASSISTANT("Home Assistant", "Entiteit-ID, bijv. light.woonkamer"),
    HUE("Philips Hue", "Lamp-nummer op de Hue Bridge (stel de bridge in bij Instellingen)"),
    GOVEE("Govee", "Apparaat-ID (bijv. AB:CD:…) en model (bijv. H6008); API-sleutel bij Instellingen"),
    SOLAREDGE("SolarEdge", "Site-ID van je installatie; API-sleutel bij Instellingen"),
}

data class Device(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val room: String,
    val kind: DeviceKind,
    val protocol: Protocol,
    val address: String = "",
    val channel: Int = 0,
    val onUrl: String = "",
    val offUrl: String = "",
    val statusUrl: String = "",
    val statusOnText: String = "",
    val dimmable: Boolean = false,
    val colorable: Boolean = false,
    val model: String = "",
    val favorite: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("room", room)
        .put("kind", kind.name).put("protocol", protocol.name)
        .put("address", address).put("channel", channel)
        .put("onUrl", onUrl).put("offUrl", offUrl)
        .put("statusUrl", statusUrl).put("statusOnText", statusOnText)
        .put("dimmable", dimmable).put("colorable", colorable).put("model", model).put("favorite", favorite)

    companion object {
        fun fromJson(o: JSONObject) = Device(
            id = o.getString("id"),
            name = o.optString("name"),
            room = o.optString("room"),
            kind = runCatching { DeviceKind.valueOf(o.optString("kind")) }.getOrDefault(DeviceKind.OTHER),
            protocol = runCatching { Protocol.valueOf(o.optString("protocol")) }.getOrDefault(Protocol.DEMO),
            address = o.optString("address"),
            channel = o.optInt("channel", 0),
            onUrl = o.optString("onUrl"),
            offUrl = o.optString("offUrl"),
            statusUrl = o.optString("statusUrl"),
            statusOnText = o.optString("statusOnText"),
            dimmable = o.optBoolean("dimmable", false),
            colorable = o.optBoolean("colorable", false),
            model = o.optString("model"),
            favorite = o.optBoolean("favorite", false),
        )
    }
}

data class DeviceState(
    val on: Boolean? = null,
    val brightness: Int? = null,      // 0..100
    val value: String? = null,        // sensortekst, bijv. "21.4 °C"
    val currentTemp: Double? = null,
    val targetTemp: Double? = null,
    val powerW: Double? = null,       // zonnepanelen: huidig vermogen
    val energyTodayWh: Double? = null,
    val energyMonthWh: Double? = null,
    val energyTotalWh: Double? = null,
    val updated: String? = null,
    val color: Int? = null,           // rgb
    val online: Boolean = true,
    val error: String? = null,
)

data class Scene(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val actions: Map<String, Boolean>, // deviceId -> aan/uit
) {
    fun toJson(): JSONObject {
        val a = JSONObject()
        actions.forEach { (k, v) -> a.put(k, v) }
        return JSONObject().put("id", id).put("name", name).put("actions", a)
    }

    companion object {
        fun fromJson(o: JSONObject): Scene {
            val a = o.optJSONObject("actions") ?: JSONObject()
            val map = a.keys().asSequence().associateWith { a.getBoolean(it) }
            return Scene(o.getString("id"), o.optString("name"), map)
        }
    }
}

data class Settings(
    val haUrl: String = "",
    val haToken: String = "",
    val pollSeconds: Int = 10,
    val hueBridge: String = "",
    val hueUser: String = "",
    val goveeKey: String = "",
    val solarEdgeKey: String = "",
    val weatherPlace: String = "",
    val weatherLat: Double? = null,
    val weatherLon: Double? = null,
)

/** Iets dat uit een koppeling (Home Assistant, Hue, Govee, SolarEdge) geïmporteerd kan worden. */
data class ImportCandidate(
    val address: String,
    val name: String,
    val detail: String,
    val kind: DeviceKind,
    val protocol: Protocol,
    val model: String = "",
    val dimmable: Boolean = false,
    val colorable: Boolean = false,
)

/** Kleurkeuze; kelvin != null betekent een witte kleurtemperatuur. */
data class ColorChoice(val name: String, val rgb: Int, val kelvin: Int? = null)

val COLOR_CHOICES = listOf(
    ColorChoice("Warm wit", 0xFFC67A, 2700),
    ColorChoice("Koel wit", 0xEAF1FF, 6000),
    ColorChoice("Rood", 0xFF2A1F),
    ColorChoice("Oranje", 0xFF8A00),
    ColorChoice("Geel", 0xFFE01A),
    ColorChoice("Groen", 0x2BD94A),
    ColorChoice("Blauw", 0x2A5BFF),
    ColorChoice("Paars", 0x9B3BFF),
    ColorChoice("Roze", 0xFF4FB4),
)

data class HaEntity(val entityId: String, val name: String, val state: String) {
    fun toCandidate() = ImportCandidate(entityId, name, "$entityId · $state", kind, Protocol.HOME_ASSISTANT, dimmable = domain == "light")

    val domain get() = entityId.substringBefore('.')
    val kind
        get() = when (domain) {
            "light" -> DeviceKind.LIGHT
            "switch", "input_boolean" -> DeviceKind.PLUG
            "fan" -> DeviceKind.FAN
            "cover" -> DeviceKind.COVER
            "climate" -> DeviceKind.CLIMATE
            "sensor", "binary_sensor" -> DeviceKind.SENSOR
            else -> DeviceKind.OTHER
        }

    companion object {
        val SUPPORTED = setOf("light", "switch", "input_boolean", "fan", "cover", "climate", "sensor", "binary_sensor", "automation", "script")
    }
}

fun List<Device>.toJsonArray() = JSONArray().also { arr -> forEach { arr.put(it.toJson()) } }
fun List<Scene>.scenesToJson() = JSONArray().also { arr -> forEach { arr.put(it.toJson()) } }

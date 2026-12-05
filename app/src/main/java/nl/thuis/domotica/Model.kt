package nl.thuis.domotica

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DeviceKind(val label: String) {
    LIGHT("Lamp"), PLUG("Stopcontact"), FAN("Ventilator"), COVER("Rolluik / gordijn"),
    CLIMATE("Thermostaat"), SENSOR("Sensor"), OTHER("Overig");

    val toggleable get() = this != SENSOR
}

enum class Protocol(val label: String, val hint: String) {
    DEMO("Demo (simulatie)", "Geen echt apparaat – handig om de app te proberen"),
    SHELLY1("Shelly Gen1", "IP-adres, bijv. 192.168.1.40"),
    SHELLY2("Shelly Gen2 / Plus / Pro", "IP-adres, bijv. 192.168.1.41"),
    TASMOTA("Tasmota", "IP-adres, bijv. 192.168.1.42"),
    HTTP("Eigen HTTP-URL's", "Vul hieronder de URL's voor aan/uit in"),
    HOME_ASSISTANT("Home Assistant", "Entiteit-ID, bijv. light.woonkamer"),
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
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("room", room)
        .put("kind", kind.name).put("protocol", protocol.name)
        .put("address", address).put("channel", channel)
        .put("onUrl", onUrl).put("offUrl", offUrl)
        .put("statusUrl", statusUrl).put("statusOnText", statusOnText)
        .put("dimmable", dimmable)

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
        )
    }
}

data class DeviceState(
    val on: Boolean? = null,
    val brightness: Int? = null,      // 0..100
    val value: String? = null,        // sensortekst, bijv. "21.4 °C"
    val currentTemp: Double? = null,
    val targetTemp: Double? = null,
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

data class Settings(val haUrl: String = "", val haToken: String = "", val pollSeconds: Int = 10)

data class HaEntity(val entityId: String, val name: String, val state: String) {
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

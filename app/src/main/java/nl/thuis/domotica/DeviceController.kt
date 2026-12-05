package nl.thuis.domotica

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/** Praat met de verschillende soorten apparaten. */
class DeviceController(private val settings: () -> Settings) {

    private val demo = mutableMapOf<String, DeviceState>()

    // ---------- publieke API ----------

    suspend fun fetch(d: Device): DeviceState = when (d.protocol) {
        Protocol.DEMO -> demo.getOrPut(d.id) { demoDefault(d) }
        Protocol.SHELLY1 -> {
            val o = JSONObject(get("${base(d.address)}/relay/${d.channel}"))
            DeviceState(on = o.optBoolean("ison"))
        }
        Protocol.SHELLY2 -> {
            val o = JSONObject(get("${base(d.address)}/rpc/Switch.GetStatus?id=${d.channel}"))
            DeviceState(on = o.optBoolean("output"))
        }
        Protocol.TASMOTA -> DeviceState(on = tasmotaPower(get(tasmotaUrl(d, ""))))
        Protocol.HTTP -> {
            if (d.statusUrl.isBlank()) DeviceState(on = null)
            else {
                val body = get(d.statusUrl)
                val needle = d.statusOnText.ifBlank { "on" }
                DeviceState(on = body.contains(needle, ignoreCase = true))
            }
        }
        Protocol.HOME_ASSISTANT -> haState(d)
    }

    suspend fun setOn(d: Device, on: Boolean, current: DeviceState?): DeviceState {
        when (d.protocol) {
            Protocol.DEMO -> {
                val s = demo.getOrPut(d.id) { demoDefault(d) }
                demo[d.id] = s.copy(on = on, brightness = if (on && s.brightness == 0) 100 else s.brightness)
            }
            Protocol.SHELLY1 -> get("${base(d.address)}/relay/${d.channel}?turn=${if (on) "on" else "off"}")
            Protocol.SHELLY2 -> get("${base(d.address)}/rpc/Switch.Set?id=${d.channel}&on=$on")
            Protocol.TASMOTA -> get(tasmotaUrl(d, if (on) "On" else "Off"))
            Protocol.HTTP -> {
                val url = if (on) d.onUrl else d.offUrl
                if (url.isBlank()) throw IOException("Geen URL ingesteld voor ${if (on) "aan" else "uit"}")
                get(url)
                if (d.statusUrl.isBlank()) return (current ?: DeviceState()).copy(on = on, online = true, error = null)
            }
            Protocol.HOME_ASSISTANT -> {
                val domain = d.address.substringBefore('.')
                val (svcDomain, svc) = when (domain) {
                    "cover" -> "cover" to if (on) "open_cover" else "close_cover"
                    "automation", "script" -> "homeassistant" to if (on) "turn_on" else "turn_off"
                    "climate" -> "climate" to if (on) "turn_on" else "turn_off"
                    else -> "homeassistant" to if (on) "turn_on" else "turn_off"
                }
                haService(svcDomain, svc, JSONObject().put("entity_id", d.address))
                delay(400)
            }
        }
        return fetch(d)
    }

    suspend fun setBrightness(d: Device, pct: Int): DeviceState {
        when (d.protocol) {
            Protocol.DEMO -> {
                val s = demo.getOrPut(d.id) { demoDefault(d) }
                demo[d.id] = s.copy(brightness = pct, on = pct > 0)
            }
            Protocol.HOME_ASSISTANT -> {
                haService("light", "turn_on", JSONObject().put("entity_id", d.address).put("brightness_pct", pct))
                delay(400)
            }
            Protocol.TASMOTA -> get(tasmotaUrl(d, "", cmd = "Dimmer", arg = pct.toString()))
            else -> throw IOException("Dimmen wordt niet ondersteund voor ${d.protocol.label}")
        }
        return fetch(d)
    }

    suspend fun setTarget(d: Device, temp: Double): DeviceState {
        when (d.protocol) {
            Protocol.DEMO -> {
                val s = demo.getOrPut(d.id) { demoDefault(d) }
                demo[d.id] = s.copy(targetTemp = temp)
            }
            Protocol.HOME_ASSISTANT -> {
                haService("climate", "set_temperature", JSONObject().put("entity_id", d.address).put("temperature", temp))
                delay(400)
            }
            else -> throw IOException("Temperatuur instellen wordt niet ondersteund voor ${d.protocol.label}")
        }
        return fetch(d)
    }

    /** Test de Home Assistant verbinding; geeft de versie / melding terug. */
    suspend fun haPing(): String {
        val o = JSONObject(haRequest("GET", "/api/config"))
        return "Verbonden met \"${o.optString("location_name", "Home Assistant")}\" (versie ${o.optString("version")})"
    }

    suspend fun haEntities(): List<HaEntity> {
        val arr = JSONArray(haRequest("GET", "/api/states"))
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map {
            val id = it.getString("entity_id")
            val attrs = it.optJSONObject("attributes") ?: JSONObject()
            HaEntity(id, attrs.optString("friendly_name", id), it.optString("state"))
        }.filter { it.domain in HaEntity.SUPPORTED }.sortedWith(compareBy({ it.domain }, { it.name.lowercase() }))
    }

    // ---------- intern ----------

    private fun demoDefault(d: Device) = when (d.kind) {
        DeviceKind.CLIMATE -> DeviceState(on = true, currentTemp = 20.5, targetTemp = 21.0)
        DeviceKind.SENSOR -> DeviceState(value = "${(80..140).random() / 10.0} °C")
        DeviceKind.LIGHT -> DeviceState(on = false, brightness = if (d.dimmable) 70 else null)
        else -> DeviceState(on = false)
    }

    private suspend fun haState(d: Device): DeviceState {
        val o = JSONObject(haRequest("GET", "/api/states/${d.address}"))
        val state = o.optString("state")
        val a = o.optJSONObject("attributes") ?: JSONObject()
        if (state == "unavailable") return DeviceState(online = false, error = "Niet beschikbaar")
        return when (d.address.substringBefore('.')) {
            "sensor", "binary_sensor" -> {
                val unit = a.optString("unit_of_measurement", "")
                val text = when (state) {
                    "on" -> "Aan / gedetecteerd"; "off" -> "Uit / rustig"
                    else -> listOf(state, unit).filter { it.isNotBlank() }.joinToString(" ")
                }
                DeviceState(value = text)
            }
            "climate" -> DeviceState(
                on = state != "off",
                currentTemp = a.optDouble("current_temperature").takeUnless { it.isNaN() },
                targetTemp = a.optDouble("temperature").takeUnless { it.isNaN() },
                value = state,
            )
            "cover" -> DeviceState(on = state == "open" || state == "opening", value = state)
            "light" -> {
                val b = a.optDouble("brightness")
                DeviceState(on = state == "on", brightness = if (b.isNaN()) (if (state == "on") null else 0) else (b / 255.0 * 100).roundToInt())
            }
            else -> DeviceState(on = state == "on")
        }
    }

    private suspend fun haService(domain: String, service: String, body: JSONObject) {
        haRequest("POST", "/api/services/$domain/$service", body.toString())
    }

    private suspend fun haRequest(method: String, path: String, body: String? = null): String {
        val s = settings()
        if (s.haUrl.isBlank() || s.haToken.isBlank()) throw IOException("Home Assistant is nog niet ingesteld")
        return http(base(s.haUrl) + path, method, body, mapOf("Authorization" to "Bearer ${s.haToken.trim()}"))
    }

    private fun tasmotaUrl(d: Device, value: String, cmd: String? = null, arg: String = value): String {
        val c = cmd ?: if (d.channel > 0) "Power${d.channel}" else "Power"
        val command = if (arg.isBlank()) c else "$c $arg"
        return "${base(d.address)}/cm?cmnd=" + URLEncoder.encode(command, "UTF-8").replace("+", "%20")
    }

    private fun tasmotaPower(body: String): Boolean? {
        val o = JSONObject(body)
        val key = o.keys().asSequence().firstOrNull { it.startsWith("POWER") } ?: return null
        return o.optString(key).equals("ON", ignoreCase = true)
    }

    private fun base(addr: String): String {
        val a = addr.trim().trimEnd('/')
        return if (a.startsWith("http://") || a.startsWith("https://")) a else "http://$a"
    }

    private suspend fun get(url: String) = http(url, "GET", null, emptyMap())

    private suspend fun http(url: String, method: String, body: String?, headers: Map<String, String>): String =
        withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 4000
                conn.readTimeout = 6000
                conn.requestMethod = method
                headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(body.toByteArray()) }
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                when {
                    code == 401 -> throw IOException("Geen toegang (controleer het token)")
                    code == 404 -> throw IOException("Niet gevonden (404)")
                    code !in 200..299 -> throw IOException("HTTP-fout $code")
                }
                text
            } finally {
                conn.disconnect()
            }
        }
}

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
import java.util.UUID
import kotlin.math.roundToInt

/** De knop op de Hue Bridge is (nog) niet ingedrukt. */
class HueLinkButtonException : IOException("Druk op de ronde knop op de Hue Bridge")

/** Praat met de verschillende soorten apparaten. */
class DeviceController(private val settings: () -> Settings) {

    private val demo = mutableMapOf<String, DeviceState>()

    /** Cloud-API's hebben een dagelijks limiet: Govee max. 1x per minuut, SolarEdge max. 1x per 5 minuten opvragen. */
    private val cache = mutableMapOf<String, Pair<Long, DeviceState>>()

    private fun maxAgeMs(p: Protocol) = when (p) {
        Protocol.GOVEE -> 60_000L
        Protocol.SOLAREDGE -> 5 * 60_000L
        else -> 0L
    }

    // ---------- publieke API ----------

    suspend fun fetch(d: Device, force: Boolean = false): DeviceState {
        val maxAge = maxAgeMs(d.protocol)
        if (maxAge > 0 && !force) {
            cache[d.id]?.let { (t, st) -> if (System.currentTimeMillis() - t < maxAge) return st }
        }
        val st = fetchNow(d)
        if (maxAge > 0) cache[d.id] = System.currentTimeMillis() to st
        return st
    }

    fun forget(id: String) { cache.remove(id) }

    private fun remember(d: Device, st: DeviceState): DeviceState {
        if (maxAgeMs(d.protocol) > 0) cache[d.id] = System.currentTimeMillis() to st
        return st
    }

    private suspend fun fetchNow(d: Device): DeviceState = when (d.protocol) {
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
        Protocol.HUE -> hueState(d)
        Protocol.GOVEE -> goveeState(d)
        Protocol.SOLAREDGE -> solarState(d)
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
            Protocol.HUE -> hueSet(d, JSONObject().put("on", on))
            Protocol.GOVEE -> {
                goveeControl(d, "devices.capabilities.on_off", "powerSwitch", if (on) 1 else 0)
                return remember(d, (current ?: DeviceState()).copy(on = on, online = true, error = null))
            }
            Protocol.SOLAREDGE -> throw IOException("Zonnepanelen kun je niet aan/uit zetten")
        }
        return fetch(d, force = true)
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
            Protocol.HUE -> hueSet(
                d, if (pct <= 0) JSONObject().put("on", false)
                else JSONObject().put("on", true).put("bri", (pct * 254 / 100).coerceIn(1, 254)),
            )
            Protocol.GOVEE -> {
                val cur = cache[d.id]?.second ?: DeviceState()
                if (pct <= 0) {
                    goveeControl(d, "devices.capabilities.on_off", "powerSwitch", 0)
                    return remember(d, cur.copy(on = false, online = true, error = null))
                }
                if (cur.on != true) goveeControl(d, "devices.capabilities.on_off", "powerSwitch", 1)
                goveeControl(d, "devices.capabilities.range", "brightness", pct.coerceIn(1, 100))
                return remember(d, cur.copy(on = true, brightness = pct, online = true, error = null))
            }
            else -> throw IOException("Dimmen wordt niet ondersteund voor ${d.protocol.label}")
        }
        return fetch(d, force = true)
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
        return fetch(d, force = true)
    }

    suspend fun setColor(d: Device, c: ColorChoice): DeviceState {
        when (d.protocol) {
            Protocol.DEMO -> {
                val s = demo.getOrPut(d.id) { demoDefault(d) }
                demo[d.id] = s.copy(on = true, color = c.rgb)
            }
            Protocol.HUE -> {
                val body = JSONObject().put("on", true)
                if (c.kelvin != null) body.put("ct", (1_000_000 / c.kelvin).coerceIn(153, 500))
                else {
                    val hsv = FloatArray(3)
                    android.graphics.Color.colorToHSV(c.rgb or 0xFF000000.toInt(), hsv)
                    body.put("hue", (hsv[0] / 360f * 65535).roundToInt()).put("sat", (hsv[1] * 254).roundToInt())
                }
                hueSet(d, body)
            }
            Protocol.GOVEE -> {
                val cur = cache[d.id]?.second ?: DeviceState()
                if (cur.on != true) goveeControl(d, "devices.capabilities.on_off", "powerSwitch", 1)
                if (c.kelvin != null) goveeControl(d, "devices.capabilities.color_setting", "colorTemperatureK", c.kelvin)
                else goveeControl(d, "devices.capabilities.color_setting", "colorRgb", c.rgb and 0xFFFFFF)
                return remember(d, cur.copy(on = true, color = c.rgb, online = true, error = null))
            }
            Protocol.HOME_ASSISTANT -> {
                val body = JSONObject().put("entity_id", d.address)
                if (c.kelvin != null) body.put("color_temp_kelvin", c.kelvin)
                else body.put("rgb_color", JSONArray().put((c.rgb shr 16) and 255).put((c.rgb shr 8) and 255).put(c.rgb and 255))
                haService("light", "turn_on", body)
                delay(400)
            }
            else -> throw IOException("Kleur instellen wordt niet ondersteund voor ${d.protocol.label}")
        }
        return fetch(d, force = true)
    }

    // ---------- Philips Hue (lokale bridge, API v1) ----------

    /** Zoekt Hue Bridges in je netwerk via de discovery-dienst van Philips. */
    suspend fun hueDiscover(): List<String> {
        val arr = JSONArray(get("https://discovery.meethue.com/"))
        return (0 until arr.length()).map { arr.getJSONObject(it).optString("internalipaddress") }.filter { it.isNotBlank() }
    }

    /** Koppelt de app aan de bridge; de knop op de bridge moet net zijn ingedrukt. Geeft de gebruikersnaam terug. */
    suspend fun huePair(bridge: String): String {
        val body = http("${base(bridge)}/api", "POST", JSONObject().put("devicetype", "thuis#android").toString(), emptyMap())
        val first = JSONArray(body).getJSONObject(0)
        first.optJSONObject("success")?.let { return it.getString("username") }
        val err = first.optJSONObject("error")
        if (err?.optInt("type") == 101) throw HueLinkButtonException()
        throw IOException(err?.optString("description") ?: "Koppelen mislukt")
    }

    suspend fun hueLights(): List<ImportCandidate> {
        val o = JSONObject(hueGet("/lights"))
        return o.keys().asSequence().map { id ->
            val l = o.getJSONObject(id)
            val type = l.optString("type")
            val st = l.optJSONObject("state") ?: JSONObject()
            val plug = type.contains("plug", true) || type.contains("On/Off", true)
            ImportCandidate(
                address = id, name = l.optString("name", "Hue $id"), detail = "$type · ${l.optString("modelid")}",
                kind = if (plug) DeviceKind.PLUG else DeviceKind.LIGHT, protocol = Protocol.HUE,
                dimmable = st.has("bri"), colorable = st.has("hue") || st.has("ct"),
            )
        }.sortedBy { it.name.lowercase() }.toList()
    }

    private suspend fun hueState(d: Device): DeviceState {
        val l = JSONObject(hueGet("/lights/${d.address}"))
        val st = l.optJSONObject("state") ?: JSONObject()
        if (!st.optBoolean("reachable", true)) return DeviceState(on = st.optBoolean("on"), online = false, error = "Niet bereikbaar (stroom uit?)")
        val on = st.optBoolean("on")
        return DeviceState(
            on = on,
            brightness = if (st.has("bri")) (st.optInt("bri") * 100 / 254).coerceIn(1, 100) else null,
        )
    }

    private suspend fun hueSet(d: Device, body: JSONObject) {
        hueCheck(http(hueUrl("/lights/${d.address}/state"), "PUT", body.toString(), emptyMap()))
        delay(250)
    }

    private suspend fun hueGet(path: String) = hueCheck(get(hueUrl(path)))

    private fun hueUrl(path: String): String {
        val s = settings()
        if (s.hueBridge.isBlank() || s.hueUser.isBlank()) throw IOException("Hue Bridge is nog niet gekoppeld (zie Instellingen)")
        return "${base(s.hueBridge)}/api/${s.hueUser}$path"
    }

    /** De Hue API geeft fouten terug als JSON met HTTP 200. */
    private fun hueCheck(body: String): String {
        if (body.trimStart().startsWith("[")) {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.optJSONObject("error")?.let {
                    if (it.optInt("type") == 1) throw IOException("Hue: app niet meer gekoppeld, koppel opnieuw")
                    throw IOException("Hue: ${it.optString("description")}")
                }
            }
        }
        return body
    }

    // ---------- Govee (cloud, OpenAPI) ----------

    suspend fun goveeDevices(): List<ImportCandidate> {
        val o = JSONObject(goveeRequest("GET", "/router/api/v1/user/devices"))
        val arr = o.optJSONArray("data") ?: JSONArray()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { dev ->
            val caps = dev.optJSONArray("capabilities") ?: JSONArray()
            val instances = (0 until caps.length()).map { caps.getJSONObject(it).optString("instance") }.toSet()
            val type = dev.optString("type")
            ImportCandidate(
                address = dev.getString("device"), name = dev.optString("deviceName", dev.optString("sku")),
                detail = "${dev.optString("sku")} · ${dev.getString("device")}",
                kind = when {
                    type.endsWith("light") -> DeviceKind.LIGHT
                    type.endsWith("socket") -> DeviceKind.PLUG
                    type.contains("fan") || type.contains("purifier") -> DeviceKind.FAN
                    else -> DeviceKind.OTHER
                },
                protocol = Protocol.GOVEE, model = dev.optString("sku"),
                dimmable = "brightness" in instances, colorable = "colorRgb" in instances,
            )
        }.sortedBy { it.name.lowercase() }
    }

    private suspend fun goveeState(d: Device): DeviceState {
        val body = JSONObject().put("requestId", UUID.randomUUID().toString())
            .put("payload", JSONObject().put("sku", d.model).put("device", d.address))
        val o = JSONObject(goveeRequest("POST", "/router/api/v1/device/state", body.toString()))
        val caps = o.optJSONObject("payload")?.optJSONArray("capabilities") ?: JSONArray()
        var on: Boolean? = null; var bri: Int? = null; var online = true; var color: Int? = null
        for (i in 0 until caps.length()) {
            val c = caps.getJSONObject(i)
            val v = c.optJSONObject("state")?.opt("value")
            when (c.optString("instance")) {
                "online" -> online = v == true || v == "true"
                "powerSwitch" -> on = (v as? Number)?.toInt() == 1
                "brightness" -> bri = (v as? Number)?.toInt()
                "colorRgb" -> color = (v as? Number)?.toInt()?.takeIf { it > 0 }
            }
        }
        return DeviceState(on = on, brightness = bri, color = color, online = online, error = if (online) null else "Offline")
    }

    private suspend fun goveeControl(d: Device, type: String, instance: String, value: Int) {
        val body = JSONObject().put("requestId", UUID.randomUUID().toString()).put(
            "payload", JSONObject().put("sku", d.model).put("device", d.address)
                .put("capability", JSONObject().put("type", type).put("instance", instance).put("value", value)),
        )
        goveeRequest("POST", "/router/api/v1/device/control", body.toString())
    }

    private suspend fun goveeRequest(method: String, path: String, body: String? = null): String {
        val key = settings().goveeKey
        if (key.isBlank()) throw IOException("Govee API-sleutel ontbreekt (zie Instellingen)")
        val text = http("https://openapi.api.govee.com$path", method, body, mapOf("Govee-API-Key" to key))
        val o = JSONObject(text)
        val code = o.optInt("code", 200)
        if (code != 200) throw IOException("Govee: ${o.optString("msg", o.optString("message", "fout $code"))}")
        return text
    }

    // ---------- SolarEdge (monitoring-API) ----------

    suspend fun solarSites(): List<ImportCandidate> {
        val o = JSONObject(solarGet("/sites/list"))
        val arr = o.optJSONObject("sites")?.optJSONArray("site") ?: JSONArray()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map {
            ImportCandidate(
                address = it.optLong("id").toString(), name = it.optString("name", "Zonnepanelen"),
                detail = "Site ${it.optLong("id")} · ${it.optDouble("peakPower", 0.0)} kWp · ${it.optString("status")}",
                kind = DeviceKind.SOLAR, protocol = Protocol.SOLAREDGE,
            )
        }
    }

    private suspend fun solarState(d: Device): DeviceState {
        val o = JSONObject(solarGet("/site/${d.address.trim()}/overview")).getJSONObject("overview")
        fun energy(key: String) = o.optJSONObject(key)?.optDouble("energy")?.takeUnless { it.isNaN() }
        val power = o.optJSONObject("currentPower")?.optDouble("power")?.takeUnless { it.isNaN() } ?: 0.0
        return DeviceState(
            on = power > 0, powerW = power,
            energyTodayWh = energy("lastDayData"), energyMonthWh = energy("lastMonthData"),
            energyTotalWh = energy("lifeTimeData"), updated = o.optString("lastUpdateTime").takeIf { it.isNotBlank() },
        )
    }

    private suspend fun solarGet(path: String): String {
        val key = settings().solarEdgeKey
        if (key.isBlank()) throw IOException("SolarEdge API-sleutel ontbreekt (zie Instellingen)")
        return try {
            get("https://monitoringapi.solaredge.com$path?api_key=" + URLEncoder.encode(key.trim(), "UTF-8"))
        } catch (e: IOException) {
            if (e.message?.contains("403") == true) throw IOException("SolarEdge: geen toegang (controleer API-sleutel / site-ID)")
            if (e.message?.contains("429") == true) throw IOException("SolarEdge: dagelijkse limiet bereikt, probeer het later")
            throw e
        }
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
        DeviceKind.SOLAR -> DeviceState(on = true, powerW = 2340.0, energyTodayWh = 12_800.0, energyMonthWh = 214_000.0, energyTotalWh = 18_450_000.0)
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
                    code == 403 -> throw IOException("Geen toegang (403)")
                    code == 404 -> throw IOException("Niet gevonden (404)")
                    code == 429 -> throw IOException("Te veel verzoeken (429), probeer het later")
                    code !in 200..299 -> throw IOException("HTTP-fout $code")
                }
                text
            } finally {
                conn.disconnect()
            }
        }
}

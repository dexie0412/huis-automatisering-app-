package nl.thuis.domotica

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val accounts = AccountStore(app)

    val devices = mutableStateListOf<Device>()
    val scenes = mutableStateListOf<Scene>()
    val states = mutableStateMapOf<String, DeviceState>()
    val busy = mutableStateMapOf<String, Boolean>()
    var settings by mutableStateOf(store.loadSettings()); private set
    var refreshing by mutableStateOf(false); private set
    var account by mutableStateOf(accounts.account); private set
    var loggedIn by mutableStateOf(accounts.loggedIn); private set
    var weather by mutableStateOf<Weather?>(null); internal set
    var weatherError by mutableStateOf<String?>(null); private set
    var weatherLoading by mutableStateOf(false); private set
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val controller = DeviceController { settings }
    private var pollJob: Job? = null

    init {
        if (store.firstRun) seedDemo() else {
            devices += store.loadDevices()
            scenes += store.loadScenes()
        }
    }

    private fun seedDemo() {
        devices += listOf(
            Device(name = "Plafondlamp", room = "Woonkamer", kind = DeviceKind.LIGHT, protocol = Protocol.DEMO, dimmable = true, colorable = true, favorite = true),
            Device(name = "Leeslamp", room = "Woonkamer", kind = DeviceKind.LIGHT, protocol = Protocol.DEMO),
            Device(name = "Koffiezetapparaat", room = "Keuken", kind = DeviceKind.PLUG, protocol = Protocol.DEMO),
            Device(name = "Thermostaat", room = "Woonkamer", kind = DeviceKind.CLIMATE, protocol = Protocol.DEMO, favorite = true),
            Device(name = "Rolluik", room = "Slaapkamer", kind = DeviceKind.COVER, protocol = Protocol.DEMO),
            Device(name = "Buitentemperatuur", room = "Tuin", kind = DeviceKind.SENSOR, protocol = Protocol.DEMO),
            Device(name = "Zonnepanelen", room = "Dak", kind = DeviceKind.SOLAR, protocol = Protocol.DEMO),
        )
        store.saveDevices(devices)
        val lamp = devices[0].id
        val leeslamp = devices[1].id
        scenes += Scene(name = "Filmavond", actions = mapOf(lamp to false, leeslamp to true))
        scenes += Scene(name = "Welterusten", actions = devices.filter { it.kind.toggleable && it.kind != DeviceKind.CLIMATE }.associate { it.id to false })
        store.saveScenes(scenes)
    }

    // ---------- account ----------

    /** Maakt het account aan; geeft een foutmelding of null. */
    fun register(name: String, email: String, password: String, repeat: String): String? {
        AccountStore.validate(name, email, password, repeat)?.let { return it }
        accounts.create(name, email, password)
        account = accounts.account
        loggedIn = true
        return null
    }

    fun login(email: String, password: String): Boolean {
        val ok = accounts.check(email, password)
        if (ok) { accounts.loggedIn = true; loggedIn = true }
        return ok
    }

    fun logout() {
        accounts.loggedIn = false
        loggedIn = false
    }

    fun changePassword(old: String, new: String, repeat: String): String? {
        val a = account ?: return "Geen account"
        if (!accounts.check(a.email, old)) return "Je huidige wachtwoord klopt niet"
        if (new.length < 8) return "Je nieuwe wachtwoord moet minstens 8 tekens hebben"
        if (new != repeat) return "De nieuwe wachtwoorden zijn niet hetzelfde"
        accounts.changePassword(new)
        return null
    }

    /** Wist het account en alle gegevens van de app (apparaten, koppelingen, scènes). */
    fun resetAll() {
        accounts.clear(); store.clearAll()
        devices.clear(); scenes.clear(); states.clear(); busy.clear()
        settings = Settings(); weather = null; weatherError = null
        account = null; loggedIn = false
        seedDemo()
    }

    val rooms: List<String> get() = devices.map { it.room.ifBlank { "Overig" } }.distinct().sorted()

    // ---------- verversen ----------

    fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                if (weatherStale()) launch { loadWeather() }
                refreshAllNow()
                delay(settings.pollSeconds.coerceAtLeast(3) * 1000L)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel(); pollJob = null
    }

    // ---------- weer ----------

    private fun weatherStale() = settings.weatherLat != null &&
        (weather == null || System.currentTimeMillis() - (weather?.fetchedAt ?: 0) > 15 * 60_000)

    private suspend fun loadWeather() {
        val lat = settings.weatherLat ?: return
        val lon = settings.weatherLon ?: return
        weatherLoading = true
        runCatching { WeatherService.forecast(settings.weatherPlace, lat, lon) }
            .onSuccess { weather = it; weatherError = null }
            .onFailure { weatherError = it.message ?: "Weer ophalen mislukt" }
        weatherLoading = false
    }

    fun refreshWeather() = viewModelScope.launch { loadWeather() }

    suspend fun searchPlaces(q: String): Result<List<Place>> = runCatching { WeatherService.search(q) }

    fun setPlace(p: Place) {
        persist(settings.copy(weatherPlace = p.name, weatherLat = p.lat, weatherLon = p.lon))
        weather = null
        refreshWeather()
    }

    fun refresh() = viewModelScope.launch {
        refreshing = true
        if (settings.weatherLat != null) launch { loadWeather() }
        refreshAllNow()
        refreshing = false
    }

    private suspend fun refreshAllNow() {
        val snapshot = devices.toList()
        val results = snapshot.map { d ->
            viewModelScope.async { d.id to runCatching { controller.fetch(d) } }
        }.awaitAll()
        results.forEach { (id, r) ->
            if (busy[id] == true) return@forEach
            states[id] = r.getOrElse { DeviceState(on = states[id]?.on, online = false, error = it.message ?: "Onbereikbaar") }
        }
    }

    // ---------- bediening ----------

    private fun act(d: Device, optimistic: DeviceState?, block: suspend () -> DeviceState) {
        viewModelScope.launch {
            busy[d.id] = true
            optimistic?.let { states[d.id] = it }
            val r = runCatching { block() }
            busy[d.id] = false
            r.onSuccess { states[d.id] = it }
                .onFailure {
                    states[d.id] = (states[d.id] ?: DeviceState()).copy(online = false, error = it.message)
                    messages.tryEmit("${d.name}: ${it.message ?: "mislukt"}")
                }
        }
    }

    fun toggle(d: Device) {
        val cur = states[d.id]
        val target = !(cur?.on ?: false)
        setOn(d, target)
    }

    fun setOn(d: Device, on: Boolean) {
        val cur = states[d.id]
        act(d, (cur ?: DeviceState()).copy(on = on)) { controller.setOn(d, on, cur) }
    }

    fun setBrightness(d: Device, pct: Int) =
        act(d, (states[d.id] ?: DeviceState()).copy(brightness = pct, on = pct > 0)) { controller.setBrightness(d, pct) }

    fun changeTarget(d: Device, delta: Double) {
        val cur = states[d.id] ?: DeviceState()
        val t = ((cur.targetTemp ?: 20.0) + delta).coerceIn(5.0, 30.0)
        act(d, cur.copy(targetTemp = t)) { controller.setTarget(d, t) }
    }

    fun setColor(d: Device, c: ColorChoice) =
        act(d, (states[d.id] ?: DeviceState()).copy(on = true, color = c.rgb)) { controller.setColor(d, c) }

    fun allOff(room: String?) {
        devices.filter { (room == null || it.room == room) && it.kind.toggleable && it.kind != DeviceKind.CLIMATE && it.kind != DeviceKind.COVER }
            .filter { states[it.id]?.on != false }
            .forEach { setOn(it, false) }
    }

    fun runScene(s: Scene) {
        s.actions.forEach { (id, on) -> devices.firstOrNull { it.id == id }?.let { setOn(it, on) } }
        messages.tryEmit("Scène \"${s.name}\" geactiveerd")
    }

    // ---------- beheer ----------

    fun saveDevice(d: Device) {
        val i = devices.indexOfFirst { it.id == d.id }
        if (i >= 0) devices[i] = d else devices += d
        store.saveDevices(devices)
        states.remove(d.id)
        controller.forget(d.id)
        viewModelScope.launch {
            states[d.id] = runCatching { controller.fetch(d) }.getOrElse { DeviceState(online = false, error = it.message) }
        }
    }

    fun deleteDevice(d: Device) {
        devices.removeAll { it.id == d.id }
        states.remove(d.id)
        store.saveDevices(devices)
        val updated = scenes.map { it.copy(actions = it.actions - d.id) }
        scenes.clear(); scenes += updated
        store.saveScenes(scenes)
    }

    fun saveScene(s: Scene) {
        val i = scenes.indexOfFirst { it.id == s.id }
        if (i >= 0) scenes[i] = s else scenes += s
        store.saveScenes(scenes)
    }

    fun deleteScene(s: Scene) {
        scenes.removeAll { it.id == s.id }
        store.saveScenes(scenes)
    }

    fun saveSettings(s: Settings) {
        persist(s)
        refresh()
    }

    suspend fun testHa(s: Settings): String {
        persist(s)
        return runCatching { controller.haPing() }.getOrElse { "Mislukt: ${it.message}" }
    }

    fun importDevices(items: List<ImportCandidate>, room: String) {
        val existing = devices.map { it.protocol to it.address }.toSet()
        val fresh = items.filter { (it.protocol to it.address) !in existing }
        fresh.forEach {
            devices += Device(
                name = it.name, room = room.ifBlank { "Overig" }, kind = it.kind, protocol = it.protocol,
                address = it.address, model = it.model, dimmable = it.dimmable, colorable = it.colorable,
            )
        }
        store.saveDevices(devices)
        refresh()
        val skipped = items.size - fresh.size
        messages.tryEmit("${fresh.size} apparaat/apparaten toegevoegd" + if (skipped > 0) " ($skipped bestond al)" else "")
    }

    fun persist(s: Settings) {
        settings = s.copy(
            haUrl = s.haUrl.trim(), haToken = s.haToken.trim(), hueBridge = s.hueBridge.trim(),
            goveeKey = s.goveeKey.trim(), solarEdgeKey = s.solarEdgeKey.trim(),
        )
        store.saveSettings(settings)
    }

    /** Probeert één keer te koppelen. true = gekoppeld, false = knop nog niet ingedrukt. */
    suspend fun hueTryPair(bridge: String): Result<Boolean> = runCatching {
        try {
            val user = controller.huePair(bridge)
            persist(settings.copy(hueBridge = bridge.trim(), hueUser = user))
            true
        } catch (e: HueLinkButtonException) {
            false
        }
    }

    fun disconnect(p: Protocol) {
        persist(
            when (p) {
                Protocol.HUE -> settings.copy(hueUser = "")
                Protocol.GOVEE -> settings.copy(goveeKey = "")
                Protocol.SOLAREDGE -> settings.copy(solarEdgeKey = "")
                Protocol.HOME_ASSISTANT -> settings.copy(haToken = "")
                else -> settings
            },
        )
        messages.tryEmit("Koppeling verwijderd")
    }

    fun isConnected(p: Protocol) = when (p) {
        Protocol.HUE -> settings.hueUser.isNotBlank() && settings.hueBridge.isNotBlank()
        Protocol.GOVEE -> settings.goveeKey.isNotBlank()
        Protocol.SOLAREDGE -> settings.solarEdgeKey.isNotBlank()
        Protocol.HOME_ASSISTANT -> settings.haToken.isNotBlank() && settings.haUrl.isNotBlank()
        else -> true
    }

    fun alreadyAdded(c: ImportCandidate) = devices.any { it.protocol == c.protocol && it.address == c.address }

    fun toggleFavorite(d: Device) {
        val i = devices.indexOfFirst { it.id == d.id }
        if (i < 0) return
        devices[i] = d.copy(favorite = !d.favorite)
        store.saveDevices(devices)
    }

    fun device(id: String?) = devices.firstOrNull { it.id == id }

    suspend fun discoverHue(): Result<List<String>> = runCatching { controller.hueDiscover() }

    suspend fun pairHue(s: Settings): String {
        persist(s)
        return runCatching {
            val user = controller.huePair(settings.hueBridge)
            persist(settings.copy(hueUser = user))
            "Gekoppeld met de Hue Bridge"
        }.getOrElse { "Mislukt: ${it.message}" }
    }

    suspend fun candidates(source: Protocol, s: Settings): Result<List<ImportCandidate>> {
        persist(s)
        return runCatching {
            when (source) {
                Protocol.HOME_ASSISTANT -> controller.haEntities().map { it.toCandidate() }
                Protocol.HUE -> controller.hueLights()
                Protocol.GOVEE -> controller.goveeDevices()
                Protocol.SOLAREDGE -> controller.solarSites()
                else -> emptyList()
            }
        }
    }

    fun removeDemoDevices() {
        devices.filter { it.protocol == Protocol.DEMO }.forEach { deleteDevice(it) }
        messages.tryEmit("Demo-apparaten verwijderd")
    }
}

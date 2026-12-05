package nl.thuis.domotica.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.ImportCandidate
import nl.thuis.domotica.Protocol

enum class Brand(val title: String, val subtitle: String, val icon: ImageVector, val color: Long, val protocol: Protocol) {
    HUE("Philips Hue", "Lampen via de Hue Bridge", Icons.Filled.Lightbulb, 0xFF6C4BD8, Protocol.HUE),
    GOVEE("Govee", "Lampen en ledstrips via je Govee-account", Icons.Filled.WbIncandescent, 0xFF1E88E5, Protocol.GOVEE),
    SOLAREDGE("SolarEdge", "Opbrengst van je zonnepanelen", Icons.Filled.SolarPower, 0xFFE53935, Protocol.SOLAREDGE),
    HOME_ASSISTANT("Home Assistant", "Alles uit je Home Assistant", Icons.Filled.Home, 0xFF039BE5, Protocol.HOME_ASSISTANT),
    SHELLY("Shelly", "Schakelaars en stekkers via wifi", Icons.Filled.Power, 0xFF2E7D32, Protocol.SHELLY2),
    TASMOTA("Tasmota", "Apparaten met Tasmota-software", Icons.Filled.Memory, 0xFF00897B, Protocol.TASMOTA),
    HTTP("Ander apparaat", "Via eigen webadressen (ESPHome, webhooks…)", Icons.Filled.Link, 0xFF757575, Protocol.HTTP),
    DEMO("Demo-apparaat", "Om de app uit te proberen", Icons.Filled.Science, 0xFF8D6E63, Protocol.DEMO),
}

/** Volledig scherm achter de "+"-knop: kies een merk en koppel direct. */
@Composable
fun AddDeviceFlow(vm: HomeViewModel, onClose: () -> Unit, onManual: (Protocol) -> Unit) {
    var brand by remember { mutableStateOf<Brand?>(null) }
    val back = { if (brand != null) brand = null else onClose() }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BackHandler { back() }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = back) {
                        Icon(if (brand == null) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack, "Terug")
                    }
                    Text(brand?.title ?: "Apparaat toevoegen", style = MaterialTheme.typography.titleLarge)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (val b = brand) {
                        null -> BrandList(vm) { picked ->
                            when (picked) {
                                Brand.SHELLY, Brand.TASMOTA, Brand.HTTP, Brand.DEMO -> onManual(picked.protocol)
                                else -> brand = picked
                            }
                        }
                        Brand.HUE -> HueSetup(vm, onClose)
                        Brand.GOVEE -> KeySetup(vm, b, onClose)
                        Brand.SOLAREDGE -> KeySetup(vm, b, onClose)
                        Brand.HOME_ASSISTANT -> HaSetup(vm, onClose)
                        else -> {}
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandList(vm: HomeViewModel, onPick: (Brand) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        item {
            Text(
                "Wat wil je toevoegen?", style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 4.dp, bottom = 16.dp),
            )
        }
        items(Brand.entries) { b ->
            val connected = b.protocol in listOf(Protocol.HUE, Protocol.GOVEE, Protocol.SOLAREDGE, Protocol.HOME_ASSISTANT) && vm.isConnected(b.protocol)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable { onPick(b) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color(b.color)), contentAlignment = Alignment.Center) {
                    Icon(b.icon, null, tint = Color.White)
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(b.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (connected) "Gekoppeld · tik om apparaten toe te voegen" else b.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ------------------------------------------------------------------ Hue

private enum class HueStep { SEARCH, PRESS, LIGHTS }

@Composable
private fun HueSetup(vm: HomeViewModel, onDone: () -> Unit) {
    var step by remember { mutableStateOf(if (vm.isConnected(Protocol.HUE)) HueStep.LIGHTS else HueStep.SEARCH) }
    var bridge by remember { mutableStateOf(vm.settings.hueBridge) }

    when (step) {
        HueStep.SEARCH -> HueSearch(vm, bridge, onBridge = { bridge = it }) { step = HueStep.PRESS }
        HueStep.PRESS -> HuePress(vm, bridge, onRetrySearch = { step = HueStep.SEARCH }) { step = HueStep.LIGHTS }
        HueStep.LIGHTS -> Column(Modifier.verticalScroll(rememberScrollState()).imePadding()) {
            CandidateLoader(vm, Protocol.HUE, "Hue", onDone)
            TextButton(onClick = { step = HueStep.SEARCH }, modifier = Modifier.padding(start = 12.dp)) { Text("Andere bridge koppelen") }
        }
    }
}

@Composable
private fun HueSearch(vm: HomeViewModel, bridge: String, onBridge: (String) -> Unit, onNext: () -> Unit) {
    var searching by remember { mutableStateOf(true) }
    var found by remember { mutableStateOf<List<String>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        vm.discoverHue()
            .onSuccess { found = it; if (it.size == 1 || (it.isNotEmpty() && bridge.isBlank())) onBridge(it[0]) }
            .onFailure { error = it.message }
        searching = false
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).imePadding()) {
        StepIcon(Icons.Filled.Router, Color(Brand.HUE.color))
        Text("Hue Bridge zoeken", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp))
        Text(
            "Zorg dat je telefoon op hetzelfde wifi-netwerk zit als je Hue Bridge.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp),
        )
        when {
            searching -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Text("Zoeken in je netwerk…", modifier = Modifier.padding(start = 12.dp))
            }
            found.isNotEmpty() -> {
                Text(if (found.size == 1) "Bridge gevonden" else "Kies je bridge", style = MaterialTheme.typography.titleMedium)
                found.forEach { ip ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (ip == bridge) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onBridge(ip) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Router, null)
                        Text("Hue Bridge · $ip", modifier = Modifier.weight(1f).padding(start = 12.dp))
                        if (ip == bridge) Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            else -> Text(
                "Geen bridge gevonden${error?.let { " ($it)" } ?: ""}. Vul het IP-adres hieronder in; je vindt het in de Hue-app onder Instellingen → Bridges.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        OutlinedTextField(
            bridge, onBridge, label = { Text("IP-adres van de bridge") }, singleLine = true, placeholder = { Text("192.168.1.20") },
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onNext, enabled = bridge.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Volgende") }
    }
}

@Composable
private fun HuePress(vm: HomeViewModel, bridge: String, onRetrySearch: () -> Unit, onPaired: () -> Unit) {
    val total = 60
    var secondsLeft by remember { mutableIntStateOf(total) }
    var attempt by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var paired by remember { mutableStateOf(false) }

    LaunchedEffect(attempt) {
        error = null; secondsLeft = total
        val start = System.currentTimeMillis()
        while (secondsLeft > 0 && !paired) {
            val r = vm.hueTryPair(bridge)
            r.onSuccess { ok -> if (ok) paired = true }
            r.onFailure { error = "Bridge niet bereikbaar op $bridge (${it.message})" }
            if (paired) break
            delay(1500)
            secondsLeft = total - ((System.currentTimeMillis() - start) / 1000).toInt()
        }
        if (paired) { delay(900); onPaired() }
    }

    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "s")

    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.size(160.dp).scale(if (paired) 1f else scale).clip(CircleShape)
                .background(if (paired) MaterialTheme.colorScheme.primaryContainer else Color(Brand.HUE.color).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (paired) Icons.Filled.CheckCircle else Icons.Filled.TouchApp, null, Modifier.size(72.dp),
                tint = if (paired) MaterialTheme.colorScheme.primary else Color(Brand.HUE.color),
            )
        }
        Text(
            if (paired) "Gekoppeld!" else "Druk op de knop van je Hue Bridge",
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            if (paired) "Je lampen worden opgehaald…"
            else "Druk één keer op de grote ronde knop bovenop de bridge. De app koppelt dan vanzelf – je hoeft niets anders te doen.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(Modifier.height(28.dp))
        if (!paired && secondsLeft > 0) {
            LinearProgressIndicator(progress = { secondsLeft / total.toFloat() }, modifier = Modifier.fillMaxWidth())
            Text("Wachten op de knop… ($secondsLeft s)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
        if (!paired && secondsLeft <= 0) {
            Text("Geen knopdruk gezien.", modifier = Modifier.padding(bottom = 12.dp))
            Button(onClick = { attempt++ }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Opnieuw proberen") }
        }
        if (!paired) TextButton(onClick = onRetrySearch) { Text("Ander IP-adres kiezen") }
    }
}

// ------------------------------------------------------------------ Govee / SolarEdge

@Composable
private fun KeySetup(vm: HomeViewModel, brand: Brand, onDone: () -> Unit) {
    val govee = brand == Brand.GOVEE
    var connected by remember { mutableStateOf(vm.isConnected(brand.protocol)) }
    var key by remember { mutableStateOf(if (govee) vm.settings.goveeKey else vm.settings.solarEdgeKey) }
    var manualSite by remember { mutableStateOf("") }

    if (connected) {
        Column(Modifier.verticalScroll(rememberScrollState()).imePadding()) {
            CandidateLoader(vm, brand.protocol, if (govee) "Govee" else "Dak", onDone)
            if (!govee) ManualSiteRow(manualSite, { manualSite = it }) {
                vm.importDevices(
                    listOf(ImportCandidate(manualSite.trim(), "Zonnepanelen", "", nl.thuis.domotica.DeviceKind.SOLAR, Protocol.SOLAREDGE)), "Dak",
                )
                onDone()
            }
            TextButton(onClick = { connected = false }, modifier = Modifier.padding(start = 12.dp)) { Text("Andere API-sleutel gebruiken") }
        }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).imePadding()) {
        StepIcon(brand.icon, Color(brand.color))
        Text("Koppel ${brand.title}", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp))
        Text(
            if (govee) "Je hebt een gratis API-sleutel van Govee nodig:" else "Je hebt een API-sleutel van SolarEdge nodig:",
            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
        )
        val steps = if (govee) listOf(
            "Open de Govee Home-app",
            "Tik op Profiel (rechtsonder) en dan op het tandwiel",
            "Kies \"Apply for API Key\" en verstuur het formulier",
            "Plak de sleutel uit de e-mail hieronder",
        ) else listOf(
            "Log in op monitoring.solaredge.com",
            "Ga naar Beheer → Site-toegang → API-toegang",
            "Accepteer de voorwaarden, genereer een sleutel en sla op",
            "Plak de sleutel hieronder",
        )
        steps.forEachIndexed { i, t ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge)
                }
                Text(t, modifier = Modifier.padding(start = 12.dp))
            }
        }
        OutlinedTextField(
            key, { key = it }, label = { Text("API-sleutel") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        )
        Spacer(Modifier.height(24.dp))
        Button(
            enabled = key.isNotBlank(),
            onClick = {
                vm.persist(if (govee) vm.settings.copy(goveeKey = key) else vm.settings.copy(solarEdgeKey = key))
                connected = true
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Verbinden") }
    }
}

@Composable
private fun ManualSiteRow(site: String, onSite: (String) -> Unit, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            site, { onSite(it.filter(Char::isDigit)) }, label = { Text("Of vul je Site-ID in") }, singleLine = true,
            modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Spacer(Modifier.width(8.dp))
        OutlinedButton(enabled = site.isNotBlank(), onClick = onAdd) { Text("Toevoegen") }
    }
}

// ------------------------------------------------------------------ Home Assistant

@Composable
private fun HaSetup(vm: HomeViewModel, onDone: () -> Unit) {
    var connected by remember { mutableStateOf(vm.isConnected(Protocol.HOME_ASSISTANT)) }
    var url by remember { mutableStateOf(vm.settings.haUrl) }
    var token by remember { mutableStateOf(vm.settings.haToken) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (connected) {
        Column(Modifier.verticalScroll(rememberScrollState()).imePadding()) {
            CandidateLoader(vm, Protocol.HOME_ASSISTANT, "Home Assistant", onDone)
            TextButton(onClick = { connected = false }, modifier = Modifier.padding(start = 12.dp)) { Text("Andere server gebruiken") }
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).imePadding()) {
        StepIcon(Icons.Filled.Home, Color(Brand.HOME_ASSISTANT.color))
        Text("Koppel Home Assistant", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp))
        Text(
            "Maak in Home Assistant een token aan via Profiel → Beveiliging → Langlevende toegangstokens.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
        )
        OutlinedTextField(
            url, { url = it }, label = { Text("Adres") }, placeholder = { Text("http://192.168.1.10:8123") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        OutlinedTextField(
            token, { token = it }, label = { Text("Toegangstoken") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        status?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
        Spacer(Modifier.height(24.dp))
        Button(
            enabled = !busy && url.isNotBlank() && token.isNotBlank(),
            onClick = {
                busy = true
                scope.launch {
                    val r = vm.testHa(vm.settings.copy(haUrl = url, haToken = token))
                    busy = false
                    if (r.startsWith("Mislukt")) status = r else connected = true
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Verbinden") }
    }
}

// ------------------------------------------------------------------ gedeeld

@Composable
private fun StepIcon(icon: ImageVector, color: Color) {
    Box(Modifier.size(64.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = color, modifier = Modifier.size(32.dp))
    }
}

/** Haalt de apparaten van een koppeling op en laat de gebruiker kiezen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateLoader(vm: HomeViewModel, source: Protocol, defaultRoom: String, onDone: () -> Unit) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var list by remember { mutableStateOf<List<ImportCandidate>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    val chosen = remember { mutableStateListOf<String>() }
    val rooms = vm.rooms
    var room by remember { mutableStateOf(rooms.firstOrNull() ?: defaultRoom) }

    LaunchedEffect(reload) {
        loading = true; error = null
        vm.candidates(source, vm.settings)
            .onSuccess { l -> list = l; chosen.clear(); chosen.addAll(l.filterNot { vm.alreadyAdded(it) }.map { it.address }) }
            .onFailure { error = it.message }
        loading = false
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        when {
            loading -> Row(Modifier.padding(vertical = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Text("Apparaten ophalen…", modifier = Modifier.padding(start = 12.dp))
            }
            error != null -> Column(Modifier.padding(vertical = 16.dp)) {
                Text("Ophalen mislukt: $error", color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = { reload++ }, modifier = Modifier.padding(top = 8.dp)) { Text("Opnieuw") }
            }
            else -> {
                Text(
                    if (list.isEmpty()) "Geen apparaten gevonden." else "${list.size} gevonden – kies wat je wilt toevoegen",
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
                LazyColumn(Modifier.fillMaxWidth().height(300.dp)) {
                    items(list, key = { it.address }) { c ->
                        val added = vm.alreadyAdded(c)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(enabled = !added) { if (c.address in chosen) chosen.remove(c.address) else chosen.add(c.address) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(added || c.address in chosen, null, enabled = !added)
                            Icon(c.kind.icon(true), null, Modifier.padding(horizontal = 8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.bodyLarge)
                                Text(if (added) "Al toegevoegd" else c.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (list.isNotEmpty()) {
                    Text("In welke kamer?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (rooms + listOf(defaultRoom)).distinct().forEach { r -> FilterChip(room == r, { room = r }, { Text(r) }) }
                    }
                    OutlinedTextField(room, { room = it }, label = { Text("Kamer") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    Button(
                        enabled = chosen.isNotEmpty(),
                        onClick = { vm.importDevices(list.filter { it.address in chosen }, room); onDone() },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp),
                    ) { Text("Toevoegen (${chosen.size})") }
                }
            }
        }
    }
}

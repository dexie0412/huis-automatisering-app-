package nl.thuis.domotica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.ImportCandidate
import nl.thuis.domotica.Protocol

private data class ImportRequest(val source: Protocol, val items: List<ImportCandidate>, val room: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: HomeViewModel, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(vm.settings.haUrl) }
    var token by remember { mutableStateOf(vm.settings.haToken) }
    var poll by remember { mutableStateOf(vm.settings.pollSeconds.toString()) }
    var hueBridge by remember { mutableStateOf(vm.settings.hueBridge) }
    var goveeKey by remember { mutableStateOf(vm.settings.goveeKey) }
    var solarKey by remember { mutableStateOf(vm.settings.solarEdgeKey) }

    // status/bezig per sectie
    val status = remember { mutableStateOf(mapOf<String, String>()) }
    var working by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf<ImportRequest?>(null) }
    var hueChoices by remember { mutableStateOf<List<String>?>(null) }

    fun current() = vm.settings.copy(
        haUrl = url, haToken = token, pollSeconds = poll.toIntOrNull()?.coerceIn(3, 600) ?: 10,
        hueBridge = hueBridge, goveeKey = goveeKey, solarEdgeKey = solarKey,
    )
    fun setStatus(key: String, text: String?) {
        status.value = if (text == null) status.value - key else status.value + (key to text)
    }
    fun run(key: String, block: suspend () -> Unit) {
        working = key; setStatus(key, null)
        scope.launch { block(); working = null }
    }
    fun importFrom(key: String, source: Protocol, room: String) = run(key) {
        vm.candidates(source, current())
            .onSuccess { importing = ImportRequest(source, it, room) }
            .onFailure { setStatus(key, "Mislukt: ${it.message}") }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---------------- Philips Hue ----------------
        Section("Philips Hue", connected = vm.settings.hueUser.isNotBlank(), busy = working == "hue", status = status.value["hue"]) {
            Text(
                "Bediening via je Hue Bridge in je eigen netwerk. Vul het IP-adres in (of zoek de bridge), " +
                    "druk op de ronde knop op de bridge en tik binnen 30 seconden op \"Koppelen\".",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                hueBridge, { hueBridge = it }, label = { Text("IP-adres bridge, bijv. 192.168.1.20") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = working == null, onClick = {
                    run("hue") {
                        vm.discoverHue()
                            .onSuccess { list ->
                                when (list.size) {
                                    0 -> setStatus("hue", "Geen bridge gevonden. Vul het IP-adres handmatig in (te vinden in de Hue-app).")
                                    1 -> { hueBridge = list[0]; setStatus("hue", "Bridge gevonden: ${list[0]}") }
                                    else -> hueChoices = list
                                }
                            }
                            .onFailure { setStatus("hue", "Zoeken mislukt: ${it.message}") }
                    }
                }) { Text("Zoek bridge") }
                Button(enabled = working == null && hueBridge.isNotBlank(), onClick = {
                    run("hue") { setStatus("hue", vm.pairHue(current())) }
                }) { Text("Koppelen") }
                OutlinedButton(enabled = working == null && vm.settings.hueUser.isNotBlank(), onClick = {
                    importFrom("hue", Protocol.HUE, "Hue")
                }) { Text("Lampen importeren") }
            }
        }

        // ---------------- Govee ----------------
        Section("Govee", connected = vm.settings.goveeKey.isNotBlank(), busy = working == "govee", status = status.value["govee"]) {
            Text(
                "Bediening via de Govee-cloud. Vraag een gratis API-sleutel aan in de Govee Home-app: " +
                    "Profiel → Instellingen (tandwiel) → \"Apply for API Key\". Je krijgt de sleutel per e-mail.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                goveeKey, { goveeKey = it }, label = { Text("Govee API-sleutel") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            Button(enabled = working == null && goveeKey.isNotBlank(), onClick = {
                importFrom("govee", Protocol.GOVEE, "Govee")
            }) { Text("Apparaten importeren") }
            Text(
                "Govee staat maximaal 10.000 verzoeken per dag toe; de status van Govee-lampen wordt daarom hooguit eens per minuut opgehaald.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // ---------------- SolarEdge ----------------
        Section("SolarEdge zonnepanelen", connected = vm.settings.solarEdgeKey.isNotBlank(), busy = working == "solar", status = status.value["solar"]) {
            Text(
                "Log in op monitoring.solaredge.com → Beheer (Admin) → Site-toegang → API-toegang. " +
                    "Accepteer de voorwaarden, genereer een API-sleutel en noteer ook het Site-ID.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                solarKey, { solarKey = it }, label = { Text("SolarEdge API-sleutel") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            Button(enabled = working == null && solarKey.isNotBlank(), onClick = {
                importFrom("solar", Protocol.SOLAREDGE, "Dak")
            }) { Text("Installatie importeren") }
            Text(
                "Werkt importeren niet met een sleutel voor één site? Voeg dan zelf een apparaat toe met verbinding \"SolarEdge\" en vul het Site-ID in. " +
                    "SolarEdge ververst ongeveer elke 15 minuten; de app vraagt hooguit eens per 5 minuten op.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // ---------------- Home Assistant ----------------
        Section("Home Assistant", connected = vm.settings.haToken.isNotBlank(), busy = working == "ha", status = status.value["ha"]) {
            Text(
                "Optioneel. Maak een token aan in Home Assistant via Profiel → Beveiliging → Langlevende toegangstokens.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                url, { url = it }, label = { Text("Adres, bijv. http://192.168.1.10:8123") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            OutlinedTextField(
                token, { token = it }, label = { Text("Toegangstoken") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = working == null, onClick = { run("ha") { setStatus("ha", vm.testHa(current())) } }) { Text("Test & opslaan") }
                OutlinedButton(enabled = working == null, onClick = { importFrom("ha", Protocol.HOME_ASSISTANT, "Home Assistant") }) { Text("Importeren") }
            }
        }

        // ---------------- Algemeen ----------------
        Section("Algemeen", connected = false, busy = false, status = status.value["algemeen"]) {
            OutlinedTextField(
                poll, { poll = it.filter(Char::isDigit) }, label = { Text("Status verversen elke … seconden") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.saveSettings(current()); setStatus("algemeen", "Opgeslagen") }) { Text("Alles opslaan") }
                if (vm.devices.any { it.protocol == Protocol.DEMO }) {
                    OutlinedButton(onClick = { vm.removeDemoDevices() }) { Text("Demo-apparaten verwijderen") }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ook ondersteund", style = MaterialTheme.typography.titleMedium)
                Text(
                    "• Shelly Gen1 en Gen2 / Plus / Pro\n" +
                        "• Tasmota (ook dimmers)\n" +
                        "• Alles met eigen HTTP-URL's (ESPHome, Node-RED, webhooks…)\n\n" +
                        "Tip: houd een apparaat ingedrukt om het te bewerken. Voor Hue, Shelly en Tasmota moet je telefoon op hetzelfde wifi-netwerk zitten.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    importing?.let { req ->
        ImportDialog(req.items, req.room, onDismiss = { importing = null }) { chosen, room ->
            vm.importDevices(chosen, room); importing = null
        }
    }

    hueChoices?.let { list ->
        AlertDialog(
            onDismissRequest = { hueChoices = null },
            title = { Text("Kies je Hue Bridge") },
            text = {
                Column { list.forEach { ip -> TextButton(onClick = { hueBridge = ip; hueChoices = null }) { Text(ip) } } }
            },
            confirmButton = { TextButton(onClick = { hueChoices = null }) { Text("Annuleren") } },
        )
    }
}

@Composable
private fun Section(title: String, connected: Boolean, busy: Boolean, status: String?, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else if (connected) Icon(Icons.Filled.CheckCircle, "Ingesteld", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            content()
            status?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = if (it.startsWith("Mislukt") || it.startsWith("Zoeken mislukt")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) }
        }
    }
}

@Composable
private fun ImportDialog(list: List<ImportCandidate>, defaultRoom: String, onDismiss: () -> Unit, onImport: (List<ImportCandidate>, String) -> Unit) {
    val chosen = remember { mutableStateListOf<String>() }
    var room by remember { mutableStateOf(defaultRoom) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Importeren") },
        text = {
            Column {
                OutlinedTextField(room, { room = it }, label = { Text("In kamer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row {
                    TextButton(onClick = { chosen.clear(); chosen.addAll(list.map { it.address }) }) { Text("Alles") }
                    TextButton(onClick = { chosen.clear() }) { Text("Niets") }
                }
                if (list.isEmpty()) Text("Niets gevonden om te importeren.")
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(list, key = { it.address }) { e ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(e.address in chosen, { c -> if (c) chosen.add(e.address) else chosen.remove(e.address) })
                            Column {
                                Text(e.name, style = MaterialTheme.typography.bodyMedium)
                                Text(e.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = chosen.isNotEmpty(), onClick = { onImport(list.filter { it.address in chosen }, room) }) {
                Text("Importeer (${chosen.size})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuleren") } },
    )
}

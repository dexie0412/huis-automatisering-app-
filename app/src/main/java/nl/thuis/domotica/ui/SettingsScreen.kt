package nl.thuis.domotica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import nl.thuis.domotica.HaEntity
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.Protocol

@Composable
fun SettingsScreen(vm: HomeViewModel, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(vm.settings.haUrl) }
    var token by remember { mutableStateOf(vm.settings.haToken) }
    var poll by remember { mutableStateOf(vm.settings.pollSeconds.toString()) }
    var status by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var entities by remember { mutableStateOf<List<HaEntity>?>(null) }

    fun current() = vm.settings.copy(haUrl = url, haToken = token, pollSeconds = poll.toIntOrNull()?.coerceIn(3, 600) ?: 10)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Home Assistant", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Optioneel. Koppel je Home Assistant om al je lampen, schakelaars, thermostaten en sensoren te bedienen. " +
                        "Maak een token aan in Home Assistant via Profiel → Beveiliging → Langlevende toegangstokens.",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(enabled = !working, onClick = {
                        working = true; status = null
                        scope.launch { status = vm.testHa(current()); working = false }
                    }) { Text("Test & opslaan") }
                    OutlinedButton(enabled = !working, onClick = {
                        working = true; status = null
                        scope.launch {
                            vm.testHa(current())
                            vm.loadHaEntities()
                                .onSuccess { entities = it }
                                .onFailure { status = "Mislukt: ${it.message}" }
                            working = false
                        }
                    }) { Text("Importeren") }
                    if (working) CircularProgressIndicator(Modifier.padding(start = 4.dp).heightIn(max = 24.dp), strokeWidth = 2.dp)
                }
                status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Algemeen", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    poll, { poll = it.filter(Char::isDigit) }, label = { Text("Status verversen elke … seconden") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Button(onClick = { vm.saveSettings(current()); status = "Opgeslagen" }) { Text("Opslaan") }
                if (vm.devices.any { it.protocol == Protocol.DEMO }) {
                    OutlinedButton(onClick = { vm.removeDemoDevices() }) { Text("Demo-apparaten verwijderen") }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ondersteunde apparaten", style = MaterialTheme.typography.titleMedium)
                Text(
                    "• Shelly Gen1 (Shelly 1, 1PM, 2.5, Plug S…)\n" +
                        "• Shelly Gen2 / Plus / Pro\n" +
                        "• Tasmota (ook dimmers)\n" +
                        "• Alles met eigen HTTP-URL's (ESPHome, ESP8266, Node-RED, webhooks…)\n" +
                        "• Home Assistant: lampen, schakelaars, ventilatoren, rolluiken, thermostaten, sensoren, automatiseringen\n\n" +
                        "Tip: houd een apparaat ingedrukt om het te bewerken. Je telefoon moet op hetzelfde (wifi-)netwerk zitten als je apparaten.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    entities?.let { list ->
        ImportDialog(list, onDismiss = { entities = null }) { chosen, room ->
            vm.importHa(chosen, room); entities = null
        }
    }
}

@Composable
private fun ImportDialog(list: List<HaEntity>, onDismiss: () -> Unit, onImport: (List<HaEntity>, String) -> Unit) {
    val chosen = remember { mutableStateListOf<String>() }
    var room by remember { mutableStateOf("Home Assistant") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Entiteiten importeren") },
        text = {
            Column {
                OutlinedTextField(room, { room = it }, label = { Text("In kamer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row {
                    TextButton(onClick = { chosen.clear(); chosen.addAll(list.map { it.entityId }) }) { Text("Alles") }
                    TextButton(onClick = { chosen.clear() }) { Text("Niets") }
                }
                if (list.isEmpty()) Text("Geen ondersteunde entiteiten gevonden.")
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(list, key = { it.entityId }) { e ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(e.entityId in chosen, { c -> if (c) chosen.add(e.entityId) else chosen.remove(e.entityId) })
                            Column {
                                Text(e.name, style = MaterialTheme.typography.bodyMedium)
                                Text("${e.entityId} · ${e.state}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = chosen.isNotEmpty(), onClick = { onImport(list.filter { it.entityId in chosen }, room) }) {
                Text("Importeer (${chosen.size})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuleren") } },
    )
}

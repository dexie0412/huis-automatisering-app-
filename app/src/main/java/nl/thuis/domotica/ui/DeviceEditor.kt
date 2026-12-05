package nl.thuis.domotica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import nl.thuis.domotica.Device
import nl.thuis.domotica.DeviceKind
import nl.thuis.domotica.Protocol

@Composable
fun DeviceEditor(
    initial: Device?, rooms: List<String>, defaultRoom: String?, presetProtocol: Protocol? = null,
    onDismiss: () -> Unit, onSave: (Device) -> Unit, onDelete: (Device) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: defaultRoom ?: rooms.firstOrNull() ?: "Woonkamer") }
    var kind by remember { mutableStateOf(initial?.kind ?: if (presetProtocol == Protocol.SHELLY2 || presetProtocol == Protocol.TASMOTA) DeviceKind.PLUG else DeviceKind.LIGHT) }
    var protocol by remember { mutableStateOf(initial?.protocol ?: presetProtocol ?: Protocol.SHELLY2) }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var channel by remember { mutableStateOf((initial?.channel ?: 0).toString()) }
    var onUrl by remember { mutableStateOf(initial?.onUrl ?: "") }
    var offUrl by remember { mutableStateOf(initial?.offUrl ?: "") }
    var statusUrl by remember { mutableStateOf(initial?.statusUrl ?: "") }
    var statusOnText by remember { mutableStateOf(initial?.statusOnText ?: "") }
    var dimmable by remember { mutableStateOf(initial?.dimmable ?: false) }
    var colorable by remember { mutableStateOf(initial?.colorable ?: false) }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val valid = name.isNotBlank() && when (protocol) {
        Protocol.DEMO -> true
        Protocol.HTTP -> onUrl.isNotBlank() && offUrl.isNotBlank()
        Protocol.GOVEE -> address.isNotBlank() && model.isNotBlank()
        else -> address.isNotBlank()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Apparaat toevoegen" else "Apparaat bewerken") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Naam") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Picker("Kamer", room, rooms.ifEmpty { listOf("Woonkamer", "Keuken", "Slaapkamer") }, { it }, editable = true, onText = { room = it }) { room = it }
                Picker("Soort", kind, DeviceKind.entries, { it.label }) { kind = it }
                Picker("Verbinding", protocol, Protocol.entries, { it.label }) {
                    protocol = it
                    if (it == Protocol.SOLAREDGE) kind = DeviceKind.SOLAR
                    if (it == Protocol.HUE || it == Protocol.GOVEE) kind = DeviceKind.LIGHT
                }
                Text(protocol.hint, style = MaterialTheme.typography.bodySmall)

                when (protocol) {
                    Protocol.DEMO -> {}
                    Protocol.HTTP -> {
                        OutlinedTextField(onUrl, { onUrl = it }, label = { Text("URL voor AAN") }, modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                        OutlinedTextField(offUrl, { offUrl = it }, label = { Text("URL voor UIT") }, modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                        OutlinedTextField(statusUrl, { statusUrl = it }, label = { Text("Status-URL (optioneel)") }, modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                        OutlinedTextField(statusOnText, { statusOnText = it }, label = { Text("Tekst die 'aan' betekent (standaard: on)") },
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        OutlinedTextField(
                            address, { address = it },
                            label = {
                                Text(
                                    when (protocol) {
                                        Protocol.HOME_ASSISTANT -> "Entiteit-ID"
                                        Protocol.HUE -> "Lamp-nummer op de bridge"
                                        Protocol.GOVEE -> "Apparaat-ID"
                                        Protocol.SOLAREDGE -> "Site-ID"
                                        else -> "IP-adres of hostnaam"
                                    },
                                )
                            },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = when (protocol) {
                                    Protocol.HUE, Protocol.SOLAREDGE -> KeyboardType.Number
                                    Protocol.HOME_ASSISTANT, Protocol.GOVEE -> KeyboardType.Text
                                    else -> KeyboardType.Uri
                                },
                            ),
                        )
                        if (protocol == Protocol.GOVEE) {
                            OutlinedTextField(model, { model = it }, label = { Text("Model (SKU), bijv. H6008") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        if (protocol in listOf(Protocol.SHELLY1, Protocol.SHELLY2, Protocol.TASMOTA)) {
                            OutlinedTextField(
                                channel, { channel = it.filter(Char::isDigit) },
                                label = { Text(if (protocol == Protocol.TASMOTA) "Relais (0 = standaard, 1, 2…)" else "Kanaal (meestal 0)") },
                                singleLine = true, modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        }
                    }
                }
                if (kind == DeviceKind.LIGHT && protocol in listOf(Protocol.DEMO, Protocol.HOME_ASSISTANT, Protocol.TASMOTA, Protocol.HUE, Protocol.GOVEE)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Dimbaar", Modifier.weight(1f))
                        Switch(dimmable, { dimmable = it })
                    }
                }
                if (kind == DeviceKind.LIGHT && protocol in listOf(Protocol.DEMO, Protocol.HOME_ASSISTANT, Protocol.HUE, Protocol.GOVEE)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Kleur instelbaar", Modifier.weight(1f))
                        Switch(colorable, { colorable = it })
                    }
                }
                if (initial != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Apparaat verwijderen", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(
                    Device(
                        id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                        name = name.trim(), room = room.trim().ifBlank { "Overig" }, kind = kind, protocol = protocol,
                        address = address.trim(), channel = channel.toIntOrNull() ?: 0,
                        onUrl = onUrl.trim(), offUrl = offUrl.trim(), statusUrl = statusUrl.trim(),
                        statusOnText = statusOnText.trim(), dimmable = dimmable, colorable = colorable, model = model.trim(),
                    ),
                )
            }) { Text("Opslaan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuleren") } },
    )

    if (confirmDelete && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Verwijderen?") },
            text = { Text("\"${initial.name}\" wordt uit de app verwijderd.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(initial) }) { Text("Verwijderen") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annuleren") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Picker(
    label: String, value: T, options: List<T>, text: (T) -> String,
    editable: Boolean = false, onText: (String) -> Unit = {}, onPick: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = text(value),
            onValueChange = { if (editable) onText(it) },
            readOnly = !editable,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(
                if (editable) MenuAnchorType.PrimaryEditable else MenuAnchorType.PrimaryNotEditable,
            ),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(text(o)) }, onClick = { onPick(o); open = false })
            }
        }
    }
}

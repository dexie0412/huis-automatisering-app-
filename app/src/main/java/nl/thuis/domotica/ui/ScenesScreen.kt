package nl.thuis.domotica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.thuis.domotica.Device
import nl.thuis.domotica.DeviceKind
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.Scene

@Composable
fun ScenesScreen(vm: HomeViewModel, modifier: Modifier) {
    var editing by remember { mutableStateOf<Scene?>(null) }
    var creating by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (vm.scenes.isEmpty()) item {
                Text("Met een scène zet je met één tik meerdere apparaten tegelijk aan of uit.", Modifier.padding(8.dp))
            }
            items(vm.scenes, key = { it.id }) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            val on = s.actions.count { it.value }
                            val off = s.actions.size - on
                            Text("$on aan · $off uit", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { editing = s }) { Icon(Icons.Filled.Edit, "Bewerken") }
                        Button(onClick = { vm.runScene(s) }) { Text("Start") }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Scène") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    if (creating || editing != null) {
        SceneEditor(
            initial = editing, devices = vm.devices.filter { it.kind.toggleable },
            onDismiss = { creating = false; editing = null },
            onSave = { vm.saveScene(it); creating = false; editing = null },
            onDelete = { vm.deleteScene(it); editing = null },
        )
    }
}

@Composable
private fun SceneEditor(
    initial: Scene?, devices: List<Device>,
    onDismiss: () -> Unit, onSave: (Scene) -> Unit, onDelete: (Scene) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    val actions = remember { mutableStateMapOf<String, Boolean>().apply { initial?.actions?.let { putAll(it) } } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nieuwe scène" else "Scène bewerken") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, label = { Text("Naam") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Wat moet elk apparaat doen?", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                devices.forEach { d ->
                    HorizontalDivider()
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Text("${d.name} (${d.room})", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val v = actions[d.id]
                            FilterChip(v == null, { actions.remove(d.id) }, { Text("Niets") })
                            FilterChip(v == true, { actions[d.id] = true }, { Text(if (d.kind == DeviceKind.COVER) "Open" else "Aan") })
                            FilterChip(v == false, { actions[d.id] = false }, { Text(if (d.kind == DeviceKind.COVER) "Dicht" else "Uit") })
                        }
                    }
                }
                if (initial != null) {
                    TextButton(onClick = { onDelete(initial) }) { Text("Scène verwijderen", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && actions.isNotEmpty(), onClick = {
                onSave(Scene(id = initial?.id ?: java.util.UUID.randomUUID().toString(), name = name.trim(), actions = actions.toMap()))
            }) { Text("Opslaan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuleren") } },
    )
}

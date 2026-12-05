package nl.thuis.domotica.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

private val sceneColors = listOf(
    0xFF5B6CF0 to 0xFF9A6BFF, 0xFFFF8A4C to 0xFFFFC14D, 0xFF1FA38A to 0xFF67D38C,
    0xFFE0457B to 0xFFFF8FA3, 0xFF2D8CFF to 0xFF5AD1FF, 0xFF6D4C41 to 0xFFB08968,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScenesScreen(vm: HomeViewModel, modifier: Modifier) {
    var editing by remember { mutableStateOf<Scene?>(null) }
    var creating by remember { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(158.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Met één tik", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Scènes", style = MaterialTheme.typography.displaySmall)
                }
                FilledIconButton(onClick = { creating = true }, modifier = Modifier.size(48.dp)) { Icon(Icons.Filled.Add, "Scène toevoegen") }
            }
        }
        if (vm.scenes.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Met een scène zet je met één tik meerdere apparaten tegelijk aan of uit. Tik op + om er een te maken.",
                style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        itemsIndexed(vm.scenes, key = { _, s -> s.id }) { i, s ->
            val (c1, c2) = sceneColors[i % sceneColors.size]
            Box(
                Modifier.fillMaxWidth().height(118.dp).clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(c1), Color(c2))))
                    .combinedClickable(onClick = { vm.runScene(s) }, onLongClick = { editing = s })
                    .padding(16.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(28.dp))
                IconButton(onClick = { editing = s }, modifier = Modifier.align(Alignment.TopEnd).size(32.dp)) {
                    Icon(Icons.Filled.Edit, "Bewerken", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                }
                Column(Modifier.align(Alignment.BottomStart)) {
                    Text(s.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("${s.actions.size} apparaten", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
        if (vm.scenes.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Tik op een scène om hem te starten, houd ingedrukt om te bewerken.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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

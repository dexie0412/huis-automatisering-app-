package nl.thuis.domotica.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Window
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.thuis.domotica.Device
import nl.thuis.domotica.DeviceKind
import nl.thuis.domotica.DeviceState
import nl.thuis.domotica.HomeViewModel
import java.util.Locale

@Composable
fun DevicesScreen(vm: HomeViewModel, modifier: Modifier) {
    var room by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Device?>(null) }
    var creating by remember { mutableStateOf(false) }
    val rooms = vm.rooms
    if (room != null && room !in rooms) room = null
    val list = vm.devices.filter { room == null || it.room.ifBlank { "Overig" } == room }

    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(165.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Summary(vm, room)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        item { FilterChip(selected = room == null, onClick = { room = null }, label = { Text("Alle") }) }
                        items(rooms) { r -> FilterChip(selected = room == r, onClick = { room = r }, label = { Text(r) }) }
                    }
                }
            }
            if (list.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Nog geen apparaten. Tik op \"Apparaat\" om er een toe te voegen, of importeer ze uit Home Assistant via Instellingen.",
                        modifier = Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            items(list, key = { it.id }, span = { d -> GridItemSpan(if (d.kind == DeviceKind.SOLAR) maxLineSpan else 1) }) { d ->
                DeviceCard(d, vm.states[d.id], vm.busy[d.id] == true, vm, onEdit = { editing = d })
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Apparaat") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    if (creating || editing != null) {
        DeviceEditor(
            initial = editing, rooms = rooms, defaultRoom = room,
            onDismiss = { creating = false; editing = null },
            onSave = { vm.saveDevice(it); creating = false; editing = null },
            onDelete = { vm.deleteDevice(it); editing = null },
        )
    }
}

@Composable
private fun Summary(vm: HomeViewModel, room: String?) {
    val ds = vm.devices.filter { room == null || it.room == room }
    val onCount = ds.count { it.kind.toggleable && it.kind != DeviceKind.CLIMATE && it.kind != DeviceKind.COVER && vm.states[it.id]?.on == true }
    val offline = ds.count { vm.states[it.id]?.online == false }
    val solar = ds.filter { it.kind == DeviceKind.SOLAR }.mapNotNull { vm.states[it.id]?.powerW }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    buildString {
                        append(if (onCount == 1) "1 apparaat staat aan" else "$onCount apparaten staan aan")
                        if (offline > 0) append(" · $offline onbereikbaar")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (solar.isNotEmpty()) Text(
                    "☀ Zonnepanelen leveren nu ${power(solar.sum())}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            AssistChip(
                onClick = { vm.allOff(room) },
                label = { Text(if (room == null) "Alles uit" else "Kamer uit") },
                leadingIcon = { Icon(Icons.Filled.PowerSettingsNew, null, Modifier.size(18.dp)) },
            )
        }
    }
}

private fun greeting(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (h) {
        in 6..11 -> "Goedemorgen"
        in 12..17 -> "Goedemiddag"
        in 18..23 -> "Goedenavond"
        else -> "Goedenacht"
    }
}

fun DeviceKind.icon(on: Boolean): ImageVector = when (this) {
    DeviceKind.LIGHT -> if (on) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb
    DeviceKind.PLUG -> Icons.Filled.Power
    DeviceKind.FAN -> Icons.Filled.Air
    DeviceKind.COVER -> Icons.Filled.Window
    DeviceKind.CLIMATE -> Icons.Filled.Thermostat
    DeviceKind.SENSOR -> Icons.Filled.Sensors
    DeviceKind.SOLAR -> Icons.Filled.SolarPower
    DeviceKind.OTHER -> Icons.Filled.DeviceHub
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeviceCard(d: Device, s: DeviceState?, busy: Boolean, vm: HomeViewModel, onEdit: () -> Unit) {
    val on = s?.on == true
    val active = on && d.kind != DeviceKind.SENSOR && d.kind != DeviceKind.SOLAR
    val colors = if (active) CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
    ) else CardDefaults.cardColors()

    Card(
        colors = colors,
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onClick = { if (d.kind.toggleable && d.kind != DeviceKind.CLIMATE) vm.toggle(d) else onEdit() },
            onLongClick = onEdit,
        ),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (active) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Icon(d.kind.icon(on), null, Modifier.padding(8.dp).size(22.dp))
                }
                Spacer(Modifier.weight(1f))
                if (s?.online == false) Icon(Icons.Filled.WifiOff, "Onbereikbaar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                if (d.kind.toggleable && d.kind != DeviceKind.CLIMATE) {
                    Switch(checked = on, onCheckedChange = { vm.setOn(d, it) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(d.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle(d, s), style = MaterialTheme.typography.bodySmall,
                color = if (s?.online == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )

            if (d.kind == DeviceKind.LIGHT && d.dimmable && s?.online != false) {
                var local by remember(s?.brightness) { mutableFloatStateOf((s?.brightness ?: 0).toFloat()) }
                Slider(
                    value = local, onValueChange = { local = it }, valueRange = 0f..100f,
                    onValueChangeFinished = { vm.setBrightness(d, local.toInt()) },
                )
            }
            if (d.kind == DeviceKind.CLIMATE && s?.online != false) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    FilledTonalIconButton(onClick = { vm.changeTarget(d, -0.5) }) { Icon(Icons.Filled.Remove, "Lager") }
                    Text(
                        s?.targetTemp?.let { fmt(it) + "°" } ?: "–",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    FilledTonalIconButton(onClick = { vm.changeTarget(d, 0.5) }) { Icon(Icons.Filled.Add, "Hoger") }
                }
            }
            if (d.kind == DeviceKind.LIGHT && d.colorable && on && s?.online != false) {
                ColorRow(selected = s?.color) { vm.setColor(d, it) }
            }
            if (d.kind == DeviceKind.SOLAR && s?.online != false) SolarInfo(s)
            if (d.kind == DeviceKind.SENSOR) {
                Spacer(Modifier.width(4.dp))
                Text(s?.value ?: "…", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

private fun fmt(v: Double) = String.format(Locale("nl", "NL"), "%.1f", v)

fun power(w: Double) = if (w >= 1000) "${fmt(w / 1000)} kW" else "${w.toInt()} W"

fun energy(wh: Double?) = when {
    wh == null -> "–"
    wh >= 1_000_000 -> "${fmt(wh / 1_000_000)} MWh"
    else -> "${fmt(wh / 1000)} kWh"
}

@Composable
private fun SolarInfo(s: DeviceState?) {
    Column(Modifier.padding(top = 6.dp)) {
        Text(s?.powerW?.let { power(it) } ?: "…", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
        Text("huidig vermogen", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("Vandaag" to s?.energyTodayWh, "Deze maand" to s?.energyMonthWh, "Totaal" to s?.energyTotalWh).forEach { (label, v) ->
                Column(Modifier.weight(1f)) {
                    Text(energy(v), style = MaterialTheme.typography.titleMedium)
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ColorRow(selected: Int?, onPick: (nl.thuis.domotica.ColorChoice) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
        items(nl.thuis.domotica.COLOR_CHOICES) { c ->
            val isSel = selected == c.rgb
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF000000 or c.rgb.toLong()))
                    .border(if (isSel) 3.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onPick(c) },
            )
        }
    }
}

private fun subtitle(d: Device, s: DeviceState?): String {
    if (s == null) return "${d.room} · laden…"
    if (!s.online) return s.error ?: "Onbereikbaar"
    val st = when (d.kind) {
        DeviceKind.SENSOR -> d.room
        DeviceKind.SOLAR -> s.updated?.let { "Bijgewerkt ${it.takeLast(8).take(5)}" } ?: "Zonne-energie"
        DeviceKind.CLIMATE -> "Nu ${s.currentTemp?.let { fmt(it) + "°" } ?: "–"}" + if (s.on == false) " · uit" else ""
        DeviceKind.COVER -> if (s.on == true) "Open" else "Dicht"
        DeviceKind.LIGHT -> when {
            s.on == null -> "Status onbekend"
            s.on && s.brightness != null && d.dimmable -> "Aan · ${s.brightness}%"
            s.on -> "Aan"
            else -> "Uit"
        }
        else -> when (s.on) { true -> "Aan"; false -> "Uit"; null -> "Status onbekend" }
    }
    return if (d.kind == DeviceKind.SENSOR) st else "${d.room} · $st"
}

package nl.thuis.domotica.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.thuis.domotica.Device
import nl.thuis.domotica.DeviceKind
import nl.thuis.domotica.DeviceState
import nl.thuis.domotica.HomeViewModel
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    vm: HomeViewModel, modifier: Modifier, onAdd: () -> Unit, onOpen: (Device) -> Unit,
    onWeather: () -> Unit, onSetPlace: () -> Unit,
) {
    val favorites = vm.devices.filter { it.favorite }
    val byRoom = vm.devices.groupBy { it.room.ifBlank { "Overig" } }.toSortedMap()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(158.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { Header(vm, onAdd) }
        item(span = { GridItemSpan(maxLineSpan) }) { WeatherCard(vm, onWeather, onSetPlace) }
        item(span = { GridItemSpan(maxLineSpan) }) { StatusChips(vm) }

        if (vm.devices.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { EmptyHome(onAdd) }
        }
        if (favorites.isNotEmpty()) {
            section("Favorieten", null, vm)
            tiles(favorites, vm, onOpen, keyPrefix = "fav-")
        }
        byRoom.forEach { (room, list) ->
            section(room, list, vm)
            tiles(list, vm, onOpen, keyPrefix = "")
        }
    }
}

@Composable
private fun Header(vm: HomeViewModel, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                greeting() + (vm.account?.name?.substringBefore(' ')?.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""),
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Thuis", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Normal)
        }
        if (vm.refreshing) CircularProgressIndicator(Modifier.padding(12.dp).size(22.dp), strokeWidth = 2.dp)
        else IconButton(onClick = { vm.refresh() }) { Icon(Icons.Filled.Refresh, "Vernieuwen") }
        FilledIconButton(onClick = onAdd, modifier = Modifier.size(48.dp)) { Icon(Icons.Filled.Add, "Apparaat toevoegen") }
    }
}

@Composable
private fun StatusChips(vm: HomeViewModel) {
    val states = vm.states
    val lightsOn = vm.devices.count { it.kind == DeviceKind.LIGHT && states[it.id]?.on == true }
    val solar = vm.devices.filter { it.kind == DeviceKind.SOLAR }.mapNotNull { states[it.id]?.powerW }
    val climate = vm.devices.firstOrNull { it.kind == DeviceKind.CLIMATE }?.let { states[it.id] }
    val offline = vm.devices.count { states[it.id]?.online == false }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
        item {
            StatusChip(
                Icons.Outlined.Lightbulb,
                if (lightsOn == 0) "Lampen uit" else if (lightsOn == 1) "1 lamp aan" else "$lightsOn lampen aan",
            ) {}
        }
        if (solar.isNotEmpty()) item { StatusChip(Icons.Filled.SolarPower, power(solar.sum())) {} }
        climate?.currentTemp?.let { t -> item { StatusChip(Icons.Filled.Thermostat, "Binnen ${fmt(t)}°") {} } }
        if (offline > 0) item { StatusChip(Icons.Filled.WifiOff, "$offline offline", error = true) {} }
        item { StatusChip(Icons.Filled.PowerSettingsNew, "Alles uit") { vm.allOff(null) } }
    }
}

@Composable
private fun StatusChip(icon: ImageVector, text: String, error: Boolean = false, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(text) },
        leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) },
        shape = RoundedCornerShape(50),
        colors = if (error) AssistChipDefaults.assistChipColors(
            labelColor = MaterialTheme.colorScheme.error, leadingIconContentColor = MaterialTheme.colorScheme.error,
        ) else AssistChipDefaults.assistChipColors(),
    )
}

private fun LazyGridScope.section(title: String, roomDevices: List<Device>?, vm: HomeViewModel) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "section-$title-${roomDevices == null}") {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (roomDevices != null && roomDevices.any { it.tapToggles && it.kind != DeviceKind.COVER && vm.states[it.id]?.on == true }) {
                TextButton(onClick = { vm.allOff(title) }) { Text("Alles uit") }
            }
        }
    }
}

private fun LazyGridScope.tiles(list: List<Device>, vm: HomeViewModel, onOpen: (Device) -> Unit, keyPrefix: String) {
    items(list, key = { keyPrefix + it.id }, span = { d -> GridItemSpan(if (d.kind == DeviceKind.SOLAR) maxLineSpan else 1) }) { d ->
        if (d.kind == DeviceKind.SOLAR) SolarTile(d, vm.states[d.id]) { onOpen(d) }
        else DeviceTile(d, vm.states[d.id], vm, onOpen)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DeviceTile(d: Device, s: DeviceState?, vm: HomeViewModel, onOpen: (Device) -> Unit) {
    val on = s?.on == true && s.online
    val light = d.kind == DeviceKind.LIGHT
    val active = on && d.kind != DeviceKind.SENSOR
    val canDrag = light && d.dimmable && s?.online != false

    var drag by remember { mutableStateOf<Float?>(null) }
    val brightnessNow = if (on) ((s?.brightness ?: 100) / 100f) else 0f
    val current by rememberUpdatedState(brightnessNow)
    val fill = drag ?: if (active) (if (canDrag) brightnessNow.coerceAtLeast(0.08f) else 1f) else 0f

    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = activeContainer(light)
    val content = if (active || (drag ?: 0f) > 0f) activeContent(light) else MaterialTheme.colorScheme.onSurface

    Box(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(base)
            .then(
                if (canDrag) Modifier.pointerInput(d.id) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag = current },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            drag = ((drag ?: 0f) + amount / size.width).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            drag?.let { vm.setBrightness(d, (it * 100).roundToInt()) }
                            drag = null
                        },
                        onDragCancel = { drag = null },
                    )
                } else Modifier,
            )
            .combinedClickable(
                onClick = { if (d.tapToggles) vm.toggle(d) else onOpen(d) },
                onLongClick = { onOpen(d) },
            ),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(accent))
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(d.kind.icon(on), null, tint = content, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    d.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    color = content, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    drag?.let { "${(it * 100).roundToInt()}%" } ?: statusText(d, s),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (s?.online == false) MaterialTheme.colorScheme.error else content.copy(alpha = 0.8f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SolarTile(d: Device, s: DeviceState?, onOpen: () -> Unit) {
    val producing = (s?.powerW ?: 0.0) > 0
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(if (producing) activeContainer(true) else MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(onClick = onOpen, onLongClick = onOpen)
            .padding(16.dp),
    ) {
        val c = if (producing) activeContent(true) else MaterialTheme.colorScheme.onSurface
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SolarPower, null, tint = c, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Text(d.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c, modifier = Modifier.weight(1f))
                if (s?.online == false) Text(s.error ?: "Offline", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1.3f)) {
                    Text(s?.powerW?.let { power(it) } ?: "…", style = MaterialTheme.typography.headlineMedium, color = c)
                    Text("nu", style = MaterialTheme.typography.bodySmall, color = c.copy(alpha = 0.8f))
                }
                Column(Modifier.weight(1f)) {
                    Text(energy(s?.energyTodayWh), style = MaterialTheme.typography.titleMedium, color = c)
                    Text("vandaag", style = MaterialTheme.typography.bodySmall, color = c.copy(alpha = 0.8f))
                }
                Column(Modifier.weight(1f)) {
                    Text(energy(s?.energyMonthWh), style = MaterialTheme.typography.titleMedium, color = c)
                    Text("deze maand", style = MaterialTheme.typography.bodySmall, color = c.copy(alpha = 0.8f))
                }
            }
        }
    }
}

@Composable
private fun EmptyHome(onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Lightbulb, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text("Nog geen apparaten", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
        Text(
            "Voeg je lampen, stekkers en zonnepanelen toe.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        FilledIconButton(onClick = onAdd, modifier = Modifier.size(56.dp)) { Icon(Icons.Filled.Add, "Apparaat toevoegen") }
    }
}

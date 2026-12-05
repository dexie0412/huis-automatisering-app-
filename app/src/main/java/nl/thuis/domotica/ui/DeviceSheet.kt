package nl.thuis.domotica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.thuis.domotica.COLOR_CHOICES
import nl.thuis.domotica.Device
import nl.thuis.domotica.DeviceKind
import nl.thuis.domotica.DeviceState
import nl.thuis.domotica.HomeViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceSheet(d: Device, vm: HomeViewModel, onDismiss: () -> Unit, onEdit: () -> Unit) {
    val s = vm.states[d.id]
    val on = s?.on == true
    val light = d.kind == DeviceKind.LIGHT

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            // kop
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape)
                        .background(if (on && d.kind != DeviceKind.SENSOR) activeContainer(light) else MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(d.kind.icon(on), null, tint = if (on) activeContent(light) else MaterialTheme.colorScheme.onSurface)
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(d.name, style = MaterialTheme.typography.headlineSmall)
                    Text("${d.room} · ${d.protocol.label}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { vm.toggleFavorite(d) }) {
                    Icon(if (d.favorite) Icons.Filled.Star else Icons.Outlined.StarOutline, "Favoriet",
                        tint = if (d.favorite) Color(0xFFF2B600) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Bewerken") }
            }

            if (s?.online == false) {
                Text(s.error ?: "Offline", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
            }
            Spacer(Modifier.height(20.dp))

            when (d.kind) {
                DeviceKind.CLIMATE -> ClimateControls(d, s, vm)
                DeviceKind.SOLAR -> SolarDetails(s)
                DeviceKind.SENSOR -> {
                    Text(s?.value ?: "…", style = MaterialTheme.typography.displayMedium)
                    Text("huidige waarde", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DeviceKind.COVER -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(onClick = { vm.setOn(d, true) }, modifier = Modifier.weight(1f).height(56.dp)) { Text("Openen") }
                    FilledTonalButton(onClick = { vm.setOn(d, false) }, modifier = Modifier.weight(1f).height(56.dp)) { Text("Sluiten") }
                }
                else -> {
                    if (light && d.dimmable) {
                        BigBrightness(on, s?.brightness ?: 0) { vm.setBrightness(d, it) }
                        Spacer(Modifier.height(16.dp))
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { vm.setOn(d, !on) }.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (on) "Aan" else "Uit", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Switch(checked = on, onCheckedChange = { vm.setOn(d, it) })
                    }
                    if (light && d.colorable) {
                        Text("Kleur", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            COLOR_CHOICES.forEach { c ->
                                val sel = s?.color == c.rgb
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
                                    Box(
                                        Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF000000 or c.rgb.toLong()))
                                            .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                            .clickable { vm.setColor(d, c) },
                                    )
                                    Text(c.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Grote helderheidsbalk: veeg of tik om in te stellen. */
@Composable
private fun BigBrightness(on: Boolean, brightness: Int, onSet: (Int) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val now = if (on) brightness.coerceIn(0, 100) / 100f else 0f
    val current by rememberUpdatedState(now)
    val shown = drag ?: now
    Box(
        Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = current },
                    onHorizontalDrag = { ch, dx -> ch.consume(); drag = ((drag ?: 0f) + dx / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { drag?.let { onSet((it * 100).roundToInt()) }; drag = null },
                    onDragCancel = { drag = null },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { pos -> onSet((pos.x / size.width * 100).roundToInt().coerceIn(1, 100)) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(shown).background(activeContainer(true)))
        Text(
            "${(shown * 100).roundToInt()}%", fontSize = 30.sp, fontWeight = FontWeight.Medium,
            color = if (shown > 0.2f) activeContent(true) else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 24.dp),
        )
    }
}

@Composable
private fun ClimateControls(d: Device, s: DeviceState?, vm: HomeViewModel) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(200.dp).clip(CircleShape).border(10.dp, activeContainer(false), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Ingesteld", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(s?.targetTemp?.let { fmt(it) + "°" } ?: "–", fontSize = 52.sp, fontWeight = FontWeight.Light)
                Text("Binnen ${s?.currentTemp?.let { fmt(it) + "°" } ?: "–"}", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            FilledTonalIconButton(onClick = { vm.changeTarget(d, -0.5) }, modifier = Modifier.size(64.dp)) { Icon(Icons.Filled.Remove, "Lager") }
            FilledTonalIconButton(onClick = { vm.changeTarget(d, 0.5) }, modifier = Modifier.size(64.dp)) { Icon(Icons.Filled.Add, "Hoger") }
        }
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Verwarming ${if (s?.on == false) "uit" else "aan"}", modifier = Modifier.padding(end = 12.dp))
            Switch(checked = s?.on != false, onCheckedChange = { vm.setOn(d, it) })
        }
    }
}

@Composable
private fun SolarDetails(s: DeviceState?) {
    Text(s?.powerW?.let { power(it) } ?: "…", style = MaterialTheme.typography.displayMedium)
    Text("huidig vermogen", color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("Vandaag" to s?.energyTodayWh, "Deze maand" to s?.energyMonthWh, "Totaal" to s?.energyTotalWh).forEach { (label, v) ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(14.dp),
            ) {
                Text(energy(v), style = MaterialTheme.typography.titleMedium)
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    s?.updated?.let { Text("Bijgewerkt: $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp)) }
}

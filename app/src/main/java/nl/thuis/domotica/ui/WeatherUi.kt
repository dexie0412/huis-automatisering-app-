package nl.thuis.domotica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.Place
import nl.thuis.domotica.Weather
import nl.thuis.domotica.WeatherCodes
import nl.thuis.domotica.WeatherCodes.Mood
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val nl = Locale("nl", "NL")
private val hourFmt = DateTimeFormatter.ofPattern("HH:mm", nl)
private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", nl)

fun deg(v: Double) = "${v.roundToInt()}°"

private fun moodColors(m: Mood): List<Color> = when (m) {
    Mood.CLEAR -> listOf(Color(0xFF3D8BFD), Color(0xFF7CC4FF))
    Mood.CLOUDY -> listOf(Color(0xFF6F86A6), Color(0xFFA7B8CE))
    Mood.RAIN -> listOf(Color(0xFF4B5D78), Color(0xFF7E92AE))
    Mood.SNOW -> listOf(Color(0xFF8AA6C4), Color(0xFFC9D9EA))
    Mood.STORM -> listOf(Color(0xFF3B3552), Color(0xFF6A5A8C))
    Mood.FOG -> listOf(Color(0xFF8A939E), Color(0xFFB9C1CA))
    Mood.NIGHT -> listOf(Color(0xFF1C2541), Color(0xFF3A4A7A))
}

/** Weerkaart op het startscherm. */
@Composable
fun WeatherCard(vm: HomeViewModel, onOpen: () -> Unit, onSetPlace: () -> Unit) {
    val w = vm.weather
    val shape = RoundedCornerShape(24.dp)
    if (vm.settings.weatherLat == null) {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onSetPlace).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🌤️", fontSize = 32.sp)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Weer bij jou thuis", style = MaterialTheme.typography.titleMedium)
                Text("Tik om je woonplaats in te vullen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    if (w == null) {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { vm.refreshWeather() }.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (vm.weatherLoading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text("🌡️", fontSize = 28.sp)
            Text(
                when {
                    vm.weatherLoading -> "Weer in ${vm.settings.weatherPlace} ophalen…"
                    vm.weatherError != null -> "Weer niet beschikbaar (${vm.weatherError}). Tik om opnieuw te proberen."
                    else -> "Weer in ${vm.settings.weatherPlace}"
                },
                modifier = Modifier.padding(start = 14.dp),
            )
        }
        return
    }

    val white = Color.White
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(moodColors(WeatherCodes.mood(w.code, w.isDay))))
            .clickable(onClick = onOpen).padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(w.place, style = MaterialTheme.typography.titleSmall, color = white.copy(alpha = 0.9f))
                Text(deg(w.temp), fontSize = 52.sp, fontWeight = FontWeight.Light, color = white, lineHeight = 56.sp)
                Text(WeatherCodes.describe(w.code), style = MaterialTheme.typography.titleMedium, color = white)
            }
            Text(WeatherCodes.emoji(w.code, w.isDay), fontSize = 64.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            w.today?.let { Text("↑ ${deg(it.max)}  ↓ ${deg(it.min)}", color = white, style = MaterialTheme.typography.bodyMedium) }
            w.today?.rainChance?.let { Text("💧 $it%", color = white, style = MaterialTheme.typography.bodyMedium) }
            w.windKmh?.let { k -> Text("💨 ${k.roundToInt()} km/u ${w.windDir?.let { WeatherCodes.compass(it) } ?: ""}", color = white, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** Uitgebreid weerbericht. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherSheet(vm: HomeViewModel, onDismiss: () -> Unit, onChangePlace: () -> Unit) {
    val w = vm.weather ?: return
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(w.place, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onChangePlace) { Text("Wijzigen") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(WeatherCodes.emoji(w.code, w.isDay), fontSize = 56.sp)
                Column(Modifier.padding(start = 16.dp)) {
                    Text(deg(w.temp), fontSize = 48.sp, fontWeight = FontWeight.Light)
                    Text(WeatherCodes.describe(w.code), style = MaterialTheme.typography.titleMedium)
                }
            }

            // details
            val today = w.today
            val details = buildList {
                w.feels?.let { add("Voelt als" to deg(it)) }
                w.humidity?.let { add("Luchtvochtigheid" to "$it%") }
                w.windKmh?.let { k -> add("Wind" to "${k.roundToInt()} km/u ${w.windDir?.let { WeatherCodes.compass(it) } ?: ""} · Bft ${WeatherCodes.beaufort(k)}") }
                today?.rainMm?.let { add("Neerslag vandaag" to "${fmt(it)} mm") }
                today?.uv?.let { add("UV-index" to fmt(it)) }
                if (today?.sunrise != null && today.sunset != null) add("Zon op / onder" to "${today.sunrise.format(hourFmt)} / ${today.sunset.format(hourFmt)}")
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                details.forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(k, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(v, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // per uur
            if (w.hours.isNotEmpty()) {
                Text("Komende 24 uur", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(w.hours) { h ->
                        Column(
                            Modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(if (h == w.hours.first()) "Nu" else h.time.format(hourFmt), style = MaterialTheme.typography.labelMedium)
                            Text(WeatherCodes.emoji(h.code, h.day), fontSize = 24.sp, modifier = Modifier.padding(vertical = 4.dp))
                            Text(deg(h.temp), fontWeight = FontWeight.Medium)
                            Text(h.rainChance?.takeIf { it > 0 }?.let { "$it%" } ?: " ", style = MaterialTheme.typography.labelSmall, color = Color(0xFF3D7BD9))
                        }
                    }
                }
            }

            // per dag
            if (w.days.isNotEmpty()) {
                Text("Komende dagen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
                val lo = w.days.minOf { it.min }
                val hi = w.days.maxOf { it.max }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    w.days.forEach { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(dayName(d.date), modifier = Modifier.width(92.dp))
                            Text(WeatherCodes.emoji(d.code), fontSize = 22.sp, modifier = Modifier.width(36.dp))
                            Text(d.rainChance?.takeIf { it > 0 }?.let { "$it%" } ?: "", style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF3D7BD9), modifier = Modifier.width(36.dp))
                            Text(deg(d.min), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(34.dp))
                            TempBar(d.min, d.max, lo, hi, Modifier.weight(1f))
                            Text(deg(d.max), fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 8.dp).width(34.dp))
                        }
                    }
                }
            }
            Text(
                "Weergegevens: Open-Meteo.com", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun TempBar(min: Double, max: Double, lo: Double, hi: Double, modifier: Modifier) {
    val range = (hi - lo).coerceAtLeast(1.0)
    val start = ((min - lo) / range).toFloat()
    val end = ((max - lo) / range).toFloat().coerceAtLeast(start + 0.05f)
    Box(modifier.height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxHeight().fillMaxWidth()) {
            if (start > 0f) Spacer(Modifier.weight(start))
            Box(
                Modifier.weight(end - start).fillMaxHeight().clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF5AB0FF), Color(0xFFFFB347)))),
            )
            if (end < 1f) Spacer(Modifier.weight(1f - end))
        }
    }
}

private fun dayName(d: LocalDate): String = when (d) {
    LocalDate.now() -> "Vandaag"
    LocalDate.now().plusDays(1) -> "Morgen"
    else -> d.format(dayFmt)
}

/** Zoek en kies je woonplaats. */
@Composable
fun PlaceDialog(vm: HomeViewModel, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(vm.settings.weatherPlace) }
    var results by remember { mutableStateOf<List<Place>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun search() {
        if (query.isBlank()) return
        busy = true; error = null
        scope.launch {
            vm.searchPlaces(query)
                .onSuccess { results = it; if (it.isEmpty()) error = "Geen plaats gevonden met die naam" }
                .onFailure { error = "Zoeken mislukt: ${it.message}" }
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Je woonplaats") },
        text = {
            Column {
                OutlinedTextField(
                    query, { query = it }, label = { Text("Plaatsnaam") }, placeholder = { Text("bijv. Utrecht") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { search() }),
                    trailingIcon = {
                        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else TextButton(onClick = { search() }) { Text("Zoek") }
                    },
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
                    results.orEmpty().forEach { p ->
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { vm.setPlace(p); onDismiss() }.padding(12.dp),
                        ) {
                            Text(p.name, style = MaterialTheme.typography.bodyLarge)
                            Text(p.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Sluiten") } },
    )
}

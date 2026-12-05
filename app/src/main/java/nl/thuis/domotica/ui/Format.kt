package nl.thuis.domotica.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Window
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.ui.graphics.vector.ImageVector
import nl.thuis.domotica.Device
import nl.thuis.domotica.DeviceKind
import nl.thuis.domotica.DeviceState
import java.util.Locale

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

/** Kan met één tik aan/uit (tegel-tik schakelt i.p.v. het paneel te openen). */
val Device.tapToggles get() = kind.toggleable && kind != DeviceKind.CLIMATE

fun fmt(v: Double) = String.format(Locale("nl", "NL"), "%.1f", v)

fun power(w: Double) = if (w >= 1000) "${fmt(w / 1000)} kW" else "${w.toInt()} W"

fun energy(wh: Double?) = when {
    wh == null -> "–"
    wh >= 1_000_000 -> "${fmt(wh / 1_000_000)} MWh"
    else -> "${fmt(wh / 1000)} kWh"
}

fun greeting(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 6..11 -> "Goedemorgen"
    in 12..17 -> "Goedemiddag"
    in 18..23 -> "Goedenavond"
    else -> "Goedenacht"
}

fun statusText(d: Device, s: DeviceState?): String {
    if (s == null) return "Laden…"
    if (!s.online) return s.error ?: "Offline"
    return when (d.kind) {
        DeviceKind.SENSOR -> s.value ?: "–"
        DeviceKind.SOLAR -> s.powerW?.let { power(it) } ?: "–"
        DeviceKind.CLIMATE -> buildString {
            append(s.currentTemp?.let { fmt(it) + "°" } ?: "–")
            if (s.on == false) append(" · uit") else s.targetTemp?.let { append(" → ${fmt(it)}°") }
        }
        DeviceKind.COVER -> if (s.on == true) "Open" else "Dicht"
        DeviceKind.LIGHT -> when {
            s.on == null -> "Onbekend"
            s.on && s.brightness != null && d.dimmable -> "${s.brightness}%"
            s.on -> "Aan"
            else -> "Uit"
        }
        else -> when (s.on) { true -> "Aan"; false -> "Uit"; null -> "Onbekend" }
    }
}

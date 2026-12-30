package nl.thuis.domotica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import nl.thuis.domotica.BuildConfig
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.Protocol

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: HomeViewModel, modifier: Modifier, onAdd: () -> Unit, onSetPlace: () -> Unit) {
    var poll by remember(vm.settings.pollSeconds) { mutableStateOf(vm.settings.pollSeconds.toString()) }
    var confirm by remember { mutableStateOf<Brand?>(null) }
    var changePw by remember { mutableStateOf(false) }
    var wipe by remember { mutableStateOf(false) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Instellingen", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 36.dp, bottom = 8.dp))

        vm.account?.let { a ->
            SectionTitle("Account")
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Text(a.name.take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(a.name, style = MaterialTheme.typography.titleMedium)
                        Text(a.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp),
                ) {
                    OutlinedButton(onClick = { vm.logout() }) { Text("Uitloggen") }
                    OutlinedButton(onClick = { changePw = true }) { Text("Wachtwoord wijzigen") }
                    TextButton(onClick = { wipe = true }) { Text("Alles wissen", color = MaterialTheme.colorScheme.error) }
                }
            }
        }

        SectionTitle("Koppelingen")
        listOf(Brand.HUE, Brand.GOVEE, Brand.SOLAREDGE, Brand.HOME_ASSISTANT).forEach { b ->
            val connected = vm.isConnected(b.protocol)
            val count = vm.devices.count { it.protocol == b.protocol }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { if (!connected) onAdd() }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Color(b.color)), contentAlignment = Alignment.Center) {
                    Icon(b.icon, null, tint = Color.White)
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(b.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            !connected -> "Niet gekoppeld"
                            b == Brand.HUE -> "Bridge ${vm.settings.hueBridge} · $count apparaten"
                            else -> "Gekoppeld · $count apparaten"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (connected) TextButton(onClick = { confirm = b }) { Text("Ontkoppelen") }
            }
        }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text("  Apparaat of koppeling toevoegen")
        }

        SectionTitle("Weer")
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onSetPlace).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🌤️", style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("Woonplaats", style = MaterialTheme.typography.titleMedium)
                Text(
                    vm.settings.weatherPlace.ifBlank { "Nog niet ingesteld" }, style = MaterialTheme.typography.bodySmall,
                    color = if (vm.settings.weatherPlace.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                )
            }
            TextButton(onClick = onSetPlace) { Text(if (vm.settings.weatherPlace.isBlank()) "Instellen" else "Wijzigen") }
        }

        SectionTitle("Algemeen")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                poll, { poll = it.filter(Char::isDigit) }, label = { Text("Status verversen elke … seconden") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Button(onClick = { vm.saveSettings(vm.settings.copy(pollSeconds = poll.toIntOrNull()?.coerceIn(3, 600) ?: 10)) }) { Text("Opslaan") }
            if (vm.devices.any { it.protocol == Protocol.DEMO }) {
                OutlinedButton(onClick = { vm.removeDemoDevices() }) { Text("Demo-apparaten verwijderen") }
            }
        }

        SectionTitle("Over")
        Text(
            "Thuis ${BuildConfig.VERSION_NAME}\n" +
                "Tik op een tegel om iets aan of uit te zetten, veeg over een lamp om te dimmen en houd een tegel ingedrukt voor alle bediening.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }

    if (changePw) ChangePasswordDialog(vm) { changePw = false }
    if (wipe) {
        AlertDialog(
            onDismissRequest = { wipe = false },
            title = { Text("Alles wissen?") },
            text = { Text("Je account, apparaten, koppelingen (ook API-sleutels) en scènes worden van deze telefoon verwijderd. Dit kun je niet ongedaan maken.") },
            confirmButton = { TextButton(onClick = { wipe = false; vm.resetAll() }) { Text("Alles wissen", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { wipe = false }) { Text("Annuleren") } },
        )
    }

    confirm?.let { b ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("${b.title} ontkoppelen?") },
            text = { Text("Je apparaten blijven in de lijst staan, maar zijn niet meer te bedienen tot je opnieuw koppelt via +.") },
            confirmButton = { TextButton(onClick = { vm.disconnect(b.protocol); confirm = null }) { Text("Ontkoppelen") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Annuleren") } },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
}


@Composable
private fun ChangePasswordDialog(vm: HomeViewModel, onDone: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Wachtwoord wijzigen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("Huidig wachtwoord", old) { v: String -> old = v },
                    Triple("Nieuw wachtwoord", new) { v: String -> new = v },
                    Triple("Herhaal nieuw wachtwoord", repeat) { v: String -> repeat = v },
                ).forEach { (label, value, set) ->
                    OutlinedTextField(
                        value, set, label = { Text(label) }, singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = vm.changePassword(old, new, repeat)
                if (error == null) onDone()
            }) { Text("Opslaan") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Annuleren") } },
    )
}

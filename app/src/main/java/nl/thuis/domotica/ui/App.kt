package nl.thuis.domotica.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import nl.thuis.domotica.Device
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.Protocol

private data class Tab(val title: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab("Thuis", Icons.Outlined.Home, Icons.Filled.Home),
    Tab("Scènes", Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    Tab("Instellingen", Icons.Outlined.Settings, Icons.Filled.Settings),
)

@Composable
fun ThuisApp(vm: HomeViewModel) {
    if (!vm.loggedIn) {
        AuthFlow(vm)
        return
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    var sheetId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Device?>(null) }
    var adding by remember { mutableStateOf(false) }
    var manualProtocol by remember { mutableStateOf<Protocol?>(null) }
    var weatherOpen by remember { mutableStateOf(false) }
    var placeOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(if (tab == i) t.selectedIcon else t.icon, null) }, label = { Text(t.title) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        val m = Modifier.padding(pad)
        when (tab) {
            0 -> HomeScreen(
                vm, m, onAdd = { adding = true }, onOpen = { sheetId = it.id },
                onWeather = { weatherOpen = true }, onSetPlace = { placeOpen = true },
            )
            1 -> ScenesScreen(vm, m)
            else -> SettingsScreen(vm, m, onAdd = { adding = true }, onSetPlace = { placeOpen = true })
        }
    }

    vm.device(sheetId)?.let { d ->
        DeviceSheet(d, vm, onDismiss = { sheetId = null }, onEdit = { sheetId = null; editing = d })
    }

    if (weatherOpen) WeatherSheet(vm, onDismiss = { weatherOpen = false }, onChangePlace = { weatherOpen = false; placeOpen = true })
    if (placeOpen) PlaceDialog(vm, onDismiss = { placeOpen = false })

    if (adding) {
        AddDeviceFlow(vm, onClose = { adding = false }, onManual = { p -> adding = false; manualProtocol = p })
    }

    if (editing != null || manualProtocol != null) {
        DeviceEditor(
            initial = editing, rooms = vm.rooms, defaultRoom = null, presetProtocol = manualProtocol,
            onDismiss = { editing = null; manualProtocol = null },
            onSave = { vm.saveDevice(it); editing = null; manualProtocol = null },
            onDelete = { vm.deleteDevice(it); editing = null },
        )
    }
}

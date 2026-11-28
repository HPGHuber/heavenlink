package one.heavenlink.app

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Navy = Color(0xFF101C2B)
private val Panel = Color(0xFF1D3045)
private val Sky = Color(0xFF80D8FF)

class MainActivity : ComponentActivity() {
    private val found = mutableStateListOf<BluetoothDevice>()
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == BluetoothDevice.ACTION_FOUND) {
                val device = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                             else @Suppress("DEPRECATION") (intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice)
                if (device != null && found.none { safeAddress(it) == safeAddress(device) }) found.add(device)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, IntentFilter(BluetoothDevice.ACTION_FOUND), Context.RECEIVER_EXPORTED)
        else { @Suppress("DEPRECATION") registerReceiver(receiver, IntentFilter(BluetoothDevice.ACTION_FOUND)) }
        setContent { HeavenLinkScreen(found) { startClassicDiscovery() } }
    }

    private fun startClassicDiscovery() {
        val adapter = (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).adapter ?: return
        if (!hasBluetoothPermissions()) return
        found.clear()
        try { if (adapter.isDiscovering) adapter.cancelDiscovery(); adapter.startDiscovery() } catch (_: SecurityException) { }
    }

    private fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= 31) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        try { unregisterReceiver(receiver) } catch (_: Exception) { }
        super.onDestroy()
    }
}

@Suppress("MissingPermission")
private fun safeAddress(device: BluetoothDevice): String = try { device.address } catch (_: SecurityException) { "" }
@Suppress("MissingPermission")
private fun safeName(device: BluetoothDevice): String = try { device.name ?: "Unknown device" } catch (_: SecurityException) { "Bluetooth device" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeavenLinkScreen(discovered: List<BluetoothDevice>, onScan: () -> Unit) {
    val context = LocalContext.current
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val adapter = manager.adapter
    var permissionGranted by remember { mutableStateOf(false) }
    var bluetoothOn by remember { mutableStateOf(false) }
    var paired by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var favorites by remember { mutableStateOf(context.getSharedPreferences("heavenlink", Context.MODE_PRIVATE).getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    fun toggleFavorite(address: String) {
        favorites = if (favorites.contains(address)) favorites - address else favorites + address
        context.getSharedPreferences("heavenlink", Context.MODE_PRIVATE).edit().putStringSet("favorites", favorites).apply()
    }
    var status by remember { mutableStateOf("Ready to connect") }
    var mediaTitle by remember { mutableStateOf("No active media session") }
    var mediaApp by remember { mutableStateOf("") }

    val permissions = remember {
        if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permissionGranted = result.values.all { it }
        if (permissionGranted) { refreshBluetooth(adapter) { bluetoothOn = it; paired = getBonded(adapter) }; onScan() }
    }

    fun refreshMedia() {
        val controller = HeavenNotificationListener.activeControllers.firstOrNull()
        mediaTitle = controller?.metadata?.description?.toString() ?: "No active media session"
        mediaApp = controller?.packageName ?: ""
    }

    LaunchedEffect(Unit) {
        permissionGranted = permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (permissionGranted) refreshBluetooth(adapter) { bluetoothOn = it; paired = getBonded(adapter) }
        refreshMedia()
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Sky, background = Navy, surface = Panel)) {
        Scaffold(containerColor = Navy, topBar = {
            TopAppBar(
                title = { Column { Text("HEAVENLINK", fontWeight = FontWeight.Black, letterSpacing = 2.sp); Text("YOUR UNIVERSAL AUDIO CONNECTION", fontSize = 9.sp, color = Color.LightGray) } },
                actions = { IconButton(onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }) { Icon(Icons.Default.Settings, "Bluetooth settings", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy, titleContentColor = Color.White)
            )
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Text("WELCOME TO HEAVENLINK", color = Sky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Sound, connected.", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("Find your devices. Choose your sound.", color = Color.LightGray)
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Bluetooth, null, tint = Sky); Spacer(Modifier.width(8.dp)); Text("CONNECTION STATUS", color = Color.White, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); Text(if (bluetoothOn) "ON" else "OFF", color = if (bluetoothOn) Sky else Color.LightGray) }
                            Text(status, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { if (!permissionGranted) permissionLauncher.launch(permissions) else onScan() }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(6.dp)); Text("Find devices") }
                                OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }, modifier = Modifier.weight(1f)) { Text("System pairing") }
                            }
                            if (!permissionGranted) Text("Bluetooth permission is needed to discover nearby devices.", color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }
                item { SectionTitle("PAIRED DEVICES") }
                if (paired.isEmpty()) item { EmptyHint("No paired devices yet. Use System pairing to connect your headphones or speakers.") }
                items(paired, key = { safeAddress(it) }) { device ->
                    DeviceRow(safeName(device), "Paired · ${safeAddress(device)}", favorites.contains(safeAddress(device)), { toggleFavorite(safeAddress(device)) }, { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) })
                }
                item { SectionTitle("NEARBY DEVICES") }
                if (discovered.isEmpty()) item { EmptyHint("Tap Find devices to scan. Pairing is completed securely in Android settings.") }
                items(discovered, key = { safeAddress(it) }) { device ->
                    DeviceRow(safeName(device), "Nearby · ${safeAddress(device)}", favorites.contains(safeAddress(device)), { toggleFavorite(safeAddress(device)) }, { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) })
                }
                item { SectionTitle("MUSIC CONTROL") }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.MusicNote, null, tint = Sky); Spacer(Modifier.width(8.dp)); Text("ACTIVE MEDIA", color = Color.White, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Authorize") } }
                            Text(mediaTitle, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(if (mediaApp.isBlank()) "Allow HEAVENLINK in Notification access to control compatible music apps." else mediaApp, color = Color.LightGray, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { sendMediaAction("playPause") }, modifier = Modifier.weight(1f)) { Text("Play / Pause") }
                                OutlinedButton(onClick = { sendMediaAction("previous") }) { Text("Previous") }
                                OutlinedButton(onClick = { sendMediaAction("next") }) { Text("Next") }
                            }
                            TextButton(onClick = { refreshMedia() }) { Text("Refresh media information") }
                        }
                    }
                }
                item { Text("HEAVENLINK Preview 0.1 · Local-first · Open source", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) }
            }
        }
    }
}

@Composable private fun SectionTitle(text: String) { Text(text, color = Sky, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp) }
@Composable private fun EmptyHint(text: String) { Text(text, color = Color.LightGray, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) }
@Composable private fun DeviceRow(name: String, detail: String, favorite: Boolean, onFavorite: () -> Unit, onConnect: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Headphones, null, tint = Sky, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(name, color = Color.White, fontWeight = FontWeight.SemiBold); Text(detail, color = Color.LightGray, fontSize = 10.sp) }
            TextButton(onClick = onFavorite) { Text(if (favorite) "★" else "☆", fontSize = 20.sp) }
            TextButton(onClick = onConnect) { Text("Open") }
        }
    }
}

private fun refreshBluetooth(adapter: BluetoothAdapter?, result: (Boolean) -> Unit) {
    val enabled = try { adapter?.isEnabled == true } catch (_: SecurityException) { false }
    result(enabled)
}
@Suppress("MissingPermission")
private fun getBonded(adapter: BluetoothAdapter?): List<BluetoothDevice> = try { adapter?.bondedDevices?.toList()?.sortedBy { safeName(it) } ?: emptyList() } catch (_: SecurityException) { emptyList() }

private fun sendMediaAction(action: String) {
    val controller = HeavenNotificationListener.activeControllers.firstOrNull() ?: return
    val controls = controller.transportControls
    try {
        when (action) {
            "playPause" -> if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) controls.pause() else controls.play()
            "previous" -> controls.skipToPrevious()
            "next" -> controls.skipToNext()
        }
    } catch (_: SecurityException) { }
}

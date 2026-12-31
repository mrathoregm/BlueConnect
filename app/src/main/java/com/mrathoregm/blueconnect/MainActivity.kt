package com.mrathoregm.blueconnect

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val adapter: BluetoothAdapter? by lazy {
        getSystemService(BluetoothManager::class.java)?.adapter
    }
    private lateinit var content: LinearLayout
    private var scanning = false
    private val found = linkedMapOf<String, BluetoothDevice>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = if (Build.VERSION.SDK_INT >= 33)
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    else @Suppress("DEPRECATION") intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    device?.let { found[it.address] = it }
                    render()
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    scanning = false
                    render()
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> render()
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> render()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 13, 25)
        window.navigationBarColor = Color.rgb(8, 13, 25)
        requestNeededPermissions()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(8, 13, 25))
            setPadding(20, 22, 20, 18)
        }
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(receiver, filter)
        render()
    }

    private fun requestNeededPermissions() {
        val needed = if (Build.VERSION.SDK_INT >= 31) arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT
        ) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        val missing = needed.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 41)
    }

    private fun hasConnect(): Boolean =
        Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun hasScan(): Boolean =
        Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED

    private fun render() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        content.addView(label("BLUECONNECT", 13, Color.rgb(67, 160, 255), true))
        content.addView(label("Bluetooth control center", 27, Color.WHITE, true))
        content.addView(label("Offline • Your device • No account", 13, 0xFF9AAAC2.toInt()))
        gap(18)
        val enabled = try { adapter?.isEnabled == true } catch (_: SecurityException) { false }
        panel("PHONE BLUETOOTH", if (enabled) "Bluetooth is ON" else "Bluetooth is OFF")
        action("Refresh devices", Color.rgb(30, 111, 220)) { render() }
        action(if (scanning) "Scanning nearby…" else "Scan nearby devices", Color.rgb(22, 150, 135)) { startScan() }
        action("Open Android Bluetooth settings", Color.rgb(48, 59, 80)) {
            startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
        }
        gap(12)
        content.addView(label("PAIRED DEVICES", 17, Color.WHITE, true))
        val bonded = try { if (hasConnect()) adapter?.bondedDevices?.toList().orEmpty() else emptyList() }
        catch (_: SecurityException) { emptyList() }
        if (bonded.isEmpty()) content.addView(label("No paired devices found. Pair your earbuds in Android Bluetooth settings.", 14, 0xFFB7C3D6.toInt()))
        bonded.forEach { deviceCard(it, true) }
        gap(14)
        content.addView(label("NEARBY DEVICES", 17, Color.WHITE, true))
        if (found.isEmpty()) content.addView(label("Tap Scan nearby devices to discover devices advertising over Bluetooth.", 14, 0xFFB7C3D6.toInt()))
        found.values.filter { d -> bonded.none { it.address == d.address } }.forEach { deviceCard(it, false) }
        gap(14)
        panel("MULTIPOINT VISIBILITY", "A second phone's identity is shown only if your earbuds expose it. Standard Android Bluetooth APIs do not reveal every device connected to the earbuds.")
        content.addView(label("Disconnect / Forget", 16, Color.WHITE, true))
        content.addView(label("Android restricts these actions for ordinary apps. Use the system Bluetooth settings above to disconnect or forget a paired device.", 13, 0xFFB7C3D6.toInt()))
    }

    private fun deviceCard(device: BluetoothDevice, paired: Boolean) {
        val name = try { device.name ?: "Unknown Bluetooth device" } catch (_: SecurityException) { "Name permission required" }
        val address = try { device.address } catch (_: SecurityException) { "Unavailable" }
        val bond = try {
            when (device.bondState) {
                BluetoothDevice.BOND_BONDED -> "Paired"
                BluetoothDevice.BOND_BONDING -> "Pairing"
                else -> "Not paired"
            }
        } catch (_: SecurityException) { "Unavailable" }
        val type = when (device.type) {
            BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic Bluetooth"
            BluetoothDevice.DEVICE_TYPE_LE -> "Bluetooth LE"
            BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual mode"
            else -> "Unknown type"
        }
        panel(name, "$bond • $type\nAddress: $address")
        if (paired) {
            val profiles = listOf(BluetoothProfile.HEADSET to "Headset", BluetoothProfile.A2DP to "Audio")
            profiles.forEach { (profile, title) ->
                val state = try {
                    val m = BluetoothDevice::class.java.getMethod("getUuids")
                    // Profile connection state is not exposed by BluetoothDevice; avoid hidden APIs.
                    "Status available in system settings"
                } catch (_: Exception) { "Status available in system settings" }
                content.addView(label("$title profile: $state", 12, 0xFF91A4C1.toInt()))
            }
            action("Manage this device in Android settings", Color.rgb(48, 59, 80)) {
                startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
            }
        } else {
            action("Pair in Android settings", Color.rgb(48, 59, 80)) {
                startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
            }
        }
    }

    private fun startScan() {
        if (!hasScan() || !hasConnect()) { requestNeededPermissions(); return }
        val bt = adapter ?: return
        try {
            if (!bt.isEnabled) {
                startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                return
            }
            if (bt.isDiscovering) bt.cancelDiscovery()
            found.clear()
            scanning = bt.startDiscovery()
            render()
        } catch (_: SecurityException) {
            requestNeededPermissions()
        }
    }

    private fun panel(title: String, detail: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(15, 14, 15, 14)
            setBackgroundColor(Color.rgb(19, 29, 48))
        }
        val h = label(title, 16, Color.WHITE, true)
        val d = label(detail, 13, 0xFFB7C3D6.toInt())
        box.addView(h); box.addView(d)
        content.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size.toFloat(); setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 5, 0, 5)
        }

    private fun action(value: String, color: Int, click: () -> Unit) {
        val b = Button(this).apply {
            text = value; isAllCaps = false; setTextColor(Color.WHITE)
            setBackgroundColor(color); setOnClickListener { click() }
        }
        content.addView(b, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
    }

    private fun gap(height: Int) {
        content.addView(View(this), LinearLayout.LayoutParams(1, height))
    }

    override fun onDestroy() {
        try { if (adapter?.isDiscovering == true) adapter?.cancelDiscovery() } catch (_: Exception) {}
        try { unregisterReceiver(receiver) } catch (_: Exception) {}
        super.onDestroy()
    }
}

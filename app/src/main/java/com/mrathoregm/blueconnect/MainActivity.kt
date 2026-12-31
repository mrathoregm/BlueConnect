package com.mrathoregm.blueconnect

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val adapter: BluetoothAdapter? by lazy { getSystemService(BluetoothManager::class.java)?.adapter }
    private lateinit var page: LinearLayout\n    private lateinit var navBar: LinearLayout
    private lateinit var scroll: ScrollView
    private var activeTab = "Home"
    private var selectedDevice: BluetoothDevice? = null
    private var scanning = false
    private val found = linkedMapOf<String, BluetoothDevice>()
    private val navy = Color.rgb(7, 12, 27)
    private val panel = Color.rgb(17, 27, 49)
    private val cyan = Color.rgb(28, 190, 255)
    private val muted = Color.rgb(159, 177, 207)
    private val white = Color.WHITE

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val d = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    else @Suppress("DEPRECATION") intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    try { d?.let { found[it.address] = it } } catch (_: SecurityException) {}
                    if (activeTab == "Scan" || activeTab == "Devices") render()
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> { scanning = false; render() }
                BluetoothAdapter.ACTION_STATE_CHANGED, BluetoothDevice.ACTION_BOND_STATE_CHANGED -> render()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        window.decorView.systemUiVisibility = 0
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(navy)
        }
        scroll = ScrollView(this).apply { clipToPadding = false; isFillViewport = true }
        page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(18), dp(20), dp(18)) }
        scroll.addView(page)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        navBar = bottomNav()\n        root.addView(navBar, LinearLayout.LayoutParams(-1, dp(70)))
        setContentView(root)
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(receiver, filter)
        requestNeededPermissions()
        render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun hasConnect() = Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    private fun hasScan() = if (Build.VERSION.SDK_INT >= 31) checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED else checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    private fun requestNeededPermissions() {
        val req = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        val missing = req.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 41)
    }

    private fun render() {
        page.removeAllViews()
        when (activeTab) {
            "Home" -> home()
            "Devices" -> devices()
            "Scan" -> scanPage()
            "Settings" -> settings()
            "About" -> about()
            "Secure" -> secureJbl()
            "Details" -> details()
        }
    }

    private fun home() {
        rowHeader()
        space(20)
        val enabled = try { adapter?.isEnabled == true } catch (_: SecurityException) { false }
        card {
            addView(label(if (enabled) "●  BLUETOOTH ACTIVE" else "○  BLUETOOTH DISABLED", 12, if (enabled) Color.rgb(63, 224, 166) else Color.rgb(255, 183, 80), true))
            addView(label(if (enabled) "Your devices are within reach." else "Turn on Bluetooth to get started.", 20, white, true))
            addView(label("A smarter space to connect, inspect and manage.", 13, muted))
            space(10)
            pillButton(if (enabled) "Open Bluetooth settings  ↗" else "Turn Bluetooth on", cyan) {
                if (enabled) openBluetoothSettings() else try { startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } catch (_: Exception) { openBluetoothSettings() }
            }
        }
        space(18)
        heading("YOUR CONNECTIONS", "Paired devices on this phone")
        val paired = bondedDevices()
        if (paired.isEmpty()) emptyState("⌁", "No paired devices yet", "Pair your earbuds or speaker from Android Bluetooth settings.", "Open Bluetooth settings") { openBluetoothSettings() }
        else paired.take(4).forEach { deviceTile(it, true) }
        space(14)
        heading("QUICK ACTIONS", "Everything one tap away")
        val quick = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quick.addView(quickTile("⌕", "Scan nearby", "Find devices") { navigate("Scan") }, LinearLayout.LayoutParams(0, dp(116), 1f))
        quick.addView(View(this), LinearLayout.LayoutParams(dp(10), 1))
        quick.addView(quickTile("⚙", "Bluetooth", "Phone settings") { openBluetoothSettings() }, LinearLayout.LayoutParams(0, dp(116), 1f))
        page.addView(quick)
        space(16)
        card {
            addView(label("JBL SECURE CONTROL", 12, cyan, true))
            addView(label("Protect your Tune 245NC connection", 17, white, true))
            addView(label("Quick access to pairing security, JBL controls and connection recovery.", 13, muted))
            space(8)
            pillButton("Open JBL Secure Control  →", cyan) { navigate("Secure") }
        }
        space(12)
        card {
            addView(label("MULTIPOINT INSIGHT", 12, cyan, true))
            addView(label("Can BlueConnect show the other phone?", 17, white, true))
            addView(label("Only when your earbuds expose that information. Android does not normally reveal every phone connected to multipoint earbuds.", 13, muted))
        }
    }

    private fun devices() {
        title("My Devices", "Paired with this Android phone")
        val list = bondedDevices()
        if (list.isEmpty()) emptyState("⌁", "Nothing paired", "Your paired earbuds, headphones and speakers will appear here.", "Pair a device") { openBluetoothSettings() }
        list.forEach { deviceTile(it, true) }
        space(12)
        pillButton("JBL Secure Control", cyan) { navigate("Secure") }
        space(8)
        pillButton("Manage pairing in Android settings", cyan) { openBluetoothSettings() }
    }

    private fun scanPage() {
        title("Discover", "Find Bluetooth devices around you")
        card {
            addView(label(if (scanning) "●  SCANNING NEARBY" else "⌕  DEVICE DISCOVERY", 12, cyan, true))
            addView(label(if (scanning) "Looking for nearby devices…" else "Ready when you are.", 19, white, true))
            addView(label("Discovery may take several seconds. Some devices stay invisible until they enter pairing mode.", 13, muted))
            space(8)
            pillButton(if (scanning) "Stop scan" else "Start scanning", cyan) { if (scanning) stopScan() else startScan() }
        }
        space(16)
        heading("FOUND DEVICES", "${found.size} discovered in this scan")
        if (found.isEmpty()) emptyState("⌕", "No devices found yet", "Start a scan and keep the target device discoverable.", null, null)
        else found.values.forEach { deviceTile(it, false) }
    }

    private fun settings() {
        title("Preferences", "Your app, your way")
        settingsRow("Bluetooth system settings", "Pair, disconnect or forget devices", "↗") { openBluetoothSettings() }
        settingsRow("App permissions", "Manage nearby-device permissions", "↗") { startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName"))) }
        settingsRow("Refresh device list", "Reload paired devices from Android", "⟳") { render() }
        settingsRow("JBL Secure Control", "Tune 245NC connection protection", "›") { navigate("Secure") }
        settingsRow("About BlueConnect", "Version and app information", "›") { navigate("About") }
        space(16)
        card {
            addView(label("PRIVACY FIRST", 12, cyan, true))
            addView(label("No account. No cloud. No tracking.", 17, white, true))
            addView(label("Device discovery and paired-device information stay on this phone. BlueConnect does not upload your Bluetooth data.", 13, muted))
        }
    }

    private fun secureJbl() {
        title("JBL Secure Control", "Tune 245NC • connection protection")
        card {
            addView(label("◉  JBL TUNE 245NC TWS", 17, white, true))
            addView(label("Multipoint supports up to 2 connected devices.", 13, cyan, true))
            addView(label("The JBL guide shows a touch gesture for adding a second device. Another phone may occupy the second connection slot.", 13, muted))
        }
        space(14)
        heading("ONE-TAP TOOLS", "Use the official controls")
        pillButton("Open JBL Headphones app  ↗", cyan) { openJblApp() }
        space(8)
        pillButton("Open this phone's Bluetooth settings  ↗", cyan) { openBluetoothSettings() }
        space(16)
        heading("SECURE YOUR EARBUDS", "Recommended travel setup")
        card {
            addView(label("1. Remove unknown pairings", 16, white, true))
            addView(label("If you suspect someone has paired their phone, use the JBL factory-reset procedure from the official guide. This clears the earbuds' pairing state; it does not identify the other phone.", 13, muted))
            space(10)
            addView(label("2. Pair your own phone again", 16, white, true))
            addView(label("After reset, pair only with your Galaxy phone. On any phone you previously used, choose Forget/Unpair for the JBL earbuds if you no longer want it saved.", 13, muted))
            space(10)
            addView(label("3. Avoid opening pairing mode in public", 16, white, true))
            addView(label("Keep the case closed when not using the earbuds. Do not use the multipoint-add gesture while travelling unless you intend to add a second device.", 13, muted))
        }
        space(14)
        card {
            addView(label("IMPORTANT LIMITATION", 12, Color.rgb(255, 190, 88), true))
            addView(label("BlueConnect cannot remotely block, identify or disconnect a stranger's phone from the earbuds. Android and JBL do not expose that control to third-party apps. The Bluetooth settings shortcut manages this phone's own connection only.", 13, muted))
        }
        space(14)
        pillButton("Open official JBL support", cyan) {
            try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://support.jbl.com/"))) } catch (_: Exception) {}
        }
    }

    private fun openJblApp() {
        try {
            val launch = packageManager.getLaunchIntentForPackage("jbl.stc.com")
            if (launch != null) startActivity(launch)
            else startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=jbl.stc.com")))
        } catch (_: Exception) {
            try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=jbl.stc.com"))) } catch (_: Exception) {}
        }
    }

    private fun about() {
        page.gravity = Gravity.CENTER_HORIZONTAL
        space(34)
        val logo = TextView(this).apply {
            text = "ᛒ"; textSize = 76f; gravity = Gravity.CENTER; setTextColor(cyan)
            background = rounded(Color.rgb(16, 37, 83), 32)
        }
        page.addView(logo, LinearLayout.LayoutParams(dp(124), dp(124)))
        space(18)
        page.addView(label("BlueConnect", 30, white, true))
        page.addView(label("BLUETOOTH DEVICE COMPANION", 11, cyan, true))
        space(10)
        page.addView(label("Connect • Discover • Manage", 14, muted))
        space(28)
        card {
            addView(label("VERSION 1.0", 12, cyan, true))
            addView(label("Built for simple, private Bluetooth management.", 16, white, true))
            addView(label("BlueConnect uses Android's public Bluetooth APIs. Some device details and multipoint information depend on what the phone and accessory expose.", 13, muted))
        }
        space(16)
        pillButton("Open GitHub repository  ↗", cyan) { try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/mrathoregm/BlueConnect"))) } catch (_: Exception) {} }
        space(12)
        page.addView(label("Made with care • Mohit Rathore GM", 12, muted))
    }

    private fun details() {
        val d = selectedDevice
        if (d == null) { navigate("Devices"); return }
        val name = safeName(d)
        title("Device details", "Connection information")
        card {
            addView(label("◉", 38, cyan, true))
            addView(label(name, 22, white, true))
            addView(label(if (safeBond(d)) "●  PAIRED WITH THIS PHONE" else "NOT PAIRED", 11, Color.rgb(66, 220, 166), true))
            space(8)
            addView(label("Device address", 12, muted, true))
            addView(label(safeAddress(d), 14, white))
            addView(label("Bond status", 12, muted, true))
            addView(label(if (safeBond(d)) "Bonded" else "Not bonded", 14, white))
            addView(label("Bluetooth type", 12, muted, true))
            addView(label(safeType(d), 14, white))
        }
        space(14)
        pillButton("Manage in Android Bluetooth settings", cyan) { openBluetoothSettings() }
        space(8)
        label("Android controls pairing and disconnection for ordinary apps. Use system settings for these actions.", 13, muted)
    }

    private fun rowHeader() {
        val r = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("BlueConnect", 26, white, true))
        brand.addView(label("SMART BLUETOOTH COMPANION", 10, cyan, true))
        r.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val b = TextView(this).apply { text = "⚙"; textSize = 23f; gravity = Gravity.CENTER; setTextColor(white); background = rounded(panel, 16); setOnClickListener { navigate("Settings") } }
        r.addView(b, LinearLayout.LayoutParams(dp(48), dp(48)))
        page.addView(r)
        space(18)
        page.addView(label("Hello there 👋", 14, muted))
        page.addView(label("Your Bluetooth,\\nbeautifully managed.", 28, white, true))
    }

    private fun title(t: String, sub: String) {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val txt = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        txt.addView(label(t, 26, white, true)); txt.addView(label(sub, 13, muted))
        r.addView(txt, LinearLayout.LayoutParams(0, -2, 1f))
        val refresh = TextView(this).apply { text = "⟳"; textSize = 24f; gravity = Gravity.CENTER; setTextColor(cyan); background = rounded(panel, 14); setOnClickListener { render() } }
        r.addView(refresh, LinearLayout.LayoutParams(dp(46), dp(46)))
        page.addView(r); space(20)
    }

    private fun heading(t: String, sub: String) {
        page.addView(label(t, 12, cyan, true))
        page.addView(label(sub, 17, white, true))
        space(9)
    }

    private fun deviceTile(d: BluetoothDevice, paired: Boolean) {
        val name = safeName(d)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(12), dp(13), dp(12)); background = rounded(panel, 18)
            setOnClickListener { selectedDevice = d; navigate("Details") }
        }
        val symbol = TextView(this).apply { text = "⌁"; textSize = 27f; gravity = Gravity.CENTER; setTextColor(cyan); background = rounded(Color.rgb(13, 46, 81), 14) }
        box.addView(symbol, LinearLayout.LayoutParams(dp(48), dp(48)))
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        info.addView(label(name, 15, white, true))
        info.addView(label((if (paired) "Paired device" else "Nearby device") + "  •  " + safeType(d), 11, muted))
        box.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        box.addView(label("›", 24, muted))
        page.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
    }

    private fun emptyState(icon: String, title: String, desc: String, button: String?, click: (() -> Unit)?) {
        card {
            val i = label(icon, 38, cyan, true); i.gravity = Gravity.CENTER
            addView(i)
            val t = label(title, 17, white, true); t.gravity = Gravity.CENTER; addView(t)
            val d = label(desc, 13, muted); d.gravity = Gravity.CENTER; addView(d)
            if (button != null && click != null) { space(8); pillButton(button, cyan, click) }
        }
    }

    private fun settingsRow(t: String, s: String, icon: String, click: () -> Unit) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(14)); background = rounded(panel, 17); setOnClickListener { click() } }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(t, 15, white, true)); texts.addView(label(s, 12, muted))
        box.addView(texts, LinearLayout.LayoutParams(0, -2, 1f)); box.addView(label(icon, 21, cyan))
        page.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
    }

    private fun quickTile(icon: String, t: String, s: String, click: () -> Unit): View {
        val b = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); background = rounded(panel, 18); setOnClickListener { click() } }
        b.addView(label(icon, 25, cyan, true)); b.addView(label(t, 14, white, true)); b.addView(label(s, 11, muted))
        return b
    }

    private fun bottomNav(): LinearLayout {
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(dp(6), dp(5), dp(6), dp(7)); setBackgroundColor(Color.rgb(12, 20, 38)) }
        listOf("Home" to "⌂", "Devices" to "◉", "Scan" to "⌕", "Secure" to "◆", "Settings" to "⚙").forEach { (tab, icon) ->
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setOnClickListener { navigate(tab) } }
            col.addView(label(icon, 21, if (activeTab == tab) cyan else muted, true).apply { gravity = Gravity.CENTER })
            col.addView(label(tab, 10, if (activeTab == tab) cyan else muted, activeTab == tab).apply { gravity = Gravity.CENTER })
            bar.addView(col, LinearLayout.LayoutParams(0, -1, 1f))
        }
        return bar
    }

    private fun navigate(tab: String) {\n        activeTab = tab\n        render()\n        val root = findViewById<LinearLayout>(android.R.id.content).getChildAt(0) as? LinearLayout\n        if (root != null) { root.removeView(navBar); navBar = bottomNav(); root.addView(navBar, LinearLayout.LayoutParams(-1, dp(70))) }\n    }
    private fun card(block: LinearLayout.() -> Unit) {
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16)); background = rounded(panel, 22); block() }
        page.addView(c, LinearLayout.LayoutParams(-1, -2))
    }
    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), Color.rgb(35, 62, 103)) }
    private fun pillButton(text: String, color: Int, click: () -> Unit) {
        val b = TextView(this).apply { this.text = text; textSize = 14f; gravity = Gravity.CENTER; setTextColor(Color.rgb(5, 17, 35)); setTypeface(null, Typeface.BOLD); setPadding(dp(16), dp(13), dp(16), dp(13)); background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(color, Color.rgb(95, 123, 255))).apply { cornerRadius = dp(15).toFloat() }; setOnClickListener { click() } }
        page.addView(b, LinearLayout.LayoutParams(-1, -2))
    }
    private fun label(t: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply { text = t; textSize = size.toFloat(); setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD); setPadding(0, dp(3), 0, dp(3)) }
    private fun space(h: Int) { page.addView(View(this), LinearLayout.LayoutParams(1, dp(h))) }
    private fun bondedDevices(): List<BluetoothDevice> = try { if (hasConnect()) adapter?.bondedDevices?.toList().orEmpty() else emptyList() } catch (_: SecurityException) { emptyList() }
    private fun safeName(d: BluetoothDevice) = try { d.name ?: "Unnamed Bluetooth device" } catch (_: SecurityException) { "Bluetooth device" }
    private fun safeAddress(d: BluetoothDevice) = try { d.address ?: "Unavailable" } catch (_: SecurityException) { "Unavailable" }
    private fun safeBond(d: BluetoothDevice) = try { d.bondState == BluetoothDevice.BOND_BONDED } catch (_: SecurityException) { false }
    private fun safeType(d: BluetoothDevice): String = try { when (d.type) { BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic Bluetooth"; BluetoothDevice.DEVICE_TYPE_LE -> "Bluetooth LE"; BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual mode"; else -> "Unknown type" } } catch (_: SecurityException) { "Type unavailable" }
    private fun openBluetoothSettings() { try { startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) } catch (_: Exception) {} }
    private fun startScan() {
        if (!hasScan() || !hasConnect()) { requestNeededPermissions(); return }
        try {
            val bt = adapter ?: return
            if (!bt.isEnabled) { startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)); return }
            if (bt.isDiscovering) bt.cancelDiscovery()
            found.clear(); scanning = bt.startDiscovery(); render()
        } catch (_: SecurityException) { requestNeededPermissions() }
    }
    private fun stopScan() { try { adapter?.cancelDiscovery() } catch (_: SecurityException) {}; scanning = false; render() }
    override fun onDestroy() {
        try { if (adapter?.isDiscovering == true) adapter?.cancelDiscovery() } catch (_: Exception) {}
        try { unregisterReceiver(receiver) } catch (_: Exception) {}
        super.onDestroy()
    }
}

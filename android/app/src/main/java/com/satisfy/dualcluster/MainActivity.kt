package com.satisfy.dualcluster

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var manager: WifiP2pManager
    private lateinit var channel: WifiP2pManager.Channel
    private lateinit var content: LinearLayout
    private lateinit var statusLabel: TextView
    private lateinit var peersBox: LinearLayout
    private var receiverRegistered = false
    private var role = "Master"
    private var connected = false
    private var currentPage = "Overview"
    private var discoveredDevices: Collection<WifiP2pDevice> = emptyList()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val enabled = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1) ==
                        WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    if (::statusLabel.isInitialized) {
                        statusLabel.text = if (enabled) "Wi-Fi Direct available" else "Wi-Fi Direct is off"
                    }
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> requestPeers()
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> refreshConnection()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = getSystemService(Context.WIFI_P2P_SERVICE) as WifiP2pManager
        channel = manager.initialize(this, mainLooper, null)
        render("Overview")
    }

    override fun onResume() {
        super.onResume()
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else {
                @Suppress("DEPRECATION")
                registerReceiver(receiver, filter)
            }
            receiverRegistered = true
        }
    }

    override fun onPause() {
        if (receiverRegistered) {
            unregisterReceiver(receiver)
            receiverRegistered = false
        }
        super.onPause()
    }

    private fun render(page: String) {
        currentPage = page
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val width = resources.displayMetrics.widthPixels
            val horizontal = if (width >= dp(720)) 40 else 20
            setPadding(dp(horizontal), dp(24), dp(horizontal), dp(20))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
            setBackgroundColor(SURFACE)
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("SATISFY", 20f, WHITE, true))
        brand.addView(label("DUAL PHONE CLUSTER  •  ADVANCED", 10f, MUTED, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(pill(if (connected) "CONNECTED" else "READY", if (connected) GREEN else CYAN))
        root.addView(header, 0)
        setContentView(root)

        when (page) {
            "Overview" -> overview()
            "Devices" -> devicesPage()
            "Tasks" -> tasksPage()
            "Performance" -> performancePage()
            "Settings" -> settingsPage()
        }
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(8), dp(6), dp(8))
            setBackgroundColor(SURFACE)
        }
        listOf("Overview", "Devices", "Tasks", "Performance", "Settings").forEach { item ->
            val selected = item == page
            val b = TextView(this).apply {
                text = item
                textSize = if (resources.configuration.screenWidthDp < 380) 10f else 11f
                gravity = Gravity.CENTER
                setTextColor(if (selected) CYAN else MUTED)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(5), dp(12), dp(5), dp(12))
                setOnClickListener { render(item) }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(nav)
    }

    private fun overview() {
        content.addView(label("Cluster overview", 27f, WHITE, true))
        content.addView(label("Manage nearby devices and distributed workloads.", 14f, MUTED), margin(0, 6, 0, 20))
        card {
            addView(label("CLUSTER STATUS", 11f, MUTED, true))
            addView(label(if (connected) "1 connection group active" else "Waiting for devices", 21f, WHITE, true), margin(0, 8, 0, 4))
            addView(label("Wi-Fi Direct: " + if (connected) "Group formed" else "Not connected", 13f, if (connected) GREEN else CYAN))
            addView(action("Open device manager") { render("Devices") }, margin(0, 14, 0, 0))
        }
        val metrics = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val info = deviceInfo()
        metric(metrics, "BATTERY", info["battery"] ?: "N/A")
        metric(metrics, "ANDROID", Build.VERSION.RELEASE ?: "Unknown")
        metric(metrics, "ROLE", role)
        content.addView(metrics, margin(0, 12, 0, 12))
        card {
            addView(label("Quick actions", 18f, WHITE, true))
            addView(action("Scan for nearby devices") { requestPermissionAndDiscover() }, margin(0, 12, 0, 0))
            addView(action("Switch role: " + if (role == "Master") "Worker" else "Master") {
                role = if (role == "Master") "Worker" else "Master"
                render("Overview")
            }, margin(0, 8, 0, 0))
        }
        card {
            addView(label("System notice", 16f, WHITE, true))
            addView(label("This build provides device discovery and Wi-Fi Direct connection controls. Secure pairing, encrypted task transport and remote task execution are not enabled yet.", 13f, MUTED), margin(0, 8, 0, 0))
        }
    }

    private fun devicesPage() {
        content.addView(label("Device manager", 27f, WHITE, true))
        content.addView(label("Role: $role  •  Nearby peer discovery", 14f, MUTED), margin(0, 6, 0, 16))
        statusLabel = label(if (connected) "Wi-Fi Direct group formed" else "Not connected", 14f, CYAN, true)
        card {
            addView(label("CONNECTION", 11f, MUTED, true))
            addView(statusLabel, margin(0, 8, 0, 12))
            addView(action("Scan nearby devices") { requestPermissionAndDiscover() })
            addView(action("Refresh connection status") { refreshConnection() }, margin(0, 8, 0, 0))
            addView(action("Disconnect") { disconnectGroup() }, margin(0, 8, 0, 0))
        }
        card {
            addView(label("DISCOVERED DEVICES", 11f, MUTED, true))
            peersBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(peersBox, margin(0, 8, 0, 0))
            if (discoveredDevices.isEmpty()) peersBox.addView(label("No scan results yet. Tap Scan nearby devices.", 13f, MUTED))
            else showPeers()
        }
    }

    private fun tasksPage() {
        content.addView(label("Task center", 27f, WHITE, true))
        content.addView(label("Workload coordination workspace", 14f, MUTED), margin(0, 6, 0, 16))
        card {
            addView(pill("NOT ENABLED", AMBER))
            addView(label("Task execution is not active", 19f, WHITE, true), margin(0, 12, 0, 0))
            addView(label("The task queue, worker dispatch, result collection and remote execution will only be enabled after authenticated encrypted transport and allow-listed task handlers are implemented and tested.", 13f, MUTED), margin(0, 8, 0, 0))
        }
        card {
            addView(label("Planned task controls", 17f, WHITE, true))
            listOf("Priority queue", "Pause and resume", "Retry failed work", "Result history", "Worker load balancing").forEach {
                addView(label("•  $it", 13f, MUTED), margin(0, 8, 0, 0))
            }
        }
    }

    private fun performancePage() {
        content.addView(label("Performance", 27f, WHITE, true))
        content.addView(label("Local device diagnostics", 14f, MUTED), margin(0, 6, 0, 16))
        val d = deviceInfo()
        card {
            addView(label("DEVICE", 11f, MUTED, true))
            addView(label(d["model"] ?: "Unknown", 20f, WHITE, true), margin(0, 8, 0, 0))
            addView(label("Android " + (Build.VERSION.RELEASE ?: "Unknown"), 13f, MUTED), margin(0, 4, 0, 0))
        }
        card {
            addView(label("RESOURCE SNAPSHOT", 11f, MUTED, true))
            listOf("Battery" to (d["battery"] ?: "Unavailable"), "Available RAM" to (d["ram"] ?: "Unavailable"), "Total RAM" to (d["total"] ?: "Unavailable")).forEach {
                addView(label(it.first + "     " + it.second, 15f, WHITE), margin(0, 12, 0, 0))
            }
            addView(label("Metrics are local to this device. CPU/GPU telemetry and combined resources are not currently available.", 12f, MUTED), margin(0, 14, 0, 0))
        }
    }

    private fun settingsPage() {
        content.addView(label("Settings", 27f, WHITE, true))
        content.addView(label("Application and compatibility information", 14f, MUTED), margin(0, 6, 0, 16))
        card {
            addView(label("APPLICATION", 11f, MUTED, true))
            addView(label("SATISFY Dual Phone Cluster", 17f, WHITE, true), margin(0, 8, 0, 0))
            addView(label("Version 1.0 Advanced Foundation", 13f, MUTED), margin(0, 4, 0, 0))
            addView(label("Adaptive native layout • Phone and tablet", 13f, MUTED), margin(0, 4, 0, 0))
        }
        card {
            addView(label("COMPATIBILITY", 11f, MUTED, true))
            addView(label("Minimum Android: 8.0 (API 26). Wi-Fi Direct availability depends on device hardware, Android version and manufacturer implementation. Some devices may not support peer-to-peer connections.", 13f, MUTED), margin(0, 8, 0, 0))
        }
        card {
            addView(label("ROLE", 11f, MUTED, true))
            addView(action("Set Master role") { role = "Master"; render("Settings") }, margin(0, 8, 0, 0))
            addView(action("Set Worker role") { role = "Worker"; render("Settings") }, margin(0, 8, 0, 0))
        }
    }

    private fun showPeers() {
        peersBox.removeAllViews()
        discoveredDevices.forEach { device ->
            val name = device.deviceName.ifBlank { "Unnamed Android device" }
            peersBox.addView(label(name, 16f, WHITE, true))
            peersBox.addView(label("Wi-Fi Direct peer", 12f, MUTED), margin(0, 3, 0, 8))
            peersBox.addView(action("Request connection") { requestConnection(device) }, margin(0, 0, 0, 12))
        }
    }

    private fun requestPermissionAndDiscover() {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.NEARBY_WIFI_DEVICES else Manifest.permission.ACCESS_FINE_LOCATION
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(permission), REQUEST_PERMISSION)
        else discoverPeers()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) discoverPeers()
            else Toast.makeText(this, "Nearby-device permission is required to scan.", Toast.LENGTH_LONG).show()
        }
    }

    private fun discoverPeers() {
        if (!::statusLabel.isInitialized && currentPage == "Devices") return
        manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() { Toast.makeText(this@MainActivity, "Nearby-device scan started.", Toast.LENGTH_SHORT).show() }
            override fun onFailure(reason: Int) { Toast.makeText(this@MainActivity, "Scan failed: $reason", Toast.LENGTH_LONG).show() }
        })
    }

    @Suppress("DEPRECATION")
    private fun requestPeers() {
        manager.requestPeers(channel) { peers ->
            discoveredDevices = peers.deviceList.toList()
            if (currentPage == "Devices" && ::peersBox.isInitialized) showPeers()
        }
    }

    private fun requestConnection(device: WifiP2pDevice) {
        val config = WifiP2pConfig().apply { deviceAddress = device.deviceAddress }
        manager.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() { Toast.makeText(this@MainActivity, "Connection request sent. Android may handle confirmation automatically.", Toast.LENGTH_LONG).show() }
            override fun onFailure(reason: Int) { Toast.makeText(this@MainActivity, "Connection request failed: $reason", Toast.LENGTH_LONG).show() }
        })
    }

    private fun refreshConnection() {
        manager.requestConnectionInfo(channel) { info ->
            connected = info.groupFormed
            if (::statusLabel.isInitialized) statusLabel.text = if (connected) "Wi-Fi Direct group formed" else "Not connected"
            if (currentPage == "Overview") render("Overview")
        }
    }

    private fun disconnectGroup() {
        manager.removeGroup(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() { connected = false; render(currentPage); Toast.makeText(this@MainActivity, "Disconnected.", Toast.LENGTH_SHORT).show() }
            override fun onFailure(reason: Int) { Toast.makeText(this@MainActivity, "Disconnect failed: $reason", Toast.LENGTH_LONG).show() }
        })
    }

    private fun deviceInfo(): Map<String, String> {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memory)
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val battery = if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "Unavailable"
        return mapOf(
            "model" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "battery" to battery,
            "ram" to "${memory.availMem / (1024L * 1024L)} MB",
            "total" to "${memory.totalMem / (1024L * 1024L)} MB"
        )
    }

    private fun card(build: LinearLayout.() -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            setBackgroundColor(SURFACE)
            build()
        }
        content.addView(box, margin(0, 0, 0, 12))
    }

    private fun metric(parent: LinearLayout, title: String, value: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(13), dp(8), dp(13))
            setBackgroundColor(SURFACE)
            addView(label(title, 9f, MUTED, true))
            addView(label(value, 14f, WHITE, true), margin(0, 6, 0, 0))
        }
        parent.addView(box, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    private fun pill(text: String, color: Int) = TextView(this).apply {
        this.text = text
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(color)
        setPadding(dp(10), dp(7), dp(10), dp(7))
        setBackgroundColor(0xff203342.toInt())
    }

    private fun action(text: String, click: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 13f
        setTextColor(WHITE)
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff17445a.toInt()))
        setOnClickListener { click() }
    }

    private fun margin(l: Int, t: Int, r: Int, b: Int) = LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(dp(l), dp(t), dp(r), dp(b))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_PERMISSION = 41
        private const val BG = 0xff0b1220.toInt()
        private const val SURFACE = 0xff142235.toInt()
        private const val WHITE = 0xfff3f7ff.toInt()
        private const val MUTED = 0xff9aabc0.toInt()
        private const val CYAN = 0xff42d6f5.toInt()
        private const val GREEN = 0xff62e6a7.toInt()
        private const val AMBER = 0xffffc66d.toInt()
    }
}

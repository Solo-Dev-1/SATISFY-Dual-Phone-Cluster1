package com.satisfy.dualcluster

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var manager: WifiP2pManager
    private lateinit var channel: WifiP2pManager.Channel
    private lateinit var statusText: TextView
    private lateinit var peersContainer: LinearLayout
    private var receiverRegistered = false
    private var currentRole = "Device"
    private var connected = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    if (::statusText.isInitialized) {
                        val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                        statusText.text = if (state == WifiP2pManager.WIFI_P2P_STATE_ENABLED)
                            "Wi-Fi Direct is enabled. Scan for nearby devices."
                        else "Wi-Fi is off. Turn it on to use nearby-device connection."
                    }
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    if (::peersContainer.isInitialized) requestPeers()
                }
                WifiP2pManager.WIFI_P2P_DISCOVERY_CHANGED_ACTION -> {
                    if (::statusText.isInitialized) {
                        val state = intent.getIntExtra(WifiP2pManager.EXTRA_DISCOVERY_STATE, -1)
                        if (state == WifiP2pManager.WIFI_P2P_DISCOVERY_STARTED)
                            statusText.text = "Scanning for nearby devices…"
                        else if (state == WifiP2pManager.WIFI_P2P_DISCOVERY_STOPPED)
                            statusText.text = "Scan stopped. You can scan again."
                    }
                }
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    if (::statusText.isInitialized) updateConnectionStatus()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = getSystemService(Context.WIFI_P2P_SERVICE) as WifiP2pManager
        channel = manager.initialize(this, mainLooper, null)
        showHome()
    }

    override fun onResume() {
        super.onResume()
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_DISCOVERY_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= 33)
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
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

    private fun showHome() {
        val root = baseLayout()
        root.addView(heading("SATISFY Dual Cluster"))
        root.addView(body("Two-device task distribution prototype"), spaced())
        root.addView(body("Choose the role for this device."), spaced())
        root.addView(action("Use as Master") { showRole("Master") }, spaced())
        root.addView(action("Use as Worker") { showRole("Worker") }, spaced())
        root.addView(body("Current milestone: Wi-Fi Direct discovery and connection request. Secure pairing and task sharing are still being developed."), spaced())
        setContentView(root)
    }

    private fun showRole(role: String) {
        currentRole = role
        val root = baseLayout()
        root.addView(heading("$role device"), spaced())
        statusText = body("Ready. Scan to find the other device.")
        peersContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(statusText, spaced())
        root.addView(action("Scan for nearby devices") { requestPermissionAndDiscover() }, spaced())
        root.addView(action("Refresh device list") { requestPeers() }, spaced())
        root.addView(peersContainer, spaced())
        root.addView(action("Disconnect Wi-Fi Direct") { disconnectGroup() }, spaced())
        root.addView(body("A connection request may trigger an Android system prompt on the other device. A Wi-Fi Direct connection is not the same as secure app pairing."), spaced())
        root.addView(action("Back") { showHome() }, spaced())
        setContentView(root)
        updateConnectionStatus()
    }

    private fun requestPermissionAndDiscover() {
        val permission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.NEARBY_WIFI_DEVICES
        else Manifest.permission.ACCESS_FINE_LOCATION
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(permission), REQUEST_NEARBY_PERMISSION)
        else discoverPeers()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NEARBY_PERMISSION && ::statusText.isInitialized) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)
                discoverPeers()
            else statusText.text = "Nearby-device permission was not granted."
        }
    }

    private fun discoverPeers() {
        statusText.text = "Starting device scan…"
        manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                statusText.text = "Scan started. Waiting for nearby devices…"
            }
            override fun onFailure(reason: Int) {
                statusText.text = "Scan failed (error " + reason + "). Check Wi-Fi and permissions."
            }
        })
    }

    @Suppress("DEPRECATION")
    private fun requestPeers() {
        manager.requestPeers(channel) { peers ->
            if (!::peersContainer.isInitialized) return@requestPeers
            peersContainer.removeAllViews()
            val devices: Collection<WifiP2pDevice> = peers.deviceList
            if (devices.isEmpty()) {
                peersContainer.addView(body("No nearby devices found. Keep both devices' Wi-Fi on and scan again."))
                return@requestPeers
            }
            devices.forEach { device ->
                val name = device.deviceName.ifBlank { "Unnamed device" }
                val addressLabel = if (Build.VERSION.SDK_INT >= 29) "Available device" else device.deviceAddress
                peersContainer.addView(body(name + " — " + addressLabel), spaced())
                peersContainer.addView(action("Request connection to " + name) {
                    requestConnection(device)
                }, spaced())
            }
        }
    }

    private fun requestConnection(device: WifiP2pDevice) {
        val config = WifiP2pConfig().apply { deviceAddress = device.deviceAddress }
        statusText.text = "Sending connection request…"
        manager.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                statusText.text = "Request sent. Check the other device for an Android confirmation prompt."
            }
            override fun onFailure(reason: Int) {
                statusText.text = "Connection request failed (error " + reason + "). Check both devices and try again."
            }
        })
    }

    private fun updateConnectionStatus() {
        manager.requestConnectionInfo(channel) { info ->
            if (!::statusText.isInitialized) return@requestConnectionInfo
            connected = info.groupFormed
            statusText.text = if (connected)
                "Wi-Fi Direct connected. App authentication and task transfer are not enabled yet."
            else "Not connected. Scan and choose a device to request connection."
        }
    }

    private fun disconnectGroup() {
        statusText.text = "Disconnecting Wi-Fi Direct…"
        manager.removeGroup(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                connected = false
                statusText.text = "Wi-Fi Direct disconnected."
            }
            override fun onFailure(reason: Int) {
                statusText.text = "Disconnect request returned status " + reason + ". Refresh connection status."
            }
        })
    }

    private fun baseLayout() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(24), dp(32), dp(24), dp(24))
        setBackgroundColor(0xfff4f6fb.toInt())
    }

    private fun heading(text: String) = TextView(this).apply {
        this.text = text
        textSize = 27f
        setTextColor(0xff172033.toInt())
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    private fun body(text: String) = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(0xff5d687a.toInt())
        setLineSpacing(dp(3).toFloat(), 1f)
    }

    private fun action(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun spaced() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(12) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_NEARBY_PERMISSION = 41
    }
}
package com.satisfy.dualcluster

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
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
    private lateinit var peersText: TextView
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    if (::statusText.isInitialized) {
                        val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                        statusText.text = if (state == WifiP2pManager.WIFI_P2P_STATE_ENABLED) {
                            "Wi-Fi Direct is enabled. Tap Scan for devices."
                        } else {
                            "Turn on Wi-Fi to use nearby-device discovery."
                        }
                    }
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    if (::peersText.isInitialized) requestPeers()
                }
                WifiP2pManager.WIFI_P2P_DISCOVERY_CHANGED_ACTION -> {
                    if (::statusText.isInitialized) {
                        val state = intent.getIntExtra(WifiP2pManager.EXTRA_DISCOVERY_STATE, -1)
                        if (state == WifiP2pManager.WIFI_P2P_DISCOVERY_STARTED) {
                            statusText.text = "Scanning for nearby devices…"
                        } else if (state == WifiP2pManager.WIFI_P2P_DISCOVERY_STOPPED) {
                            statusText.text = "Scan stopped. You can scan again."
                        }
                    }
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
            }
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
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
        root.addView(body("Choose this device's role."), spaced())
        root.addView(action("Use as Master") { showRole("Master") }, spaced())
        root.addView(action("Use as Worker") { showRole("Worker") }, spaced())
        root.addView(body("Wi-Fi Direct discovery prototype. No task transfer is enabled."), spaced())
        setContentView(root)
    }

    private fun showRole(role: String) {
        val root = baseLayout()
        root.addView(heading("$role device"), spaced())
        statusText = body("Checking Wi-Fi Direct status…")
        peersText = body("No devices scanned yet.")
        root.addView(statusText, spaced())
        root.addView(action("Scan for nearby devices") { requestPermissionAndDiscover() }, spaced())
        root.addView(peersText, spaced())
        root.addView(body("Discovery only finds nearby devices. It does not pair or authenticate them."), spaced())
        root.addView(action("Back") { showHome() }, spaced())
        setContentView(root)
    }

    private fun requestPermissionAndDiscover() {
        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.NEARBY_WIFI_DEVICES
        } else {
            Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission), REQUEST_NEARBY_PERMISSION)
        } else {
            discoverPeers()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NEARBY_PERMISSION && ::statusText.isInitialized) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                discoverPeers()
            } else {
                statusText.text = "Nearby-device permission was not granted."
            }
        }
    }

    private fun discoverPeers() {
        statusText.text = "Starting nearby-device scan…"
        manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                statusText.text = "Scan started. Waiting for nearby devices…"
            }

            override fun onFailure(reason: Int) {
                statusText.text = "Scan could not start (error $reason). Check Wi-Fi and permissions."
            }
        })
    }

    @Suppress("DEPRECATION")
    private fun requestPeers() {
        manager.requestPeers(channel) { peers ->
            val devices: Collection<WifiP2pDevice> = peers.deviceList
            peersText.text = if (devices.isEmpty()) {
                "No nearby Wi-Fi Direct devices found yet."
            } else {
                devices.joinToString(separator = "\n") { device ->
                    val deviceName = device.deviceName.ifBlank { "Unnamed device" }
                    "$deviceName — ${deviceAddressLabel(device)}"
                }
            }
        }
    }

    private fun deviceAddressLabel(device: WifiP2pDevice): String =
        if (Build.VERSION.SDK_INT >= 29) "Available device" else device.deviceAddress

    private fun baseLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(24), dp(32), dp(24), dp(24))
        setBackgroundColor(0xfff4f6fb.toInt())
    }

    private fun heading(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 27f
        setTextColor(0xff172033.toInt())
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    private fun body(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(0xff5d687a.toInt())
        setLineSpacing(dp(3).toFloat(), 1f)
    }

    private fun action(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { onClick() }
        }

    private fun spaced() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(16) }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_NEARBY_PERMISSION = 41
    }
}

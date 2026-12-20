package com.satisfy.dualcluster
import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.net.wifi.p2p.*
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

 private val receiver = object : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
   when (intent.action) {
    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> if (::statusText.isInitialized) {
     val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
     statusText.text = if (state == WifiP2pManager.WIFI_P2P_STATE_ENABLED) "Wi-Fi Direct enabled. Tap Scan." else "Turn on Wi-Fi."
    }
    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> if (::peersContainer.isInitialized) requestPeers()
    WifiP2pManager.WIFI_P2P_DISCOVERY_CHANGED_ACTION -> if (::statusText.isInitialized) {
     val state = intent.getIntExtra(WifiP2pManager.EXTRA_DISCOVERY_STATE, -1)
     statusText.text = if (state == WifiP2pManager.WIFI_P2P_DISCOVERY_STARTED) "Scanning…" else "Scan stopped. You can scan again."
    }
    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> if (::statusText.isInitialized) {
     manager.requestConnectionInfo(channel) { info ->
      statusText.text = if (info.groupFormed) "Wi-Fi Direct connected. App authentication and task sharing are not implemented." else "Not connected. Choose a device to request connection."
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
    addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
   }
   if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
   else { @Suppress("DEPRECATION") registerReceiver(receiver, filter) }
   receiverRegistered = true
  }
 }

 override fun onPause() {
  if (receiverRegistered) { unregisterReceiver(receiver); receiverRegistered = false }
  super.onPause()
 }

 private fun showHome() {
  val root = baseLayout()
  root.addView(heading("SATISFY Dual Cluster"))
  root.addView(body("Two-device task distribution prototype"), spaced())
  root.addView(body("Choose this device's role."), spaced())
  root.addView(action("Use as Master") { showRole("Master") }, spaced())
  root.addView(action("Use as Worker") { showRole("Worker") }, spaced())
  root.addView(body("Wi-Fi Direct prototype. Secure pairing and task transfer are not enabled."), spaced())
  setContentView(root)
 }

 private fun showRole(role: String) {
  val root = baseLayout()
  root.addView(heading("$role device"), spaced())
  statusText = body("Ready to scan for nearby devices.")
  peersContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
  root.addView(statusText, spaced())
  root.addView(action("Scan for nearby devices") { requestPermissionAndDiscover() }, spaced())
  root.addView(peersContainer, spaced())
  root.addView(body("Select a device to send a Wi-Fi Direct connection request. Android may ask for confirmation. This does not authenticate the app or enable task sharing."), spaced())
  root.addView(action("Back") { showHome() }, spaced())
  setContentView(root)
 }

 private fun requestPermissionAndDiscover() {
  val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.NEARBY_WIFI_DEVICES else Manifest.permission.ACCESS_FINE_LOCATION
  if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(permission), 41) else discoverPeers()
 }

 override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
  super.onRequestPermissionsResult(requestCode, permissions, grantResults)
  if (requestCode == 41 && ::statusText.isInitialized) {
   if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) discoverPeers()
   else statusText.text = "Nearby-device permission was not granted."
  }
 }

 private fun discoverPeers() {
  statusText.text = "Starting scan…"
  manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
   override fun onSuccess() { statusText.text = "Scan started. Waiting for devices…" }
   override fun onFailure(reason: Int) { statusText.text = "Scan failed (error $reason). Check Wi-Fi and permissions." }
  })
 }

 @Suppress("DEPRECATION")
 private fun requestPeers() {
  manager.requestPeers(channel) { peers ->
   if (!::peersContainer.isInitialized) return@requestPeers
   peersContainer.removeAllViews()
   val devices: Collection<WifiP2pDevice> = peers.deviceList
   if (devices.isEmpty()) peersContainer.addView(body("No nearby devices found yet."))
   devices.forEach { device ->
    val name = device.deviceName.ifBlank { "Unnamed device" }
    peersContainer.addView(body("$name — " + if (Build.VERSION.SDK_INT >= 29) "Available device" else device.deviceAddress), spaced())
    peersContainer.addView(action("Request connection to $name") { requestConnection(device) }, spaced())
   }
  }
 }

 private fun requestConnection(device: WifiP2pDevice) {
  val config = WifiP2pConfig().apply { deviceAddress = device.deviceAddress }
  statusText.text = "Sending connection request…"
  manager.connect(channel, config, object : WifiP2pManager.ActionListener {
   override fun onSuccess() { statusText.text = "Request sent. Accept the Android system prompt on the other device if shown." }
   override fun onFailure(reason: Int) { statusText.text = "Connection request failed (error $reason). Check both devices." }
  })
 }

 private fun baseLayout() = LinearLayout(this).apply {
  orientation = LinearLayout.VERTICAL
  gravity = Gravity.CENTER_HORIZONTAL
  setPadding(dp(24), dp(32), dp(24), dp(24))
  setBackgroundColor(0xfff4f6fb.toInt())
 }
 private fun heading(text: String) = TextView(this).apply {
  this.text = text; textSize = 27f; setTextColor(0xff172033.toInt()); typeface = android.graphics.Typeface.DEFAULT_BOLD
 }
 private fun body(text: String) = TextView(this).apply {
  this.text = text; textSize = 16f; setTextColor(0xff5d687a.toInt()); setLineSpacing(dp(3).toFloat(), 1f)
 }
 private fun action(label: String, onClick: () -> Unit) = Button(this).apply {
  text = label; isAllCaps = false; setOnClickListener { onClick() }
 }
 private fun spaced() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
 private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
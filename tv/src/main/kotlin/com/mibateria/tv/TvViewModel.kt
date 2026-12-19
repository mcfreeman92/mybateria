package com.mibateria.tv

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mibateria.app.ble.BleBmsClient
import com.mibateria.app.ble.ConnectionState
import com.mibateria.app.ble.ScannedDevice
import com.mibateria.protocol.BatteryInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private enum class BluetoothStatus { Missing, Off, On }

/** Read-only view of a battery read over Bluetooth LE with the same [BleBmsClient] the phone app uses. */
class TvViewModel(private val app: Application) : AndroidViewModel(app) {
    private val client = BleBmsClient(app).apply {
        keepReconnecting = true // a TV has nobody to press "reconnect"
        setPollIntervalMs(POLL_MS)
    }
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val requiredPermissions: Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private val permission = MutableStateFlow(hasPermission())
    private val bluetooth = MutableStateFlow(bluetoothStatus())
    private val error = MutableStateFlow<String?>(null)

    private val adapterReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    val state: StateFlow<TvState>

    init {
        val link = combine(client.connection, client.device, client.battery, client.cells) { connection, device, battery, cells ->
            Link(connection, device, battery, cells)
        }
        val scan = combine(client.scanning, client.scanResults) { scanning, results -> scanning to results }
        val local = combine(permission, bluetooth, error) { permission, bluetooth, error -> Local(permission, bluetooth, error) }
        state = combine(link, scan, local) { l, s, loc -> derive(l, s.first, s.second, loc) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                derive(
                    Link(client.connection.value, client.device.value, client.battery.value, client.cells.value),
                    client.scanning.value,
                    client.scanResults.value,
                    Local(permission.value, bluetooth.value, error.value),
                ),
            )

        viewModelScope.launch { client.errors.collect { error.value = it } }
        viewModelScope.launch { client.connection.collect { if (it == ConnectionState.Connected) error.value = null } }
        ContextCompat.registerReceiver(
            app,
            adapterReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        refresh()
    }

    private data class Link(
        val connection: ConnectionState,
        val device: ScannedDevice?,
        val battery: BatteryInfo?,
        val cells: List<Double>,
    )

    private data class Local(val permission: Boolean, val bluetooth: BluetoothStatus, val error: String?)

    private fun derive(link: Link, scanning: Boolean, results: List<ScannedDevice>, local: Local): TvState = when {
        local.bluetooth == BluetoothStatus.Missing -> TvState.NoBluetooth
        !local.permission -> TvState.NeedsPermission
        local.bluetooth == BluetoothStatus.Off -> TvState.BluetoothOff
        link.device == null -> TvState.Choosing(results, scanning, local.error)
        link.connection == ConnectionState.Connected && link.battery != null ->
            TvState.Live(link.device.name, link.battery, link.cells)
        link.connection == ConnectionState.Connected -> TvState.NoData(link.device.name, local.error)
        else -> TvState.Offline(link.device.name, local.error)
    }

    fun hasPermission() = requiredPermissions.all {
        ContextCompat.checkSelfPermission(app, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun bluetoothStatus(): BluetoothStatus {
        val adapter = (app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        return when {
            adapter == null || !app.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE) -> BluetoothStatus.Missing
            !adapter.isEnabled -> BluetoothStatus.Off
            else -> BluetoothStatus.On
        }
    }

    /** Re-reads permission and Bluetooth state, and reopens the remembered battery if nothing is linked. */
    fun refresh() {
        permission.value = hasPermission()
        bluetooth.value = bluetoothStatus()
        if (!permission.value || bluetooth.value != BluetoothStatus.On || client.device.value != null) return
        val name = prefs.getString(KEY_NAME, null) ?: return
        val address = prefs.getString(KEY_ADDRESS, null) ?: return
        client.connect(ScannedDevice(name, address, 0))
    }

    fun scan() {
        if (permission.value && bluetooth.value == BluetoothStatus.On) client.startScan()
    }

    fun select(device: ScannedDevice) {
        prefs.edit().putString(KEY_NAME, device.name).putString(KEY_ADDRESS, device.address).apply()
        error.value = null
        client.connect(device)
    }

    /** Back to the battery list. */
    fun chooseAnother() {
        prefs.edit().remove(KEY_NAME).remove(KEY_ADDRESS).apply()
        error.value = null
        client.disconnect()
    }

    override fun onCleared() {
        runCatching { app.unregisterReceiver(adapterReceiver) }
        client.disconnect()
    }

    private companion object {
        const val PREFS = "tv"
        const val KEY_NAME = "device_name"
        const val KEY_ADDRESS = "device_address"
        const val POLL_MS = 1_000L
    }
}

package com.mibateria.tv

import com.mibateria.app.ble.ScannedDevice
import com.mibateria.protocol.BatteryInfo

/**
 * The one thing the screen shows. Battery values only exist in [Live]; every other state is a plain
 * explanation, so nothing can ever display a made-up or stale reading.
 */
sealed interface TvState {
    /** The box has no Bluetooth LE. */
    data object NoBluetooth : TvState

    data object BluetoothOff : TvState

    data object NeedsPermission : TvState

    /** No battery chosen yet: scanning, or listing what the scan found. */
    data class Choosing(val devices: List<ScannedDevice>, val scanning: Boolean, val error: String?) : TvState

    /** A battery is chosen but the link is down (or still being opened); it retries by itself. */
    data class Offline(val deviceName: String, val error: String?) : TvState

    /** Linked, but the battery has not answered yet. */
    data class NoData(val deviceName: String, val error: String?) : TvState

    data class Live(val deviceName: String, val battery: BatteryInfo, val cells: List<Double>) : TvState
}

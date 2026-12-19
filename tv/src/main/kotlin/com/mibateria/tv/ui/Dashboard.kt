package com.mibateria.tv.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mibateria.app.ui.formatDuration
import com.mibateria.app.ui.formatEnergy
import com.mibateria.protocol.BatteryInfo
import com.mibateria.protocol.Protection
import com.mibateria.tv.R
import com.mibateria.tv.TvState

/** The same readings as the phone's "Tiempo real" tab, laid out for 1920x1080 with nothing to press. */
@Composable
fun Dashboard(live: TvState.Live) {
    val battery = live.battery
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(Modifier.weight(0.8f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
            Gauge(live.deviceName, battery)
            Spacer(Modifier.height(24.dp))
            StatusIndicators(battery)
        }
        Column(Modifier.weight(1.6f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
            Metrics(battery, live.cells)
            if (battery.temperaturesC.isNotEmpty()) {
                SectionTitle(R.string.rt_temperatures)
                TileGrid(battery.temperaturesC.mapIndexed { i, t -> Tile("%.1f°C".format(t), "T${i + 1}") }, columns = 4)
            }
            if (live.cells.isNotEmpty()) {
                SectionTitle(R.string.rt_cells)
                CellGrid(battery, live.cells)
            }
        }
    }
}

// ---- Charge ------------------------------------------------------------------------------------

@Composable
private fun Gauge(deviceName: String, battery: BatteryInfo) {
    val flowColor = when {
        battery.isCharging -> TvColors.Charging
        battery.isDischarging -> TvColors.Discharging
        else -> TvColors.Accent
    }
    Text(deviceName, style = TvType.Label.copy(fontSize = 22.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text("${battery.soc}%", style = TvType.Value.copy(fontSize = 96.sp, fontWeight = FontWeight.Bold, color = flowColor))
    Box(Modifier.fillMaxWidth().height(14.dp).background(TvColors.Outline, RoundedCornerShape(7.dp))) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(battery.soc.coerceIn(0, 100) / 100f)
                .background(flowColor, RoundedCornerShape(7.dp)),
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(
            when {
                battery.isCharging -> R.string.rt_charging
                battery.isDischarging -> R.string.rt_discharging
                else -> R.string.rt_time_idle
            },
        ),
        style = TvType.Value.copy(color = flowColor),
    )
    // Only when the pack really is charging or discharging: at rest there is no estimate, so none is shown.
    battery.hoursToFull?.let { Estimate(R.string.rt_time_charge, formatDuration(it)) }
    battery.hoursToEmpty?.let { Estimate(R.string.rt_time_discharge, formatDuration(it)) }
}

@Composable
private fun Estimate(@StringRes label: Int, value: String) {
    Spacer(Modifier.height(8.dp))
    Text(stringResource(label), style = TvType.Label)
    Text(value, style = TvType.Value)
}

@Composable
private fun StatusIndicators(battery: BatteryInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Indicator(R.string.rt_chg_mos, battery.chargeFetOn)
        Indicator(R.string.rt_dis_mos, battery.dischargeFetOn)
        Indicator(R.string.rt_balance, battery.isBalancing)
        Indicator(R.string.rt_protection, battery.protections.isNotEmpty(), TvColors.Warning)
        if (battery.protections.isNotEmpty()) {
            val labels = battery.protections.map { stringResource(protectionLabel(it)) }
            Text(labels.joinToString(", "), style = TvType.Body.copy(color = TvColors.Warning))
        }
    }
}

@Composable
private fun Indicator(@StringRes label: Int, on: Boolean, activeColor: Color = TvColors.Charging) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(16.dp).background(if (on) activeColor else TvColors.Outline, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text("${stringResource(label)} ${stringResource(if (on) R.string.rt_on else R.string.rt_off)}", style = TvType.Label.copy(color = if (on) activeColor else TvColors.TextDim))
    }
}

@StringRes
private fun protectionLabel(p: Protection): Int = when (p) {
    Protection.CELL_OVER_VOLTAGE -> R.string.prot_cell_over_voltage
    Protection.CELL_UNDER_VOLTAGE -> R.string.prot_cell_under_voltage
    Protection.PACK_OVER_VOLTAGE -> R.string.prot_pack_over_voltage
    Protection.PACK_UNDER_VOLTAGE -> R.string.prot_pack_under_voltage
    Protection.CHARGE_OVER_TEMPERATURE -> R.string.prot_charge_over_temperature
    Protection.CHARGE_UNDER_TEMPERATURE -> R.string.prot_charge_under_temperature
    Protection.DISCHARGE_OVER_TEMPERATURE -> R.string.prot_discharge_over_temperature
    Protection.DISCHARGE_UNDER_TEMPERATURE -> R.string.prot_discharge_under_temperature
    Protection.CHARGE_OVER_CURRENT -> R.string.prot_charge_over_current
    Protection.DISCHARGE_OVER_CURRENT -> R.string.prot_discharge_over_current
    Protection.SHORT_CIRCUIT -> R.string.prot_short_circuit
    Protection.FRONT_END_IC_ERROR -> R.string.prot_front_end_ic_error
    Protection.MOS_SOFTWARE_LOCK -> R.string.prot_mos_software_lock
}

// ---- Numbers -----------------------------------------------------------------------------------

private data class Tile(val value: String, val label: String, val color: Color = TvColors.Text)

@Composable
private fun Metrics(battery: BatteryInfo, cells: List<Double>) {
    val flowColor = when {
        battery.isCharging -> TvColors.Charging
        battery.isDischarging -> TvColors.Discharging
        else -> TvColors.Text
    }
    val high = cells.maxOrNull()
    val low = cells.minOrNull()
    val tiles = buildList {
        add(Tile("%.2f V".format(battery.totalVoltage), stringResource(R.string.rt_voltage)))
        add(Tile("%.2f A".format(battery.currentAmps), stringResource(R.string.rt_current), flowColor))
        add(Tile("%.1f W".format(battery.powerWatts), stringResource(R.string.rt_power), flowColor))
        add(Tile(formatEnergy(battery.remainingWh), stringResource(R.string.rt_energy)))
        add(Tile("%.1f Ah".format(battery.residualAh), stringResource(R.string.rt_capacity)))
        add(Tile("${battery.cycles}", stringResource(R.string.rt_cycles)))
        if (high != null && low != null) {
            add(Tile("%.3f V".format(high), stringResource(R.string.rt_vol_high)))
            add(Tile("%.3f V".format(low), stringResource(R.string.rt_vol_low)))
            add(Tile("%.3f V".format(high - low), stringResource(R.string.rt_vol_diff)))
            add(Tile("%.3f V".format(cells.average()), stringResource(R.string.rt_vol_avg)))
        }
    }
    TileGrid(tiles, columns = 4)
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Spacer(Modifier.height(12.dp))
    Text(stringResource(title), style = TvType.Label, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun TileGrid(tiles: List<Tile>, columns: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { MetricTile(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MetricTile(tile: Tile, modifier: Modifier = Modifier) {
    Column(
        modifier
            .border(BorderStroke(2.dp, TvColors.Outline), RoundedCornerShape(12.dp))
            .background(TvColors.Surface, RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(tile.value, style = TvType.Value.copy(fontSize = 26.sp, color = tile.color), maxLines = 1, textAlign = TextAlign.Center)
        Text(tile.label, style = TvType.Label, maxLines = 1, textAlign = TextAlign.Center)
    }
}

// ---- Cells -------------------------------------------------------------------------------------

/** Highest cell green, lowest amber (only when they differ), cells being balanced get a bright outline. */
@Composable
private fun CellGrid(battery: BatteryInfo, cells: List<Double>) {
    val high = cells.max()
    val low = cells.min()
    val spread = high - low > 0.001
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.withIndex().toList().chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (index, volts) ->
                    val color = when {
                        spread && volts == high -> TvColors.Charging
                        spread && volts == low -> TvColors.Discharging
                        else -> TvColors.Text
                    }
                    val balancing = battery.isCellBalancing(index)
                    Row(
                        Modifier
                            .weight(1f)
                            .border(BorderStroke(if (balancing) 3.dp else 1.dp, if (balancing) TvColors.Accent else TvColors.Outline), RoundedCornerShape(8.dp))
                            .background(TvColors.Surface, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${index + 1}", style = TvType.Label)
                        Text("%.3f V".format(volts), style = TvType.Body.copy(color = color), maxLines = 1)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

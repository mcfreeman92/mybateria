package com.mibateria.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mibateria.app.ble.ScannedDevice
import com.mibateria.tv.R
import com.mibateria.tv.TvState

@Composable
fun TvScreen(
    state: TvState,
    onGrantPermission: () -> Unit,
    onScan: () -> Unit,
    onSelect: (ScannedDevice) -> Unit,
    onChooseAnother: () -> Unit,
) {
    when (state) {
        TvState.NoBluetooth -> Message(R.string.state_no_bluetooth_title, stringResource(R.string.state_no_bluetooth_hint))
        TvState.BluetoothOff -> Message(R.string.state_bt_off_title, stringResource(R.string.state_bt_off_hint))
        TvState.NeedsPermission -> Message(
            R.string.state_permission_title,
            stringResource(R.string.state_permission_hint),
            action = R.string.action_grant to onGrantPermission,
        )
        is TvState.Choosing -> Choosing(state, onScan, onSelect)
        is TvState.Offline -> Message(
            stringResource(R.string.offline_title, state.deviceName),
            stringResource(R.string.offline_hint),
            error = state.error,
            action = R.string.action_choose_other to onChooseAnother,
        )
        is TvState.NoData -> Message(
            stringResource(R.string.nodata_title),
            stringResource(R.string.nodata_hint, state.deviceName),
            error = state.error,
            action = R.string.action_choose_other to onChooseAnother,
        )
        is TvState.Live -> Dashboard(state)
    }
}

@Composable
private fun Message(titleRes: Int, hint: String, error: String? = null, action: Pair<Int, () -> Unit>? = null) =
    Message(stringResource(titleRes), hint, error, action)

/** Centred explanation with an optional single D-pad button (focused from the start). */
@Composable
private fun Message(title: String, hint: String, error: String? = null, action: Pair<Int, () -> Unit>? = null) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = TvType.Title, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(hint, style = TvType.Body, color = TvColors.TextDim, textAlign = TextAlign.Center)
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.error_prefix, error), style = TvType.Body, color = TvColors.Warning, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(32.dp))
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            TvButton(stringResource(action.first), action.second, Modifier.focusRequester(focus))
        }
    }
}

@Composable
private fun Choosing(state: TvState.Choosing, onScan: () -> Unit, onSelect: (ScannedDevice) -> Unit) {
    LaunchedEffect(Unit) { onScan() }
    val firstFocus = remember { FocusRequester() }
    val hasDevices = state.devices.isNotEmpty()
    LaunchedEffect(hasDevices) { if (hasDevices) firstFocus.requestFocus() }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.choose_title), style = TvType.Title)
        Spacer(Modifier.height(8.dp))
        val subtitle = when {
            state.scanning -> R.string.choose_scanning
            !hasDevices -> R.string.choose_empty
            else -> null
        }
        if (subtitle != null) Text(stringResource(subtitle), style = TvType.Body, color = TvColors.TextDim, textAlign = TextAlign.Center)
        if (state.error != null) {
            Text(stringResource(R.string.error_prefix, state.error), style = TvType.Body, color = TvColors.Warning, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(0.6f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 4.dp),
        ) {
            items(state.devices, key = { it.address }) { device ->
                val modifier = if (device == state.devices.first()) Modifier.focusRequester(firstFocus) else Modifier
                TvButton("${device.name}   ·   ${device.address}", { onSelect(device) }, modifier.fillMaxWidth())
            }
            if (!state.scanning) {
                item { TvButton(stringResource(R.string.action_scan), onScan, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/** A D-pad button: the focused one gets a thick bright outline that can be seen from the sofa. */
@Composable
internal fun TvButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        modifier = modifier,
        interactionSource = interaction,
        shape = RoundedCornerShape(14.dp),
        color = if (focused) TvColors.Accent else TvColors.Surface,
        contentColor = if (focused) TvColors.Background else TvColors.Text,
        border = BorderStroke(if (focused) 4.dp else 2.dp, if (focused) TvColors.Text else TvColors.Outline),
    ) {
        Row(Modifier.padding(horizontal = 28.dp, vertical = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = TvType.Button, maxLines = 1)
        }
    }
}

/** Type scale for viewing from ~3 m: nothing is smaller than 18 sp. */
object TvType {
    val Title = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Bold, color = TvColors.Text)
    val Body = TextStyle(fontSize = 24.sp, color = TvColors.Text)
    val Button = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    val Label = TextStyle(fontSize = 18.sp, color = TvColors.TextDim)
    val Value = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = TvColors.Text)
}

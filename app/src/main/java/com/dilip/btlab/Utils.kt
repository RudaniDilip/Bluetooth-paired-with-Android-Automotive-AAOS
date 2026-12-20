package com.dilip.btlab

import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** In-app timeline of every Bluetooth event. Mirrors what you would grep in logcat. */
object EventLog {
    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines
    private val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    fun add(tag: String, msg: String) {
        Log.d("BtLab/$tag", msg)
        val line = "${fmt.format(Date())} [$tag] $msg"
        _lines.update { (listOf(line) + it).take(400) }
    }

    fun clear() { _lines.value = emptyList() }
}

fun ByteArray.toHex(): String = joinToString(" ") { "%02X".format(it) }

fun ByteArray.toPrintable(): String =
    String(map { if (it in 32..126) it.toInt().toChar() else '.' }.toCharArray())

fun profileStateName(state: Int): String = when (state) {
    BluetoothProfile.STATE_DISCONNECTED -> "DISCONNECTED"
    BluetoothProfile.STATE_CONNECTING -> "CONNECTING"
    BluetoothProfile.STATE_CONNECTED -> "CONNECTED"
    BluetoothProfile.STATE_DISCONNECTING -> "DISCONNECTING"
    else -> "UNKNOWN($state)"
}

fun profileName(profile: Int): String = when (profile) {
    BluetoothProfile.A2DP -> "A2DP"
    BluetoothProfile.HEADSET -> "HFP/HSP (Headset)"
    BluetoothProfile.GATT -> "GATT"
    BluetoothProfile.GATT_SERVER -> "GATT_SERVER"
    else -> "profile($profile)"
}

fun bondStateName(state: Int): String = when (state) {
    10 -> "BOND_NONE"
    11 -> "BONDING"
    12 -> "BONDED"
    else -> "BOND($state)"
}

fun adapterStateName(state: Int): String = when (state) {
    10 -> "OFF"
    11 -> "TURNING_ON"
    12 -> "ON"
    13 -> "TURNING_OFF"
    else -> "STATE($state)"
}

/** Headset audio state = SCO/eSCO link state. */
fun scoStateName(state: Int): String = when (state) {
    10 -> "AUDIO_DISCONNECTED (no SCO)"
    11 -> "AUDIO_CONNECTING"
    12 -> "AUDIO_CONNECTED (SCO up)"
    else -> "AUDIO($state)"
}

fun propsString(props: Int): String = buildList {
    if (props and BluetoothGattCharacteristic.PROPERTY_READ != 0) add("READ")
    if (props and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) add("WRITE")
    if (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) add("WRITE_NR")
    if (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) add("NOTIFY")
    if (props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) add("INDICATE")
}.joinToString("|").ifEmpty { "none" }

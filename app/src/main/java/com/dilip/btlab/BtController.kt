package com.dilip.btlab

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class Found(val address: String, val name: String?, val rssi: Int, val isBle: Boolean)
data class GattChar(val serviceUuid: UUID, val uuid: UUID, val props: Int)

/**
 * One class that wraps the public Android Bluetooth framework APIs so every layer is easy to find:
 *  - adapter / discovery / bonding        (Bluetooth Classic basics)
 *  - profile proxies (A2DP, HFP)          (profile connection state machines)
 *  - BLE scanner / advertiser             (LE)
 *  - GATT client and GATT server          (ATT/GATT)
 *
 * NOTE: the car-side roles (A2DP sink, HFP client, AVRCP controller, PBAP client, MAP client)
 * are system APIs and only exist inside an AOSP/AAOS build. See docs/LEARNING.md.
 */
@SuppressLint("MissingPermission")
class BtController(private val context: Context) {

    companion object {
        val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        val ECHO_SERVICE: UUID = UUID.fromString("5f6e0001-b5a3-f393-e0a9-e50e24dcca9e")
        val ECHO_CHAR: UUID = UUID.fromString("5f6e0002-b5a3-f393-e0a9-e50e24dcca9e")
    }

    private val manager: BluetoothManager? = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? = manager?.adapter

    private inline fun safe(tag: String, block: () -> Unit) {
        try {
            block()
        } catch (e: SecurityException) {
            EventLog.add(tag, "missing permission: ${e.message}")
        } catch (e: IllegalStateException) {
            EventLog.add(tag, "illegal state: ${e.message}")
        }
    }

    // ---------------- state exposed to UI ----------------
    private val _found = MutableStateFlow<List<Found>>(emptyList())
    val found: StateFlow<List<Found>> = _found

    private val _bonded = MutableStateFlow<List<Found>>(emptyList())
    val bonded: StateFlow<List<Found>> = _bonded

    private val _profiles = MutableStateFlow<List<String>>(emptyList())
    val profiles: StateFlow<List<String>> = _profiles

    private val _gattState = MutableStateFlow("Disconnected")
    val gattState: StateFlow<String> = _gattState

    private val _chars = MutableStateFlow<List<GattChar>>(emptyList())
    val chars: StateFlow<List<GattChar>> = _chars

    private val _lastValue = MutableStateFlow("")
    val lastValue: StateFlow<String> = _lastValue

    private val _serverStatus = MutableStateFlow("Stopped")
    val serverStatus: StateFlow<String> = _serverStatus

    private fun upsert(item: Found) = _found.update { list ->
        val i = list.indexOfFirst { it.address == item.address }
        if (i >= 0) list.toMutableList().also { it[i] = item.copy(name = item.name ?: list[i].name) }
        else list + item
    }

    // ---------------- system broadcasts ----------------
    private fun Intent.device(): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= 33)
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        else @Suppress("DEPRECATION") getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            safe("RX") {
                val dev = intent.device()
                val who = dev?.let { "${it.name ?: "?"} ${it.address}" } ?: "-"
                val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                val prev = intent.getIntExtra(BluetoothProfile.EXTRA_PREVIOUS_STATE, -1)
                when (intent.action) {
                    BluetoothAdapter.ACTION_STATE_CHANGED ->
                        EventLog.add("ADAPTER", "state ${adapterStateName(state)}")
                    BluetoothAdapter.ACTION_DISCOVERY_STARTED -> EventLog.add("DISCOVERY", "started")
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> EventLog.add("DISCOVERY", "finished")
                    BluetoothDevice.ACTION_FOUND -> if (dev != null) {
                        val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                        upsert(Found(dev.address, dev.name, rssi, isBle = false))
                        EventLog.add("DISCOVERY", "found $who rssi=$rssi")
                    }
                    BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                        val bs = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1)
                        val pbs = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, -1)
                        EventLog.add("BOND", "$who ${bondStateName(pbs)} -> ${bondStateName(bs)}")
                        refreshBonded()
                    }
                    BluetoothDevice.ACTION_ACL_CONNECTED -> EventLog.add("ACL", "connected $who")
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> EventLog.add("ACL", "disconnected $who")
                    BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                        EventLog.add("A2DP", "$who ${profileStateName(prev)} -> ${profileStateName(state)}")
                        refreshProfiles()
                    }
                    BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED ->
                        EventLog.add("A2DP", "$who playing=${state == BluetoothA2dp.STATE_PLAYING}")
                    BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                        EventLog.add("HFP", "$who ${profileStateName(prev)} -> ${profileStateName(state)}")
                        refreshProfiles()
                    }
                    BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED ->
                        EventLog.add("SCO", "$who ${scoStateName(state)}")
                }
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        EventLog.add("APP", if (adapter == null) "no Bluetooth adapter" else "adapter ready, enabled=${adapter.isEnabled}")
    }

    fun close() {
        safe("APP") {
            runCatching { context.unregisterReceiver(receiver) }
            stopBleScan(); disconnectGatt(); stopServer()
            a2dp?.let { adapter?.closeProfileProxy(BluetoothProfile.A2DP, it) }
            headset?.let { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, it) }
        }
    }

    // ---------------- discovery + bonding (Classic) ----------------
    fun startClassicDiscovery() = safe("DISCOVERY") {
        _found.update { list -> list.filter { it.isBle } }
        EventLog.add("DISCOVERY", "startDiscovery() -> ${adapter?.startDiscovery()}")
    }

    fun refreshBonded() = safe("BOND") {
        _bonded.value = adapter?.bondedDevices.orEmpty()
            .map { Found(it.address, it.name, 0, isBle = false) }
    }

    fun pair(address: String) = safe("BOND") {
        adapter?.cancelDiscovery()
        EventLog.add("BOND", "createBond($address) -> ${adapter?.getRemoteDevice(address)?.createBond()}")
    }

    // ---------------- profile proxies (A2DP + HFP) ----------------
    private var a2dp: BluetoothA2dp? = null
    private var headset: BluetoothHeadset? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dp = proxy as BluetoothA2dp
                BluetoothProfile.HEADSET -> headset = proxy as BluetoothHeadset
            }
            EventLog.add("PROFILE", "proxy connected: ${profileName(profile)}")
            refreshProfiles()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dp = null
                BluetoothProfile.HEADSET -> headset = null
            }
            EventLog.add("PROFILE", "proxy disconnected: ${profileName(profile)}")
            refreshProfiles()
        }
    }

    fun connectProfileProxies() = safe("PROFILE") {
        adapter?.getProfileProxy(context, profileListener, BluetoothProfile.A2DP)
        adapter?.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET)
    }

    fun refreshProfiles() = safe("PROFILE") {
        fun fmt(label: String, list: List<BluetoothDevice>?) =
            "$label: " + (list?.takeIf { it.isNotEmpty() }?.joinToString { "${it.name ?: "?"} (${it.address})" } ?: "none")
        _profiles.value = listOf(
            fmt("A2DP connected", a2dp?.connectedDevices),
            fmt("HFP connected", headset?.connectedDevices),
        )
    }

    // ---------------- BLE scan ----------------
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            safe("SCAN") {
                val d = result.device
                upsert(Found(d.address, result.scanRecord?.deviceName ?: d.name, result.rssi, isBle = true))
            }
        }

        override fun onScanFailed(errorCode: Int) {
            EventLog.add("SCAN", "failed, errorCode=$errorCode")
        }
    }

    fun startBleScan() = safe("SCAN") {
        val scanner = adapter?.bluetoothLeScanner ?: return@safe EventLog.add("SCAN", "no LE scanner (BT off?)")
        _found.update { list -> list.filter { !it.isBle } }
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        scanner.startScan(null, settings, scanCallback)
        EventLog.add("SCAN", "BLE scan started")
    }

    fun stopBleScan() = safe("SCAN") {
        adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        EventLog.add("SCAN", "BLE scan stopped")
    }

    // ---------------- GATT client ----------------
    private var gatt: BluetoothGatt? = null

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            EventLog.add("GATT", "connection state=${profileStateName(newState)} status=$status")
            _gattState.value = profileStateName(newState).lowercase().replaceFirstChar { it.uppercase() }
            safe("GATT") {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    g.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    g.close()
                    if (gatt === g) gatt = null
                    _chars.value = emptyList()
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val list = g.services.flatMap { s -> s.characteristics.map { GattChar(s.uuid, it.uuid, it.properties) } }
            _chars.value = list
            EventLog.add("GATT", "services discovered status=$status, ${g.services.size} services, ${list.size} characteristics")
        }

        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray, status: Int) =
            report("read", c.uuid, value, status)

        @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            if (Build.VERSION.SDK_INT < 33) report("read", c.uuid, c.value ?: ByteArray(0), status)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) =
            report("notify", c.uuid, value, BluetoothGatt.GATT_SUCCESS)

        @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT < 33) report("notify", c.uuid, c.value ?: ByteArray(0), BluetoothGatt.GATT_SUCCESS)
        }

        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            EventLog.add("GATT", "write ${c.uuid} status=$status")
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
            EventLog.add("GATT", "descriptor write ${d.uuid} status=$status")
        }

        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
            EventLog.add("GATT", "MTU=$mtu status=$status")
        }
    }

    private fun report(kind: String, uuid: UUID, value: ByteArray, status: Int) {
        val text = "${value.toHex()}  \"${value.toPrintable()}\""
        _lastValue.value = "$kind ${uuid.toString().take(8)}: $text"
        EventLog.add("GATT", "$kind $uuid status=$status value=$text")
    }

    fun connectGatt(address: String) = safe("GATT") {
        disconnectGatt()
        stopBleScan()
        val device = adapter?.getRemoteDevice(address) ?: return@safe
        _gattState.value = "Connecting"
        EventLog.add("GATT", "connectGatt($address, autoConnect=false, TRANSPORT_LE)")
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    fun disconnectGatt() = safe("GATT") {
        gatt?.disconnect()
    }

    private fun characteristic(service: UUID, uuid: UUID) = gatt?.getService(service)?.getCharacteristic(uuid)

    fun read(service: UUID, uuid: UUID) = safe("GATT") {
        val c = characteristic(service, uuid) ?: return@safe
        EventLog.add("GATT", "readCharacteristic($uuid) -> ${gatt?.readCharacteristic(c)}")
    }

    fun write(service: UUID, uuid: UUID, bytes: ByteArray) = safe("GATT") {
        val g = gatt ?: return@safe
        val c = characteristic(service, uuid) ?: return@safe
        if (Build.VERSION.SDK_INT >= 33) {
            g.writeCharacteristic(c, bytes, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION") run {
                c.value = bytes
                g.writeCharacteristic(c)
            }
        }
    }

    fun subscribe(service: UUID, uuid: UUID) = safe("GATT") {
        val g = gatt ?: return@safe
        val c = characteristic(service, uuid) ?: return@safe
        g.setCharacteristicNotification(c, true)
        val cccd = c.getDescriptor(CCCD) ?: return@safe EventLog.add("GATT", "no CCCD on $uuid")
        val value = if (c.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0)
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        else BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        if (Build.VERSION.SDK_INT >= 33) {
            g.writeDescriptor(cccd, value)
        } else {
            @Suppress("DEPRECATION") run {
                cccd.value = value
                g.writeDescriptor(cccd)
            }
        }
    }

    // ---------------- GATT server + advertiser (peripheral role) ----------------
    private var server: BluetoothGattServer? = null
    private var echoChar: BluetoothGattCharacteristic? = null
    private var echoValue: ByteArray = "hello".toByteArray()
    private val subscribers = mutableSetOf<BluetoothDevice>()
    private val connectedClients = mutableSetOf<String>()

    private val advCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            EventLog.add("ADV", "advertising started")
            _serverStatus.value = "Running (advertising Echo service)"
        }

        override fun onStartFailure(errorCode: Int) {
            EventLog.add("ADV", "advertising failed, errorCode=$errorCode")
            _serverStatus.value = "Advertise failed ($errorCode)"
        }
    }

    private val serverCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            safe("SERVER") {
                EventLog.add("SERVER", "${device.address} ${profileStateName(newState)} status=$status")
                if (newState == BluetoothProfile.STATE_CONNECTED) connectedClients += device.address
                else { connectedClients -= device.address; subscribers.remove(device) }
                _serverStatus.value = "Running, ${connectedClients.size} client(s)"
            }
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice, requestId: Int, offset: Int, characteristic: BluetoothGattCharacteristic,
        ) {
            safe("SERVER") {
                EventLog.add("SERVER", "read request from ${device.address} offset=$offset")
                val slice = if (offset <= echoValue.size) echoValue.copyOfRange(offset, echoValue.size) else ByteArray(0)
                server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
            }
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice, requestId: Int, characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean, responseNeeded: Boolean, offset: Int, value: ByteArray,
        ) {
            safe("SERVER") {
                echoValue = value
                EventLog.add("SERVER", "write from ${device.address}: ${value.toHex()} \"${value.toPrintable()}\"")
                if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                notifySubscribers(characteristic, value)
            }
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice, requestId: Int, descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean, responseNeeded: Boolean, offset: Int, value: ByteArray,
        ) {
            safe("SERVER") {
                if (descriptor.uuid == CCCD) {
                    val on = value.contentEquals(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    if (on) subscribers += device else subscribers.remove(device)
                    EventLog.add("SERVER", "${device.address} notifications ${if (on) "ON" else "OFF"}")
                }
                if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
            }
        }
    }

    private fun notifySubscribers(c: BluetoothGattCharacteristic, value: ByteArray) {
        for (d in subscribers) {
            if (Build.VERSION.SDK_INT >= 33) {
                server?.notifyCharacteristicChanged(d, c, false, value)
            } else {
                @Suppress("DEPRECATION") run {
                    c.value = value
                    server?.notifyCharacteristicChanged(d, c, false)
                }
            }
        }
    }

    fun startServer() = safe("SERVER") {
        if (server != null) return@safe
        val srv = manager?.openGattServer(context, serverCallback) ?: return@safe EventLog.add("SERVER", "openGattServer failed")
        val service = BluetoothGattService(ECHO_SERVICE, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        val ch = BluetoothGattCharacteristic(
            ECHO_CHAR,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_WRITE or
                BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ or BluetoothGattCharacteristic.PERMISSION_WRITE,
        )
        ch.addDescriptor(
            BluetoothGattDescriptor(CCCD, BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE)
        )
        service.addCharacteristic(ch)
        srv.addService(service)
        server = srv
        echoChar = ch

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(true).setTimeout(0).build()
        val data = AdvertiseData.Builder().setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(ECHO_SERVICE)).build()
        val scanResponse = AdvertiseData.Builder().setIncludeDeviceName(true).build()
        adapter?.bluetoothLeAdvertiser?.startAdvertising(settings, data, scanResponse, advCallback)
            ?: EventLog.add("ADV", "no LE advertiser on this device")
        _serverStatus.value = "Starting..."
    }

    fun stopServer() = safe("SERVER") {
        adapter?.bluetoothLeAdvertiser?.stopAdvertising(advCallback)
        server?.close()
        server = null
        subscribers.clear(); connectedClients.clear()
        _serverStatus.value = "Stopped"
        EventLog.add("SERVER", "stopped")
    }
}

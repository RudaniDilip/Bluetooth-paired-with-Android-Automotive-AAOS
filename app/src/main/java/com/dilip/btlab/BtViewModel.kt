package com.dilip.btlab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import java.util.UUID

class BtViewModel(app: Application) : AndroidViewModel(app) {
    private val bt = BtController(app.applicationContext)

    val found = bt.found
    val bonded = bt.bonded
    val profiles = bt.profiles
    val gattState = bt.gattState
    val chars = bt.chars
    val lastValue = bt.lastValue
    val serverStatus = bt.serverStatus

    fun startBleScan() = bt.startBleScan()
    fun stopBleScan() = bt.stopBleScan()
    fun startClassicDiscovery() = bt.startClassicDiscovery()
    fun refreshBonded() = bt.refreshBonded()
    fun pair(address: String) = bt.pair(address)
    fun connectProfileProxies() = bt.connectProfileProxies()
    fun refreshProfiles() = bt.refreshProfiles()
    fun connectGatt(address: String) = bt.connectGatt(address)
    fun disconnectGatt() = bt.disconnectGatt()
    fun read(service: UUID, uuid: UUID) = bt.read(service, uuid)
    fun write(service: UUID, uuid: UUID, text: String) = bt.write(service, uuid, text.toByteArray())
    fun subscribe(service: UUID, uuid: UUID) = bt.subscribe(service, uuid)
    fun startServer() = bt.startServer()
    fun stopServer() = bt.stopServer()

    override fun onCleared() = bt.close()
}

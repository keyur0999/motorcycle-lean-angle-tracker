package com.apexride.app.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.apexride.app.domain.models.Esp32ConnectionStatus
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

class Esp32BluetoothManager(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _connectionStatus = MutableStateFlow(Esp32ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<Esp32ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _latestLeanPacket = MutableStateFlow<Esp32LeanPacket?>(null)
    val latestLeanPacket: StateFlow<Esp32LeanPacket?> = _latestLeanPacket.asStateFlow()

    private val dataParser = Esp32DataParser()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var activeSocket: BluetoothSocket? = null
    private var connectionJob: Job? = null
    private var isUserDisconnectRequested = false

    var zeroOffsetDeg: Double = 0.0
    var invertAxis: Boolean = false

    companion object {
        // Standard Bluetooth Serial Port Profile (SPP) UUID
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        // ESP32 device name keywords
        val KNOWN_ESP32_NAMES = listOf("ESP32", "APEX", "RIDE", "MPU", "TELEMETRY", "MOTO")
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) return emptyList()
        return try {
            bluetoothAdapter.bondedDevices.toList()
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToEsp32(targetAddress: String? = null) {
        if (bluetoothAdapter == null) {
            _connectionStatus.value = Esp32ConnectionStatus.BLUETOOTH_OFF
            return
        }
        if (!bluetoothAdapter.isEnabled) {
            _connectionStatus.value = Esp32ConnectionStatus.BLUETOOTH_OFF
            return
        }

        isUserDisconnectRequested = false
        connectionJob?.cancel()

        connectionJob = scope.launch {
            _connectionStatus.value = Esp32ConnectionStatus.CONNECTING

            val pairedDevices = getPairedDevices()
            val targetDevice = if (targetAddress != null) {
                pairedDevices.find { it.address.equals(targetAddress, ignoreCase = true) }
            } else {
                // Find matching paired ESP32 device automatically
                pairedDevices.find { device ->
                    val name = device.name ?: ""
                    KNOWN_ESP32_NAMES.any { name.contains(it, ignoreCase = true) }
                } ?: pairedDevices.firstOrNull()
            }

            if (targetDevice == null) {
                _connectionStatus.value = Esp32ConnectionStatus.DISCONNECTED
                _connectedDeviceName.value = null
                return@launch
            }

            connectToDeviceInternal(targetDevice)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun connectToDeviceInternal(device: BluetoothDevice) {
        var socket: BluetoothSocket? = null
        try {
            _connectedDeviceName.value = device.name ?: device.address
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            bluetoothAdapter?.cancelDiscovery()

            socket.connect()
            activeSocket = socket
            _connectionStatus.value = Esp32ConnectionStatus.CONNECTED
            dataParser.resetFilter()

            val reader = BufferedReader(InputStreamReader(socket.inputStream))

            while (scope.isActive && socket.isConnected) {
                val line = reader.readLine() ?: break
                val packet = dataParser.parseLine(
                    line = line,
                    zeroOffsetDeg = zeroOffsetDeg,
                    invertAxis = invertAxis
                )
                if (packet != null) {
                    _latestLeanPacket.value = packet
                }
            }
        } catch (e: Exception) {
            // Connection failed or closed
        } finally {
            try {
                socket?.close()
            } catch (e: Exception) {}
            activeSocket = null

            if (!isUserDisconnectRequested) {
                _connectionStatus.value = Esp32ConnectionStatus.DISCONNECTED
            }
        }
    }

    fun disconnect() {
        isUserDisconnectRequested = true
        connectionJob?.cancel()
        try {
            activeSocket?.close()
        } catch (e: Exception) {}
        activeSocket = null
        _connectionStatus.value = Esp32ConnectionStatus.DISCONNECTED
        _latestLeanPacket.value = null
        _connectedDeviceName.value = null
    }

    /**
     * Tares the current sensor angle to 0° while the motorcycle is held upright.
     * Accounts for invertAxis so zeroOffsetDeg is always in the oriented frame.
     */
    fun tareZero(): Double {
        val currentPacket = _latestLeanPacket.value
        if (currentPacket != null) {
            zeroOffsetDeg = if (invertAxis) -currentPacket.rawAngleDeg else currentPacket.rawAngleDeg
        }
        return zeroOffsetDeg
    }

    fun release() {
        disconnect()
        scope.cancel()
    }
}

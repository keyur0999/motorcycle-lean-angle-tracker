package com.apexride.app.domain.models

enum class Esp32ConnectionStatus(val label: String) {
    DISCONNECTED("ESP32 Disconnected"),
    CONNECTING("Connecting to ESP32..."),
    CONNECTED("ESP32 Connected (MPU6050 Live)"),
    BLUETOOTH_OFF("Bluetooth Disabled"),
    PERMISSION_REQUIRED("Bluetooth Permission Needed")
}

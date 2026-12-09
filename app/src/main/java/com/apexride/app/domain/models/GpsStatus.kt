package com.apexride.app.domain.models

enum class GpsStatus(val label: String) {
    GPS_UNAVAILABLE("GPS UNAVAILABLE"),
    GPS_SEARCHING("GPS SEARCHING"),
    GPS_WEAK_SIGNAL("GPS WEAK SIGNAL"),
    GPS_CONNECTED("GPS CONNECTED")
}

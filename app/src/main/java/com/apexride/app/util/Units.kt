package com.apexride.app.util

enum class SpeedUnit(val label: String) {
    KMH("km/h"),
    MPH("mph");

    fun fromMps(mps: Double): Double {
        return when (this) {
            KMH -> mps * 3.6
            MPH -> mps * 2.23694
        }
    }

    fun toMps(value: Double): Double {
        return when (this) {
            KMH -> value / 3.6
            MPH -> value / 2.23694
        }
    }
}

enum class DistanceUnit(val label: String) {
    KILOMETERS("km"),
    MILES("mi");

    fun fromMeters(meters: Double): Double {
        return when (this) {
            KILOMETERS -> meters / 1000.0
            MILES -> meters / 1609.344
        }
    }
}

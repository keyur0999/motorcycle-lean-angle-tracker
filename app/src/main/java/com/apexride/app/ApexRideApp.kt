package com.apexride.app

import android.app.Application
import com.apexride.app.data.bluetooth.Esp32BluetoothManager
import com.apexride.app.data.database.ApexRideDatabase
import com.apexride.app.data.preferences.PreferenceManager
import com.apexride.app.data.sensors.SensorCollector
import com.apexride.app.domain.telemetry.LiveLeanRepository

class ApexRideApp : Application() {

    lateinit var preferenceManager: PreferenceManager
        private set

    lateinit var sensorCollector: SensorCollector
        private set

    lateinit var esp32BluetoothManager: Esp32BluetoothManager
        private set

    lateinit var liveLeanRepository: LiveLeanRepository
        private set

    override fun onCreate() {
        super.onCreate()
        ApexRideDatabase.getInstance(this)
        preferenceManager = PreferenceManager(this)
        sensorCollector = SensorCollector(this)
        esp32BluetoothManager = Esp32BluetoothManager(this)
        liveLeanRepository = LiveLeanRepository(
            sensorCollector = sensorCollector,
            preferenceManager = preferenceManager,
            esp32BluetoothManager = esp32BluetoothManager
        )
    }

    override fun onTerminate() {
        super.onTerminate()
        esp32BluetoothManager.release()
    }
}

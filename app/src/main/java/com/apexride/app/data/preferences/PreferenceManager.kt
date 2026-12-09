package com.apexride.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.MountingOrientation
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.SpeedUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_ride_prefs")

class PreferenceManager(private val context: Context) {

    companion object {
        val KEY_SPEED_UNIT = stringPreferencesKey("speed_unit")
        val KEY_CALIB_PITCH = floatPreferencesKey("calib_pitch")
        val KEY_CALIB_ROLL = floatPreferencesKey("calib_roll")
        val KEY_CALIB_YAW = floatPreferencesKey("calib_yaw")
        val KEY_CALIB_REF_UP_X = floatPreferencesKey("calib_ref_up_x")
        val KEY_CALIB_REF_UP_Y = floatPreferencesKey("calib_ref_up_y")
        val KEY_CALIB_REF_UP_Z = floatPreferencesKey("calib_ref_up_z")
        val KEY_CALIB_REF_RIGHT_X = floatPreferencesKey("calib_ref_right_x")
        val KEY_CALIB_REF_RIGHT_Y = floatPreferencesKey("calib_ref_right_y")
        val KEY_CALIB_REF_RIGHT_Z = floatPreferencesKey("calib_ref_right_z")
        val KEY_CALIB_ORIENTATION = stringPreferencesKey("calib_mounting_orientation")
        val KEY_CALIB_INVERT_SIGN = booleanPreferencesKey("calib_invert_sign")
        val KEY_CALIB_DONE = booleanPreferencesKey("calib_done")
        val KEY_CALIB_TIME = longPreferencesKey("calib_time")
        val KEY_DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")

        // ESP32 MPU6050 preferences
        val KEY_ESP32_ADDRESS = stringPreferencesKey("esp32_address")
        val KEY_ESP32_ZERO_OFFSET = floatPreferencesKey("esp32_zero_offset")
        val KEY_ESP32_INVERT_AXIS = booleanPreferencesKey("esp32_invert_axis")
    }

    val speedUnitFlow: Flow<SpeedUnit> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_SPEED_UNIT] ?: SpeedUnit.KMH.name
        try {
            SpeedUnit.valueOf(raw)
        } catch (e: Exception) {
            SpeedUnit.KMH
        }
    }

    val distanceUnitFlow: Flow<DistanceUnit> = speedUnitFlow.map { speedUnit ->
        when (speedUnit) {
            SpeedUnit.KMH -> DistanceUnit.KILOMETERS
            SpeedUnit.MPH -> DistanceUnit.MILES
        }
    }

    val calibrationFlow: Flow<CalibrationData> = context.dataStore.data.map { prefs ->
        val orientationRaw = prefs[KEY_CALIB_ORIENTATION] ?: MountingOrientation.AUTO.name
        val orientation = try {
            MountingOrientation.valueOf(orientationRaw)
        } catch (e: Exception) {
            MountingOrientation.AUTO
        }
        CalibrationData(
            pitchOffsetDeg = prefs[KEY_CALIB_PITCH] ?: 0f,
            rollOffsetDeg = prefs[KEY_CALIB_ROLL] ?: 0f,
            yawOffsetDeg = prefs[KEY_CALIB_YAW] ?: 0f,
            refUpX = prefs[KEY_CALIB_REF_UP_X] ?: 0f,
            refUpY = prefs[KEY_CALIB_REF_UP_Y] ?: 1f,
            refUpZ = prefs[KEY_CALIB_REF_UP_Z] ?: 0f,
            refRightX = prefs[KEY_CALIB_REF_RIGHT_X] ?: 1f,
            refRightY = prefs[KEY_CALIB_REF_RIGHT_Y] ?: 0f,
            refRightZ = prefs[KEY_CALIB_REF_RIGHT_Z] ?: 0f,
            mountingOrientation = orientation,
            invertLeanSign = prefs[KEY_CALIB_INVERT_SIGN] ?: false,
            isCalibrated = prefs[KEY_CALIB_DONE] ?: false,
            lastCalibratedTimestamp = prefs[KEY_CALIB_TIME] ?: 0L
        )
    }

    val disclaimerAcceptedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DISCLAIMER_ACCEPTED] ?: false
    }

    val esp32AddressFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ESP32_ADDRESS]
    }

    val esp32ZeroOffsetFlow: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[KEY_ESP32_ZERO_OFFSET] ?: 0f
    }

    val esp32InvertAxisFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ESP32_INVERT_AXIS] ?: false
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SPEED_UNIT] = unit.name
        }
    }

    suspend fun saveCalibration(calibration: CalibrationData) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CALIB_PITCH] = calibration.pitchOffsetDeg
            prefs[KEY_CALIB_ROLL] = calibration.rollOffsetDeg
            prefs[KEY_CALIB_YAW] = calibration.yawOffsetDeg
            prefs[KEY_CALIB_REF_UP_X] = calibration.refUpX
            prefs[KEY_CALIB_REF_UP_Y] = calibration.refUpY
            prefs[KEY_CALIB_REF_UP_Z] = calibration.refUpZ
            prefs[KEY_CALIB_REF_RIGHT_X] = calibration.refRightX
            prefs[KEY_CALIB_REF_RIGHT_Y] = calibration.refRightY
            prefs[KEY_CALIB_REF_RIGHT_Z] = calibration.refRightZ
            prefs[KEY_CALIB_ORIENTATION] = calibration.mountingOrientation.name
            prefs[KEY_CALIB_INVERT_SIGN] = calibration.invertLeanSign
            prefs[KEY_CALIB_DONE] = calibration.isCalibrated
            prefs[KEY_CALIB_TIME] = calibration.lastCalibratedTimestamp
        }
    }

    suspend fun setMountingOrientation(orientation: MountingOrientation) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CALIB_ORIENTATION] = orientation.name
        }
    }

    suspend fun setInvertLeanSign(invert: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CALIB_INVERT_SIGN] = invert
        }
    }

    suspend fun resetCalibration() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_CALIB_PITCH)
            prefs.remove(KEY_CALIB_ROLL)
            prefs.remove(KEY_CALIB_YAW)
            prefs.remove(KEY_CALIB_REF_UP_X)
            prefs.remove(KEY_CALIB_REF_UP_Y)
            prefs.remove(KEY_CALIB_REF_UP_Z)
            prefs.remove(KEY_CALIB_REF_RIGHT_X)
            prefs.remove(KEY_CALIB_REF_RIGHT_Y)
            prefs.remove(KEY_CALIB_REF_RIGHT_Z)
            prefs.remove(KEY_CALIB_DONE)
            prefs.remove(KEY_CALIB_TIME)
        }
    }

    suspend fun setDisclaimerAccepted(accepted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DISCLAIMER_ACCEPTED] = accepted
        }
    }

    suspend fun saveEsp32Address(address: String?) {
        context.dataStore.edit { prefs ->
            if (address != null) {
                prefs[KEY_ESP32_ADDRESS] = address
            } else {
                prefs.remove(KEY_ESP32_ADDRESS)
            }
        }
    }

    suspend fun saveEsp32ZeroOffset(offsetDeg: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ESP32_ZERO_OFFSET] = offsetDeg
        }
    }

    suspend fun setEsp32InvertAxis(invert: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ESP32_INVERT_AXIS] = invert
        }
    }
}

package com.dronedevacademy.djipilotapp.helpers

import dji.sdk.keyvalue.value.common.LocationCoordinate2D
import dji.v5.common.callback.CommonCallbacks
import dji.v5.manager.aircraft.simulator.InitializationSettings
import dji.v5.manager.aircraft.simulator.SimulatorManager

class DJISimulatorHelper {

    companion object {
        private const val TAG = "DJISimulatorHelper"
    }

    private val simulatorManager = SimulatorManager.getInstance()

    fun isSimulatorEnabled(): Boolean {
        return simulatorManager.isSimulatorEnabled
    }

    fun enableSimulator(
        latitude: Double,
        longitude: Double,
        satelliteCount: Int,
        callBack: dji.v5.common.callback.CommonCallbacks.CompletionCallback
    ) {
        val location = LocationCoordinate2D(latitude, longitude)
        val setting = InitializationSettings.createInstance(location, satelliteCount)
        simulatorManager.enableSimulator(setting, callBack)
    }

    fun disableSimulator(callback: CommonCallbacks.CompletionCallback) {
        simulatorManager.disableSimulator(callback)
    }

}
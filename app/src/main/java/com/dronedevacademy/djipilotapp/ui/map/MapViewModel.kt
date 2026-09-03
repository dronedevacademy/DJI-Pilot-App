package com.dronedevacademy.djipilotapp.ui.map

import android.R
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.dronedevacademy.djipilotapp.helpers.DJISimulatorHelper
import dji.sdk.keyvalue.key.FlightControllerKey
import dji.sdk.keyvalue.key.KeyTools
import dji.sdk.keyvalue.value.common.LocationCoordinate3D
import dji.v5.common.callback.CommonCallbacks
import dji.v5.common.error.IDJIError
import dji.v5.manager.KeyManager

class MapViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "MapViewModel"
        private const val DEFAULT_SATELLITE_COUNT = 15
    }

    enum class SimulatorState {
        OFF,
        LOADING,
        ON
    }

    private val simulatorHelper = DJISimulatorHelper()
    val simulatorMessage = MutableLiveData<String>()
    val simulatorState = MutableLiveData(SimulatorState.OFF)

    //--------------------------------------------------------------
    private val keyManager = KeyManager.getInstance()

    val drone3DLocation = MutableLiveData<LocationCoordinate3D>()

    // ─────────────────────────────────────────────────────────
    // Start / Stop Listeners
    // ─────────────────────────────────────────────────────────

    fun startListeners(){
        Log.i(TAG, "startListeners")
        startDroneLocationListener()
    }

    fun stopListeners(){
        keyManager.cancelListen(this)
    }

    // ─────────────────────────────────────────────────────────
    // DJI Simulator
    // ─────────────────────────────────────────────────────────

    private fun startDroneLocationListener(){
        Log.i(TAG, "startDroneLocationListener")
        keyManager.listen(
            KeyTools.createKey(FlightControllerKey.KeyAircraftLocation3D),
            this,
            object : CommonCallbacks.KeyListener<LocationCoordinate3D>{
                override fun onValueChange(
                    oldLocation: LocationCoordinate3D?,
                    newLocation: LocationCoordinate3D?
                ) {
                    if (newLocation!=null){
                        drone3DLocation.postValue(newLocation)
                    }
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // DJI Simulator
    // ─────────────────────────────────────────────────────────

    fun checkSimulatorStatus() {
        val enabled = simulatorHelper.isSimulatorEnabled()
        simulatorState.postValue(
            if (enabled) SimulatorState.ON else SimulatorState.OFF
        )
    }

    private fun startSimulator(latitude: Double, longitude: Double) {
        simulatorHelper.enableSimulator(
            latitude,
            longitude,
            DEFAULT_SATELLITE_COUNT,
            object : CommonCallbacks.CompletionCallback {
                override fun onSuccess() {
                    Log.i(TAG, "onSuccess: Simulator Started")
                    simulatorState.postValue(SimulatorState.ON)
                    simulatorMessage.postValue("Simulator Started")
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: Simulator start failed $error")
                    simulatorState.postValue(SimulatorState.OFF)
                    simulatorMessage.postValue("Simulator start failed $error")
                }

            }
        )
    }

    private fun stopSimulator() {
        simulatorHelper.disableSimulator(object : CommonCallbacks.CompletionCallback {
            override fun onSuccess() {
                Log.i(TAG, "onSuccess: Simulator Stopped")
                simulatorState.postValue(SimulatorState.OFF)
                simulatorMessage.postValue("Simulator Stopped")
            }

            override fun onFailure(error: IDJIError) {
                Log.e(TAG, "onFailure: Simulator stopped failed $error")
                simulatorState.postValue(SimulatorState.ON)
                simulatorMessage.postValue("Simulator stop failed $error")
            }

        })
    }

    fun toggleSimulator(latitude: Double, longitude: Double) {
        if (simulatorState.value == SimulatorState.LOADING) return
        if (simulatorHelper.isSimulatorEnabled()) {
            simulatorState.value = SimulatorState.LOADING
            stopSimulator()
        } else {
            simulatorState.value = SimulatorState.LOADING
            startSimulator(latitude, longitude)
        }
    }
}
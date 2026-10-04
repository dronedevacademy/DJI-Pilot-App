package com.dronedevacademy.djipilotapp.ui.map

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.dronedevacademy.djipilotapp.helpers.DJISimulatorHelper
import dji.sdk.keyvalue.key.FlightControllerKey
import dji.sdk.keyvalue.key.KeyTools
import dji.sdk.keyvalue.value.common.Attitude
import dji.sdk.keyvalue.value.common.EmptyMsg
import dji.sdk.keyvalue.value.common.LocationCoordinate2D
import dji.sdk.keyvalue.value.common.LocationCoordinate3D
import dji.sdk.keyvalue.value.flightcontroller.GoHomeState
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

    enum class TakeOffState {
        IDLE,
        TAKING_OFF,
        FLYING,
        LANDING
    }

    private val simulatorHelper = DJISimulatorHelper()
    val simulatorMessage = MutableLiveData<String>()
    val simulatorState = MutableLiveData(SimulatorState.OFF)

    //--------------------------------------------------------------
    private val keyManager = KeyManager.getInstance()

    val drone3DLocation = MutableLiveData<LocationCoordinate3D>()

    val droneAttitude = MutableLiveData<Attitude>()

    val takeOffState = MutableLiveData(TakeOffState.IDLE)

    val isFlying = MutableLiveData<Boolean>()

    val isLandingConfirmationNeeded = MutableLiveData<Boolean>()

    val homePointLocation = MutableLiveData<LocationCoordinate2D>()

    val rthState = MutableLiveData<GoHomeState>()


    // ─────────────────────────────────────────────────────────
    // Start / Stop Listeners
    // ─────────────────────────────────────────────────────────

    fun startListeners() {
        Log.i(TAG, "startListeners")
        startDroneLocationListener()
        startDroneAttitudeListener()
        startFlightStatusListener()
        startGoHomeStatusListener()
        startLandingConfirmationNeededListener()

        // call here only one time
        getHomePointLocation()
    }

    fun stopListeners() {
        keyManager.cancelListen(this)
    }

    // ─────────────────────────────────────────────────────────
    // DJI Location
    // ─────────────────────────────────────────────────────────

    private fun startDroneLocationListener() {
        Log.i(TAG, "startDroneLocationListener")
        keyManager.listen(
            KeyTools.createKey(FlightControllerKey.KeyAircraftLocation3D),
            this,
            object : CommonCallbacks.KeyListener<LocationCoordinate3D> {
                override fun onValueChange(
                    oldLocation: LocationCoordinate3D?,
                    newLocation: LocationCoordinate3D?
                ) {
                    if (newLocation != null) {
                        drone3DLocation.postValue(newLocation)
                    }
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // DJI Attitude
    // ─────────────────────────────────────────────────────────

    private fun startDroneAttitudeListener() {
        keyManager.listen(
            KeyTools.createKey(FlightControllerKey.KeyAircraftAttitude),
            this,
            object : CommonCallbacks.KeyListener<Attitude> {
                override fun onValueChange(
                    oldValue: Attitude?,
                    newValue: Attitude?
                ) {
                    droneAttitude.postValue(newValue)
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // Drone Takeoff/Landing
    // ─────────────────────────────────────────────────────────

    private fun startFlightStatusListener() {
        keyManager.listen(
            KeyTools.createKey(FlightControllerKey.KeyIsFlying),
            this,
            object : CommonCallbacks.KeyListener<Boolean> {
                override fun onValueChange(oldValue: Boolean?, newValue: Boolean?) {
                    isFlying.postValue(newValue)
                    when (newValue) {
                        true -> {
                            if (takeOffState.value != TakeOffState.LANDING)
                                takeOffState.postValue(TakeOffState.FLYING)
                        }

                        false -> {
                            takeOffState.postValue(TakeOffState.IDLE)
                        }

                        else -> {}
                    }
                }

            }
        )
    }

    private fun startTakeOff() {
        keyManager.performAction(
            KeyTools.createKey(FlightControllerKey.KeyStartTakeoff),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg> {
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: start takeoff")
                    takeOffState.postValue(TakeOffState.TAKING_OFF)
                }

                override fun onFailure(error: IDJIError) {
                    Log.i(TAG, "onFailure: start takeoff $error")
                    takeOffState.postValue(TakeOffState.IDLE)
                }

            }
        )
    }

    private fun stopTakeOff() {
        keyManager.performAction(
            KeyTools.createKey(FlightControllerKey.KeyStopTakeoff),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg> {
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: stop takeoff")
                    takeOffState.postValue(TakeOffState.IDLE)
                }

                override fun onFailure(p0: IDJIError) {
                    Log.e(TAG, "onFailure: stop takeoff")
                }

            }
        )
    }

    private fun startLanding() {
        keyManager.performAction(
            KeyTools.createKey(FlightControllerKey.KeyStartAutoLanding),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg> {
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: start landing")
                    takeOffState.postValue(TakeOffState.LANDING)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: start landing $error")
                    takeOffState.postValue(TakeOffState.FLYING)
                }

            }
        )
    }

    fun stopLanding() {
        keyManager.performAction(
            KeyTools.createKey(FlightControllerKey.KeyStopAutoLanding),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg> {
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: stop landing")
                    takeOffState.postValue(TakeOffState.FLYING)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: stopLanding $error")
                }

            }
        )
    }

    fun toggleTakeOff() {
        when (takeOffState.value) {
            TakeOffState.IDLE -> {
                startTakeOff()
            }
            TakeOffState.FLYING -> {
                startLanding()
            }
            TakeOffState.TAKING_OFF -> {
                stopTakeOff()
            }
            TakeOffState.LANDING -> {
                stopLanding()
            }
            null ->{}
        }
    }

    private fun startLandingConfirmationNeededListener(){
        keyManager.listen(
            KeyTools.createKey(FlightControllerKey.KeyIsLandingConfirmationNeeded),
            this,
            object : CommonCallbacks.KeyListener<Boolean>{
                override fun onValueChange(oldValue: Boolean?, newValue: Boolean?) {
                    isLandingConfirmationNeeded.postValue(newValue)
                }

            }
        )
    }

    fun confirmLanding(){
        keyManager.performAction(
            KeyTools.createKey(FlightControllerKey.KeyConfirmLanding),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg>{
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: confirm landing")
                    takeOffState.postValue(TakeOffState.IDLE)
                }

                override fun onFailure(p0: IDJIError) {
                    Log.e(TAG, "onFailure: confirm landing")
                    takeOffState.postValue(TakeOffState.FLYING)
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // Drone RTH
    // ─────────────────────────────────────────────────────────

    private fun getHomePointLocation(){
        keyManager.getValue(
            KeyTools.createKey(FlightControllerKey.KeyHomeLocation),
            object : CommonCallbacks.CompletionCallbackWithParam<LocationCoordinate2D>{
                override fun onSuccess(location: LocationCoordinate2D?) {
                    Log.i(TAG, "onSuccess: home point location ${location?.latitude} , ${location?.longitude}")
                    homePointLocation.postValue(location)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: home point location error $error")
                }

            }
        )
    }

    private fun setHomePointLocation (locationCoordinate2D: LocationCoordinate2D){
        keyManager.setValue(
            KeyTools.createKey(FlightControllerKey.KeyHomeLocation),
            locationCoordinate2D,
            object : CommonCallbacks.CompletionCallback{
                override fun onSuccess() {
                    Log.i(TAG, "onSuccess: set home point location")
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: set home point location error $error")
                }

            }
        )
    }

    private fun startRTH(){
        keyManager.performAction(
            KeyTools.createKey(FlightControllerKey.KeyStartGoHome),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg>{
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: start go home action")
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: start go home action error $error", )
                }

            }
        )
    }

    private fun stopRTH(){
        keyManager.performAction(
            KeyTools.createKey(FlightControllerKey.KeyStopGoHome),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg>{
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: stop go home action")
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: stop go home action error $error")
                }

            }
        )
    }

    private fun startGoHomeStatusListener(){
        keyManager.listen(
            KeyTools.createKey(FlightControllerKey.KeyGoHomeStatus),
            this,
            object : CommonCallbacks.KeyListener<GoHomeState>{
                override fun onValueChange(
                    oldState: GoHomeState?,
                    newState: GoHomeState?
                ) {
                    rthState.postValue(newState)
                }

            }
        )
    }

    fun toggleHomePoint(){
        when (rthState.value){
            GoHomeState.RETURNING_TO_HOME -> {
                stopRTH()
            }
            GoHomeState.LANDING -> {
                stopRTH()
            }
            else -> {
                if (isFlying.value == true || takeOffState.value == TakeOffState.FLYING){
                    startRTH()
                }else{
                    setHomePointLocation(
                        LocationCoordinate2D(
                            drone3DLocation.value?.latitude,
                            drone3DLocation.value?.longitude
                        )
                    )
                }
            }
        }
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
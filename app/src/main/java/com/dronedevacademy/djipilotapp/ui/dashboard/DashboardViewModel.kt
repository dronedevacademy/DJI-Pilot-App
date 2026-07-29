package com.dronedevacademy.djipilotapp.ui.dashboard

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import dji.sdk.keyvalue.key.BatteryKey
import dji.sdk.keyvalue.key.CameraKey
import dji.sdk.keyvalue.key.FlightControllerKey
import dji.sdk.keyvalue.key.KeyTools
import dji.sdk.keyvalue.key.ProductKey
import dji.sdk.keyvalue.value.camera.CameraType
import dji.sdk.keyvalue.value.flightcontroller.GPSSignalLevel
import dji.sdk.keyvalue.value.product.ProductType
import dji.v5.common.callback.CommonCallbacks
import dji.v5.common.error.IDJIError
import dji.v5.common.register.DJISDKInitEvent
import dji.v5.manager.KeyManager
import dji.v5.manager.SDKManager
import dji.v5.manager.interfaces.SDKManagerCallback

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "DashboardViewModel"    
    }

    private var isSdkInitialized = false
    val isProductConnected = MutableLiveData<Boolean>()
    val productStatus = MutableLiveData<String>()
    val productInfo = MutableLiveData<ProductType>()
    val cameraInfo = MutableLiveData<CameraType>()
    val serialNumber = MutableLiveData<String>()
    val batteryRemainingPercentage = MutableLiveData<Int>()
    val gpsSignalLevel = MutableLiveData<GPSSignalLevel>()

    // ─────────────────────────────────────────────────────────
    // Start/Stop Listeners
    // ─────────────────────────────────────────────────────────
    fun startListeners() {
        Log.i(TAG, "startListeners")
        startProductConnectionListener()
        startBatteryRemainingPercentageListener()
        startGPSSignalLevelListener()
    }

    fun stopListeners() {
        Log.i(TAG, "stopListeners")
        cancelDJIListener()
    }


    // ─────────────────────────────────────────────────────────
    // Product Connection
    // ─────────────────────────────────────────────────────────
    fun startProductConnectionListener() {
        KeyManager.getInstance().listen(
            KeyTools.createKey(ProductKey.KeyConnection),
            this,
            object : CommonCallbacks.KeyListener<Boolean> {
                override fun onValueChange(oldValue: Boolean?, newValue: Boolean?) {
                    isProductConnected.postValue(newValue)
                }

            }
        )
    }

    fun cancelDJIListener() {
        KeyManager.getInstance().cancelListen(this)
    }

    // ─────────────────────────────────────────────────────────
    // Battery Percentage
    // ─────────────────────────────────────────────────────────

    fun startBatteryRemainingPercentageListener() {
        KeyManager.getInstance().listen(
            KeyTools.createKey(BatteryKey.KeyChargeRemainingInPercent),
            this,
            object : CommonCallbacks.KeyListener<Int> {
                override fun onValueChange(p0: Int?, p1: Int?) {
                    batteryRemainingPercentage.postValue(p1)
                }
            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // GPS Signal Level
    // ─────────────────────────────────────────────────────────
    fun startGPSSignalLevelListener() {
        KeyManager.getInstance().listen(
            KeyTools.createKey(FlightControllerKey.KeyGPSSignalLevel),
            this,
            object : CommonCallbacks.KeyListener<GPSSignalLevel> {
                override fun onValueChange(
                    p0: GPSSignalLevel?,
                    p1: GPSSignalLevel?
                ) {
                    gpsSignalLevel.postValue(p1)
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // Product Info
    // ─────────────────────────────────────────────────────────
    fun getProductInfo() {
        KeyManager.getInstance().getValue(
            KeyTools.createKey(ProductKey.KeyProductType),
            object : CommonCallbacks.CompletionCallbackWithParam<ProductType> {
                override fun onSuccess(info: ProductType?) {
                    productInfo.postValue(info)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: $error")
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // Camera Name
    // ─────────────────────────────────────────────────────────
    fun getCameraInfo() {
        KeyManager.getInstance().getValue(
            KeyTools.createKey(CameraKey.KeyCameraType),
            object : CommonCallbacks.CompletionCallbackWithParam<CameraType> {
                override fun onSuccess(type: CameraType?) {
                    cameraInfo.postValue(type)
                }

                override fun onFailure(erro: IDJIError) {
                    Log.e(TAG, "onFailure: $erro")
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // Serial Number
    // ─────────────────────────────────────────────────────────
    fun getProductSerialNumber() {
        KeyManager.getInstance().getValue(
            KeyTools.createKey(FlightControllerKey.KeySerialNumber),
            object : CommonCallbacks.CompletionCallbackWithParam<String> {
                override fun onSuccess(number: String?) {
                    serialNumber.postValue(number)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: $error")
                }

            }
        )
    }

    // ─────────────────────────────────────────────────────────
    // DJI SDK Registration
    // ─────────────────────────────────────────────────────────
    fun startSDKRegistration() {

        if (isSdkInitialized) {
            Log.i(TAG, "startSDKRegistration: already initialized")
            return
        }

        isSdkInitialized = true

        val appContext = getApplication<Application>().applicationContext

        SDKManager.getInstance().init(appContext, object : SDKManagerCallback {
            override fun onInitProcess(event: DJISDKInitEvent?, totalProcess: Int) {
                Log.i(TAG, "onInitProcess: ")
                if (event == DJISDKInitEvent.INITIALIZE_COMPLETE) {
                    SDKManager.getInstance().registerApp()
                }
            }

            override fun onRegisterSuccess() {
                Log.i(TAG, "onRegisterSuccess: ")
                productStatus.postValue("SDK Registration Success")
                startListeners()
            }

            override fun onRegisterFailure(error: IDJIError?) {
                Log.i(TAG, "onRegisterFailure: ")
                isSdkInitialized = false
                productStatus.postValue("SDK Registration Failed")
            }

            override fun onProductConnect(productId: Int) {
                Log.i(TAG, "onProductConnect: ")
                productStatus.postValue("Product Connected")
                isProductConnected.postValue(true)
            }

            override fun onProductDisconnect(productId: Int) {
                Log.i(TAG, "onProductDisconnect: ")
                productStatus.postValue("Product Disconnected")
                isProductConnected.postValue(false)
            }

            override fun onProductChanged(productId: Int) {
                Log.i(TAG, "onProductChanged: ")
            }

            override fun onDatabaseDownloadProgress(current: Long, total: Long) {
                Log.i(TAG, "onDatabaseDownloadProgress: ${current / total}")
            }
        })
    }

}
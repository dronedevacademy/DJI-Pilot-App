package com.dronedevacademy.djipilotapp.ui.fpv

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import dji.sdk.keyvalue.key.CameraKey
import dji.sdk.keyvalue.key.KeyTools
import dji.sdk.keyvalue.value.camera.CameraMode
import dji.sdk.keyvalue.value.common.ComponentIndexType
import dji.sdk.keyvalue.value.common.EmptyMsg
import dji.v5.common.callback.CommonCallbacks
import dji.v5.common.error.IDJIError
import dji.v5.manager.KeyManager
import dji.v5.manager.datacenter.MediaDataCenter
import dji.v5.manager.interfaces.ICameraStreamManager

class FpvViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "FpvViewModel"
    }

    private val mediaDataCenter = MediaDataCenter.getInstance()
    val cameraList: MutableLiveData<List<ComponentIndexType?>> = MutableLiveData()
    private lateinit var availableCameraUpdateListener: ICameraStreamManager.AvailableCameraUpdatedListener

    private val keyManager = KeyManager.getInstance()
    val cameraMode = MutableLiveData(CameraMode.PHOTO_NORMAL)

    // ─────────────────────────────────────────────────────────
    // FPV Widget
    // ─────────────────────────────────────────────────────────

    fun getAvailableCameraList() {

        if (::availableCameraUpdateListener.isInitialized) {
            mediaDataCenter
                .cameraStreamManager
                .removeAvailableCameraUpdatedListener(availableCameraUpdateListener)
        }

        availableCameraUpdateListener =
            object : ICameraStreamManager.AvailableCameraUpdatedListener {
                override fun onAvailableCameraUpdated(availableCameraList: List<ComponentIndexType?>) {
                    Log.i(TAG, "onAvailableCameraUpdated: size : ${availableCameraList.size}")
                    cameraList.postValue(availableCameraList)
                }

                override fun onCameraStreamEnableUpdate(cameraStreamEnableMap: Map<ComponentIndexType?, Boolean?>) {
                    super.onCameraStreamEnableUpdate(cameraStreamEnableMap)
                    Log.i(TAG, "onCameraStreamEnableUpdate: $cameraStreamEnableMap")
                }

            }

        mediaDataCenter
            .cameraStreamManager
            .removeAvailableCameraUpdatedListener(availableCameraUpdateListener)

    }

    // ─────────────────────────────────────────────────────────
    // Camera Mode
    // ─────────────────────────────────────────────────────────

    fun getCameraMode() {
        keyManager.getValue(
            KeyTools.createKey(CameraKey.KeyCameraMode),
            object : CommonCallbacks.CompletionCallbackWithParam<CameraMode> {
                override fun onSuccess(mode: CameraMode?) {
                    Log.i(TAG, "onSuccess: Camera Mode is $mode")
                    cameraMode.postValue(mode)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: get camera mode error $error")
                }

            }
        )
    }

    private fun setCameraMode(mode: CameraMode) {
        keyManager.setValue(
            KeyTools.createKey(CameraKey.KeyCameraMode),
            mode,
            object : CommonCallbacks.CompletionCallback {
                override fun onSuccess() {
                    Log.i(TAG, "onSuccess: set camera mode was successful to $mode")
                    cameraMode.postValue(mode)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: error in setting camera mode $error")
                }

            }
        )
    }

    fun toggleCameraMode() {
        when (cameraMode.value) {
            CameraMode.PHOTO_NORMAL -> {
                setCameraMode(CameraMode.VIDEO_NORMAL)
            }
            CameraMode.VIDEO_NORMAL -> {
                setCameraMode(CameraMode.PHOTO_NORMAL)
            }
            else -> {}
        }
    }

    // ─────────────────────────────────────────────────────────
    // Photo Mode
    // ─────────────────────────────────────────────────────────

    private fun shootPhoto(){
        keyManager.performAction(
            KeyTools.createKey(CameraKey.KeyStartShootPhoto),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg>{
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: shooting photo was successful")
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: error in shooting photo $error")
                }

            }
        )
    }

    fun toggleCameraAction(){
        when(cameraMode.value){
            CameraMode.PHOTO_NORMAL -> {
                shootPhoto()
            }
            CameraMode.VIDEO_NORMAL -> {
                // start video record
            }
            else -> {}
        }
    }

}
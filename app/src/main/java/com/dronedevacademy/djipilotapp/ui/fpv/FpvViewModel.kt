package com.dronedevacademy.djipilotapp.ui.fpv

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import dji.sdk.keyvalue.key.CameraKey
import dji.sdk.keyvalue.key.KeyTools
import dji.sdk.keyvalue.value.camera.CameraMode
import dji.sdk.keyvalue.value.camera.CameraStorageInfos
import dji.sdk.keyvalue.value.camera.CameraStorageLocation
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

    val isVideoRecording : MutableLiveData<Boolean> = MutableLiveData()

    val recordingTime : MutableLiveData<Int> = MutableLiveData()

    val cameraStorageInfos : MutableLiveData<CameraStorageInfos?> = MutableLiveData()

    // ─────────────────────────────────────────────────────────
    // Start / Stop Listener
    // ─────────────────────────────────────────────────────────

    fun startListeners(){
        Log.i(TAG, "startListeners")
        isRecordingVideo()
    }

    fun stopListeners(){
        keyManager.cancelListen(this)
    }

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
                    Log.i(TAG, "onCameraStreamEnableUpdate: $cameraStreamEnableMap")
                }

            }

        mediaDataCenter
            .cameraStreamManager
            .addAvailableCameraUpdatedListener(availableCameraUpdateListener)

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
            else -> {
                setCameraMode(CameraMode.PHOTO_NORMAL)
            }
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
                if (isVideoRecording.value ==true)
                    stopVideoRecord()
                else
                    startVideoRecord()
            }
            else -> {}
        }
    }

    // ─────────────────────────────────────────────────────────
    // Video
    // ─────────────────────────────────────────────────────────


    private fun startVideoRecord(){
        keyManager.performAction(
            KeyTools.createKey(CameraKey.KeyStartRecord),
            object: CommonCallbacks.CompletionCallbackWithParam<EmptyMsg>{
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: record video started")
                    isVideoRecording.postValue(true)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: error in starting video record $error")
                }

            }
        )
    }

    private fun stopVideoRecord(){
        keyManager.performAction(
            KeyTools.createKey(CameraKey.KeyStopRecord),
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg>{
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: recording video stopped")
                    isVideoRecording.postValue(false)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: error in stopping record video $error")
                }

            }
        )
    }

    private fun isRecordingVideo(){
        keyManager.listen(
            KeyTools.createKey(CameraKey.KeyIsRecording),
            this,
            object: CommonCallbacks.KeyListener<Boolean>{
                override fun onValueChange(oldValue: Boolean?, newValue: Boolean?) {
                    isVideoRecording.postValue(newValue)
                }

            }
        )
    }

    fun startRecordTimeListener(){
        keyManager.listen(
            KeyTools.createKey(CameraKey.KeyRecordingTime),
            this,
            object : CommonCallbacks.KeyListener<Int>{
                override fun onValueChange(oldValue: Int?, newValue: Int?) {
                    recordingTime.postValue(newValue)
                }

            }
        )
    }

    fun stopRecordTimeListener(){
        keyManager.cancelListen(CameraKey.KeyRecordingTime)
    }

    // ─────────────────────────────────────────────────────────
    // Storage
    // ─────────────────────────────────────────────────────────

    fun getStorageInfo(){
        keyManager.getValue(
            KeyTools.createKey(CameraKey.KeyCameraStorageInfos),
            object: CommonCallbacks.CompletionCallbackWithParam<CameraStorageInfos>{
                override fun onSuccess(info: CameraStorageInfos?) {
                    cameraStorageInfos.postValue(info)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: error in getting storage info $error")
                }

            }
        )
    }

    fun formatStorage(){
        keyManager.performAction(
            KeyTools.createKey(CameraKey.KeyFormatStorage),
            CameraStorageLocation.SDCARD,
            object : CommonCallbacks.CompletionCallbackWithParam<EmptyMsg>{
                override fun onSuccess(p0: EmptyMsg?) {
                    Log.i(TAG, "onSuccess: storage formatted")
                    // The camera needs a moment before it reports correct values after format
                    Handler(Looper.getMainLooper()).postDelayed({getStorageInfo()},1000)
                }

                override fun onFailure(error: IDJIError) {
                    Log.e(TAG, "onFailure: SD card format error $error")
                }

            }
        )
    }

}
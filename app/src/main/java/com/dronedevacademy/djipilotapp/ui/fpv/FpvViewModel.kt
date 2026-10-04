package com.dronedevacademy.djipilotapp.ui.fpv

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import dji.sdk.keyvalue.value.common.ComponentIndexType
import dji.v5.manager.datacenter.MediaDataCenter
import dji.v5.manager.interfaces.ICameraStreamManager

class FpvViewModel (application: Application): AndroidViewModel(application) {

    companion object{
        private const val TAG = "FpvViewModel"
    }

    private val mediaDataCenter = MediaDataCenter.getInstance()
    val cameraList : MutableLiveData<List<ComponentIndexType?>> = MutableLiveData()
    private lateinit var avaiableCameraUpdateListener : ICameraStreamManager.AvailableCameraUpdatedListener

    // ─────────────────────────────────────────────────────────
    // FPV Widget
    // ─────────────────────────────────────────────────────────

    fun getAvailableCameraList(){

        if(::avaiableCameraUpdateListener.isInitialized){
            mediaDataCenter
                .cameraStreamManager
                .removeAvailableCameraUpdatedListener(avaiableCameraUpdateListener)
        }

        avaiableCameraUpdateListener =
            object : ICameraStreamManager.AvailableCameraUpdatedListener{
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
            .removeAvailableCameraUpdatedListener(avaiableCameraUpdateListener)

    }

}
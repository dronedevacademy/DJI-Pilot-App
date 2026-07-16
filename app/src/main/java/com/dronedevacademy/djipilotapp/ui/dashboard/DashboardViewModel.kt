package com.dronedevacademy.djipilotapp.ui.dashboard

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.dronedevacademy.djipilotapp.app.MyApplication
import dji.v5.common.error.IDJIError
import dji.v5.common.register.DJISDKInitEvent
import dji.v5.manager.SDKManager
import dji.v5.manager.interfaces.SDKManagerCallback

class DashboardViewModel (application: Application) : AndroidViewModel(application) {

    companion object{
        private const val TAG = "DashboardViewModel"
    }

    private var isSdkInitialized = false
    val isProductConnected = MutableLiveData<Boolean>()
    val productStatus = MutableLiveData<String>()


    // ─────────────────────────────────────────────────────────
    // DJI SDK Registration
    // ─────────────────────────────────────────────────────────

    fun startSDKRegistration(){

        if(isSdkInitialized){
            Log.i(TAG, "startSDKRegistration: already initialized")
            return
        }

        isSdkInitialized = true

        val appContext = getApplication<Application>().applicationContext

        SDKManager.getInstance().init(appContext,object: SDKManagerCallback {
            override fun onInitProcess(event: DJISDKInitEvent?, totalProcess: Int) {
                Log.i(TAG, "onInitProcess: ")
                if (event == DJISDKInitEvent.INITIALIZE_COMPLETE) {
                    SDKManager.getInstance().registerApp()
                }
            }
            override fun onRegisterSuccess() {
                Log.i(TAG, "onRegisterSuccess: ")
                productStatus.postValue("SDK Registration Success")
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
            override fun onProductChanged(productId: Int)
            {
                Log.i(TAG, "onProductChanged: ")
            }
            override fun onDatabaseDownloadProgress(current: Long, total: Long) {
                Log.i(TAG, "onDatabaseDownloadProgress: ${current/total}")
            }
        })
    }

}
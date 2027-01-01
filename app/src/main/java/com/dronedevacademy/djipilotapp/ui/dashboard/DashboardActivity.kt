package com.dronedevacademy.djipilotapp.ui.dashboard

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.dronedevacademy.djipilotapp.R
import com.dronedevacademy.djipilotapp.databinding.ActivityDashboardBinding
import com.dronedevacademy.djipilotapp.ui.fpv.FpvActivity
import com.dronedevacademy.djipilotapp.ui.map.MapActivity
import dji.sdk.keyvalue.value.flightcontroller.GPSSignalLevel

class DashboardActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "DashboardActivity"
        private const val REQUEST_PERMISSION_CODE = 125
    }

    private val dashboardViewModel: DashboardViewModel by viewModels()
    private lateinit var binding: ActivityDashboardBinding
    private fun requiredRuntimePermission(): Array<String> {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            permissions += Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
        return permissions.toTypedArray()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(binding.root)
        checkAndRequestPermissions()

        observeViewModel()

        binding.mapActivityCard.setOnClickListener(::onDashboardClickManager)
        binding.fpvActivityCard.setOnClickListener(::onDashboardClickManager)
    }

    // ─────────────────────────────────────────────────────────
    // Click Manager
    // ─────────────────────────────────────────────────────────
    fun onDashboardClickManager(view: View) {
        when (view.id) {
            R.id.mapActivityCard -> {
                val intent = Intent(this, MapActivity::class.java)
                startActivity(intent)
            }

            R.id.fpvActivityCard -> {
                val intent = Intent(this, FpvActivity::class.java)
                startActivity(intent)
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // Observe ViewModel
    // ─────────────────────────────────────────────────────────
    fun observeViewModel() {
        dashboardViewModel.isProductConnected.observe(this) { isConnected ->
            if (isConnected) {
                Log.i(TAG, "observeViewModel: Product connected")
                dashboardViewModel.getProductInfo()
                dashboardViewModel.getCameraInfo()
                dashboardViewModel.getProductSerialNumber()

            } else {
                Log.i(TAG, "observeViewModel: Product disconnected")
            }
        }

        dashboardViewModel.productInfo.observe(this) { productType ->
            Log.i(TAG, "observeViewModel: ProductName: ${productType.name}")
            binding.productName.text = productType.name
        }

        dashboardViewModel.cameraInfo.observe(this) { cameraInfo ->
            Log.i(TAG, "observeViewModel: Camera Name ${cameraInfo.name}")
            //binding.payloadName.text = cameraInfo.name
            binding.payloadName.text = "M3M"

        }

        dashboardViewModel.serialNumber.observe(this) { number ->
            Log.i(TAG, "observeViewModel: Serial Number $number")
            //binding.serialNumber.text = number
            binding.serialNumber.text = "1581F5FKD236Q00DY171"

        }

        dashboardViewModel.batteryRemainingPercentage.observe(this) { chargeRemaining ->
            binding.batteryIcon.setImageResource(getBatteryIconRec(chargeRemaining))
        }

        dashboardViewModel.gpsSignalLevel.observe(this) { gpsSignalLevel ->
            binding.signalIcon.setImageResource(getGPSSignalIconRes(gpsSignalLevel))
        }
    }

    // ─────────────────────────────────────────────────────────
    // Get Icon Res For Battery Remaining percentage
    // ─────────────────────────────────────────────────────────
    private fun getBatteryIconRec(chargeRemaining: Int?): Int {
        return when (chargeRemaining) {
            null -> R.drawable.outline_battery_android_frame_question
            in 0..9 -> R.drawable.outline_battery_android_frame_1
            in 10..29 -> R.drawable.outline_battery_android_frame_2
            in 30..49 -> R.drawable.outline_battery_android_frame_3
            in 50..69 -> R.drawable.outline_battery_android_frame_4
            in 70..89 -> R.drawable.outline_battery_android_frame_5
            in 90..100 -> R.drawable.outline_battery_android_frame_6
            else -> R.drawable.outline_battery_android_frame_6
        }
    }

    // ─────────────────────────────────────────────────────────
    // Get Icon Res For GPS Signal Level
    // ─────────────────────────────────────────────────────────
    private fun getGPSSignalIconRes(gpsSignalLevel: GPSSignalLevel?): Int {
        return when (gpsSignalLevel?.name) {
            null -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_0
            "LEVEL_0" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_0
            "LEVEL_1" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_1
            "LEVEL_2" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_2
            "LEVEL_3" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_3
            "LEVEL_4" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_4
            "LEVEL_5" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_5
            "LEVEL_10" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_5
            "LEVEL_NONE" -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_0
            else -> dji.v5.ux.R.drawable.uxsdk_ic_topbar_signal_level_0
        }
    }


    override fun onDestroy() {
        super.onDestroy()
        dashboardViewModel.stopListeners()
    }


    // ─────────────────────────────────────────────────────────
    // Request Permission
    // ─────────────────────────────────────────────────────────
    private fun checkAndRequestPermissions() {
        val missingPermissions = requiredRuntimePermission().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missingPermissions.isEmpty()) {
            Log.i(TAG, "checkAndRequestPermissions: All granted")
            startSDKAfterPermissions()
        } else {
            missingPermissions.forEach {
                Log.i(TAG, "checkAndRequestPermissions: $it")
            }
            ActivityCompat.requestPermissions(
                this, missingPermissions.toTypedArray(),
                REQUEST_PERMISSION_CODE
            )
        }
    }

    private fun startSDKAfterPermissions() {
        Log.i(TAG, "startSDKAfterPermissions")
        dashboardViewModel.startSDKRegistration()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSION_CODE) {
            checkAndRequestPermissions()
        }
    }
}
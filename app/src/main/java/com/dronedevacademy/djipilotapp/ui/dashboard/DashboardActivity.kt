package com.dronedevacademy.djipilotapp.ui.dashboard

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.dronedevacademy.djipilotapp.R
import com.dronedevacademy.djipilotapp.databinding.ActivityDashboardBinding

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
            binding.payloadName.text = cameraInfo.name
        }

        dashboardViewModel.serialNumber.observe(this) { number ->
            Log.i(TAG, "observeViewModel: Serial Number $number")
            binding.serialNumber.text = number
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
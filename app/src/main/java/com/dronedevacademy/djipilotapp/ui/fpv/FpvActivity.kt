package com.dronedevacademy.djipilotapp.ui.fpv

import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.dronedevacademy.djipilotapp.R
import com.dronedevacademy.djipilotapp.databinding.ActivityFpvBinding
import dji.sdk.keyvalue.value.camera.CameraMode
import dji.sdk.keyvalue.value.common.ComponentIndexType

class FpvActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "FpvActivity"
    }

    private lateinit var binding: ActivityFpvBinding
    private val fpvViewModel: FpvViewModel by viewModels()

    private var primarySource: ComponentIndexType? = null
    private var secondarySource: ComponentIndexType? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFpvBinding.inflate(layoutInflater)
        setContentView(binding.root)

        observerViewModel()
        fpvViewModel.getAvailableCameraList()
        fpvViewModel.getCameraMode()

        binding.secondaryVideoWidget.setOnClickListener(::onFpvActivityClickManager)
        binding.cameraModeButton.setOnClickListener(::onFpvActivityClickManager)
        binding.cameraActionButton.setOnClickListener(::onFpvActivityClickManager)
    }

    private fun observerViewModel() {
        fpvViewModel.cameraList.observe(this) { cameraList ->
            Log.i(TAG, "observerViewModel: ${cameraList.size}")
            if (cameraList.isNotEmpty()) {
                cameraList.forEach { cameraItem ->
                    Log.i(TAG, "observerViewModel: ${cameraItem?.name}")
                }
                updateVideoSource(cameraList)
            } else {
                Log.e(TAG, "observerViewModel: No Camera Available")
            }
        }

        fpvViewModel.cameraMode.observe(this){ mode ->
            updateCameraModeButton(mode)
        }
    }

    fun onFpvActivityClickManager(view: View) {
        when (view.id) {
            R.id.secondaryVideoWidget -> {
                swapVideoSources()
            }

            R.id.cameraModeButton -> {
                fpvViewModel.toggleCameraMode()
            }

            R.id.cameraActionButton -> {
                fpvViewModel.toggleCameraAction()
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // FPV Widget
    // ─────────────────────────────────────────────────────────

    private fun setSource(primary: ComponentIndexType, secondary: ComponentIndexType? = null) {
        primarySource = primary
        secondarySource = secondary

        binding.primaryVideoWidget.updateVideoSource(primary)

        if (secondary != null) {
            binding.secondaryVideoWidget.visibility = View.VISIBLE
            binding.secondaryVideoWidget.updateVideoSource(secondary)
        } else {
            binding.secondaryVideoWidget.visibility = View.GONE
        }
    }

    fun updateVideoSource(availableCameraList: List<ComponentIndexType?>) {
        val cameras = availableCameraList.filterNotNull()

        val hasFpv = cameras.contains(ComponentIndexType.FPV)
        val hasMain = cameras.contains(ComponentIndexType.LEFT_OR_MAIN)

        when {
            hasFpv && hasMain -> setSource(ComponentIndexType.LEFT_OR_MAIN, ComponentIndexType.FPV)
            hasMain -> setSource(ComponentIndexType.LEFT_OR_MAIN)
            hasFpv -> setSource(ComponentIndexType.FPV)
            else -> setSource(cameras.first())
        }
    }

    fun swapVideoSources() {
        val primary = primarySource ?: return
        val secondary = secondarySource ?: return

        setSource(primary = secondary, secondary = primary)
    }

    // ─────────────────────────────────────────────────────────
    // Camera Mode
    // ─────────────────────────────────────────────────────────

    private fun updateCameraModeButton(mode: CameraMode) {
//        val iconRes = when (mode) {
//            CameraMode.PHOTO_NORMAL -> R.drawable.outline_photo_mode
//            CameraMode.VIDEO_NORMAL -> R.drawable.outline_video_mode
//            else -> R.drawable.outline_warning
//        }

        val (modeIconRes, actionIconRes) = when (mode){
            CameraMode.VIDEO_NORMAL ->
                R.drawable.outline_video_mode to R.drawable.outline_start_video
            else -> // Photo normal and any unsupported mode
                R.drawable.outline_photo_mode to R.drawable.outline_capture_photo
        }

        binding.cameraModeButton.setImageResource(modeIconRes)
        binding.cameraActionButton.setImageResource(actionIconRes)
    }


}
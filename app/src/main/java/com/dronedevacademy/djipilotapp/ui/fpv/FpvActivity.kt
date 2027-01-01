package com.dronedevacademy.djipilotapp.ui.fpv

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.setPadding
import com.dronedevacademy.djipilotapp.R
import com.dronedevacademy.djipilotapp.databinding.ActivityFpvBinding
import com.dronedevacademy.djipilotapp.databinding.LayoutStorageDialogBinding
import dji.sdk.keyvalue.value.camera.CameraMode
import dji.sdk.keyvalue.value.camera.CameraStorageInfos
import dji.sdk.keyvalue.value.common.ComponentIndexType
import kotlin.math.roundToInt

class FpvActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "FpvActivity"
    }

    private lateinit var binding: ActivityFpvBinding
    private val fpvViewModel: FpvViewModel by viewModels()

    private var primarySource: ComponentIndexType? = null
    private var secondarySource: ComponentIndexType? = null

    private var storageDialog: AlertDialog? = null
    private var loadingDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFpvBinding.inflate(layoutInflater)
        setContentView(binding.root)

        observerViewModel()
        fpvViewModel.getAvailableCameraList()
        fpvViewModel.getCameraMode()
        fpvViewModel.startListeners()

        binding.secondaryVideoWidget.setOnClickListener(::onFpvActivityClickManager)
        binding.cameraModeButton.setOnClickListener(::onFpvActivityClickManager)
        binding.cameraActionButton.setOnClickListener(::onFpvActivityClickManager)
        binding.cameraInfoButton.setOnClickListener(::onFpvActivityClickManager)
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

        fpvViewModel.cameraMode.observe(this) { mode ->
            updateCameraModeButton(mode)
        }

        fpvViewModel.isVideoRecording.observe(this) { isRecording ->
            if (fpvViewModel.cameraMode.value == CameraMode.VIDEO_NORMAL) {
                updateActionButton(isRecording)
                if (isRecording){
                    fpvViewModel.startRecordTimeListener()
                    binding.recordTimerTxt.visibility = View.VISIBLE
                }else{
                    fpvViewModel.stopRecordTimeListener()
                    binding.recordTimerTxt.visibility = View.GONE
                }
            }
        }

        fpvViewModel.recordingTime.observe(this){ time ->
            Log.i(TAG, "observerViewModel: record time $time")
            binding.recordTimerTxt.text = formatTime(time)
        }

        fpvViewModel.cameraStorageInfos.observe(this){ infos ->
            if (infos != null)
                showStorageDialog(infos)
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

            R.id.cameraInfoButton -> {
                fpvViewModel.getStorageInfo()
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

        val (modeIconRes, actionIconRes) = when (mode) {
            CameraMode.VIDEO_NORMAL ->
                R.drawable.outline_video_mode to R.drawable.outline_start_video

            else -> // Photo normal and any unsupported mode
                R.drawable.outline_photo_mode to R.drawable.outline_capture_photo
        }

        binding.cameraModeButton.setImageResource(modeIconRes)
        binding.cameraActionButton.setImageResource(actionIconRes)
    }

    private fun updateActionButton(isRecording: Boolean) {
        val iconRes = when (isRecording) {
            true -> R.drawable.outline_stop_video
            false -> R.drawable.outline_start_video
        }
        binding.cameraActionButton.setImageResource(iconRes)
    }

    fun formatTime(seconds: Int): String {
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return String.format("%02d:%02d",minutes,remainingSeconds)
    }

    // ─────────────────────────────────────────────────────────
    // Storage
    // ─────────────────────────────────────────────────────────

    private fun bindStorageInfo(dialogBinding: LayoutStorageDialogBinding, storageInfos: CameraStorageInfos){
        val info = storageInfos.currentCameraStorageInfo

        dialogBinding.storageDialogStorageTypeTxt.text = info?.storageType?.name ?: "-"
        dialogBinding.storageDialogStorageStateTxt.text = info?.storageState?.name ?: "-"
        dialogBinding.storageDialogCapacityTxt.text = info?.let { "${it.storageCapacity} MB" }?:"-"
        dialogBinding.storageDialogCapacityLeftTxt.text = info?.let { "${it.storageLeftCapacity} MB" }?:"-"
        dialogBinding.storageDialogPhotoLeftTxt.text = info?.availablePhotoCount?.toString() ?: "-"

        val capacity = info?.storageCapacity ?: 0
        val usedPercentage = if(capacity>0){
            (capacity - (info?.storageLeftCapacity ?:0))*100f/capacity
        }else 0f
        dialogBinding.storageDialogSlider.value = usedPercentage.roundToInt().toFloat()
    }


    fun showStorageDialog(storageInfos: CameraStorageInfos){
        if(isFinishing || isDestroyed) return

        // Never stack dialog, the old one is replaced by the one with fresh data
        storageDialog?.dismiss()
        hideLoadingDialog()

        val dialogBinding = LayoutStorageDialogBinding.inflate(layoutInflater)
        bindStorageInfo(dialogBinding,storageInfos)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogBinding.storageDialogOkBtn.setOnClickListener { dialog.dismiss() }
        dialogBinding.storageDialogFormatBtn.setOnClickListener {
            it.isEnabled = false
            storageDialog?.dismiss()
            showLoadingDialog()
            fpvViewModel.formatStorage()
        }

        dialog.setOnDismissListener {
            if(storageDialog == dialog)
                storageDialog = null
        }
        storageDialog = dialog
        dialog.show()
    }


    private fun showLoadingDialog(){
        if(isFinishing || isDestroyed) return
        loadingDialog = AlertDialog.Builder(this)
            .setView(ProgressBar(this).apply { setPadding(64,64,64,64) })
            .setTitle("Formatting SD Card")
            .setMessage("SD card is being formatted, please wait ...")
            .create()
            .also { it.show() }
    }

    private fun hideLoadingDialog(){
        loadingDialog?.dismiss()
        loadingDialog = null
    }


    override fun onDestroy() {
        super.onDestroy()
        fpvViewModel.stopListeners()
    }


}
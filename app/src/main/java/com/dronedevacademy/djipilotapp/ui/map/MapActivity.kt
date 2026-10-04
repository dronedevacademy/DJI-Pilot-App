package com.dronedevacademy.djipilotapp.ui.map

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import com.dronedevacademy.djipilotapp.R
import com.dronedevacademy.djipilotapp.databinding.ActivityMapBinding
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.plugin.animation.flyTo
import com.mapbox.maps.plugin.annotation.annotations
import com.mapbox.maps.plugin.annotation.generated.PointAnnotation
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationManager
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions
import com.mapbox.maps.plugin.annotation.generated.createPointAnnotationManager
import com.mapbox.maps.plugin.scalebar.scalebar
import dji.sdk.keyvalue.value.common.LocationCoordinate2D
import dji.sdk.keyvalue.value.common.LocationCoordinate3D
import dji.sdk.keyvalue.value.flightcontroller.GoHomeState

class MapActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MapActivity"
        private const val DEFAULT_MAP_ZOOM_LEVEL = 16.0
    }

    private lateinit var binding: ActivityMapBinding
    private val mapViewModel: MapViewModel by viewModels()
        private lateinit var mapView: MapView

    private lateinit var pointAnnotationManager: PointAnnotationManager
    private var droneAnnotation: PointAnnotation? = null

    private var homeAnnotation: PointAnnotation? = null

    private var isFollowDrone = false

    private var landingConfirmDialog: AlertDialog? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupMapView()
        observeViewModel()

        mapViewModel.startListeners()

        mapViewModel.checkSimulatorStatus()

        binding.simulatorBtn.setOnClickListener(::onMapActivityClickManager)
        binding.droneFollowBtn.setOnClickListener(::onMapActivityClickManager)
        binding.takeOffLandingBtn.setOnClickListener(::onMapActivityClickManager)
        binding.homePointBtn.setOnClickListener(::onMapActivityClickManager)
    }

    private fun setupMapView() {
        mapView = binding.mapView
        mapView.mapboxMap.setCamera(
            CameraOptions.Builder()
                .center(Point.fromLngLat(9.499322, 51.308691))
                .pitch(0.0)
                .zoom(2.0)
                .bearing(0.0)
                .build()
        )

        // adjust the position of the scalebar, logo, and attribution overlays
        mapView.scalebar.enabled = false
        //mapView.logo.enabled = false
        mapView.mapboxMap.loadStyle(Style.SATELLITE)

        pointAnnotationManager = mapView.annotations.createPointAnnotationManager()
    }

    private fun observeViewModel() {
        mapViewModel.simulatorState.observe(this) { state ->
            updateSimulatorButton(state)
        }

        mapViewModel.simulatorMessage.observe(this) { message ->
            Log.i(TAG, "observeViewModel: simulatorMessage $message")
        }

        mapViewModel.drone3DLocation.observe(this) { location ->
            Log.i(
                TAG,
                "observeViewModel: drone location lat:${location.latitude} lng:${location.longitude} alt:${location.altitude}"
            )
            updateDroneMarker(location)
        }

        mapViewModel.droneAttitude.observe(this) { attitude ->
            if (attitude != null) updateDroneAttitude(attitude.yaw)
        }

        mapViewModel.takeOffState.observe(this) { state ->
            updateTakeOffButton(state)
        }

        mapViewModel.isLandingConfirmationNeeded.observe(this) { confirmation ->
            Log.i(TAG, "observeViewModel: isLandingConfirmationNeeded $confirmation")
            if (confirmation) {
                showLandingConfirmDialog()
            } else {
                landingConfirmDialog?.dismiss()
                landingConfirmDialog = null
            }
        }

        mapViewModel.rthState.observe(this) { state ->
            Log.i(TAG, "observeViewModel: RTH state $state")
            updateHomePointButton(state)
        }

        mapViewModel.homePointLocation.observe(this) { homeLocation ->
            updateHomePointMarker(homeLocation)
        }
    }

    private fun onMapActivityClickManager(view: View) {
        when (view.id) {
            R.id.simulatorBtn -> {
                val center = mapView.mapboxMap.cameraState.center
                mapViewModel.toggleSimulator(center.latitude(), center.longitude())
            }

            R.id.droneFollowBtn -> {
                toggleFollowDrone()
            }

            R.id.takeOffLandingBtn -> {
                mapViewModel.toggleTakeOff()
            }

            R.id.homePointBtn -> {
                mapViewModel.toggleHomePoint()
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // Drone Location
    // ─────────────────────────────────────────────────────────

    private fun updateDroneMarker(location: LocationCoordinate3D) {

        val point = Point.fromLngLat(location.longitude, location.latitude)

        val annotation = droneAnnotation

        if (annotation == null) {
            val iconBitmap = AppCompatResources
                .getDrawable(this, R.drawable.ic_drone)
                ?.toBitmap()
                ?: return

            droneAnnotation = pointAnnotationManager.create(
                PointAnnotationOptions()
                    .withPoint(point)
                    .withIconImage(iconBitmap)
                    .withIconSize(1.0)
                    .withSymbolSortKey(10.0)
            )
            setMapCameraZoom(point, DEFAULT_MAP_ZOOM_LEVEL)
        } else {
            annotation.point = point
            pointAnnotationManager.update(annotation)
        }

        if (isFollowDrone) {
            mapView.mapboxMap.flyTo(
                CameraOptions.Builder()
                    .center(point)
                    .zoom(DEFAULT_MAP_ZOOM_LEVEL)
                    .build()
            )
        }
    }

    // ─────────────────────────────────────────────────────────
    // Drone Attitude
    // ─────────────────────────────────────────────────────────

    private fun updateDroneAttitude(yaw: Double) {
        val annotation = droneAnnotation ?: return
        annotation.iconRotate = yaw
        pointAnnotationManager.update(annotation)
    }

    // ─────────────────────────────────────────────────────────
    // Map Camera
    // ─────────────────────────────────────────────────────────

    private fun setMapCameraZoom(point: Point, zoom: Double) {
        mapView.mapboxMap.setCamera(
            CameraOptions.Builder()
                .center(point)
                .zoom(zoom)
                .build()
        )
    }

    private fun toggleFollowDrone() {
        isFollowDrone = !isFollowDrone
        updateFollowButton()
    }

    private fun updateFollowButton() {
        val color = if (isFollowDrone) Color.GREEN else Color.WHITE
        binding.droneFollowBtn.setColorFilter(color)
    }

    // ─────────────────────────────────────────────────────────
    // Landing/Takeoff
    // ─────────────────────────────────────────────────────────

    private fun updateTakeOffButton(state: MapViewModel.TakeOffState) {
        val iconRes = when (state) {
            MapViewModel.TakeOffState.IDLE -> R.drawable.outline_flight_takeoff
            MapViewModel.TakeOffState.TAKING_OFF -> R.drawable.baseline_pause
            MapViewModel.TakeOffState.FLYING -> R.drawable.outline_flight_land
            MapViewModel.TakeOffState.LANDING -> R.drawable.baseline_pause
        }
        binding.takeOffLandingBtn.setImageResource(iconRes)
    }

    private fun showLandingConfirmDialog() {
        if (landingConfirmDialog?.isShowing == true) return

        landingConfirmDialog = AlertDialog.Builder(this)
            .setTitle("Confirm Landing")
            .setMessage("Aircraft is hovering near the ground, please confirm the landing")
            .setCancelable(false)
            .setPositiveButton("Confirm") { dialog, _ ->
                mapViewModel.confirmLanding()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                mapViewModel.stopLanding()
                dialog.dismiss()
            }
            .create()
        landingConfirmDialog?.show()
    }

    // ─────────────────────────────────────────────────────────
    // Home Point & RTH
    // ─────────────────────────────────────────────────────────

    private fun updateHomePointButton(state: GoHomeState?) {
        val iconRes = when (state) {
            GoHomeState.RETURNING_TO_HOME -> R.drawable.baseline_pause
            GoHomeState.LANDING -> R.drawable.baseline_pause
            else -> R.drawable.sharp_h_mobiledata
        }
        binding.homePointBtn.setImageResource(iconRes)
    }

    private fun updateHomePointMarker(location: LocationCoordinate2D) {
        val point = Point.fromLngLat(location.longitude, location.latitude)
        val annotation = homeAnnotation
        if (annotation == null) {
            val iconBitmap = AppCompatResources
                .getDrawable(this, dji.v5.ux.R.drawable.uxsdk_ic_home)
                ?.toBitmap()
                ?: return

            homeAnnotation = pointAnnotationManager.create(
                PointAnnotationOptions()
                    .withPoint(point)
                    .withIconImage(iconBitmap)
                    .withIconSize(1.5)
                    .withSymbolSortKey(1.0)
            )

        } else {
            annotation.point = point
            pointAnnotationManager.update(annotation)
        }
    }

    // ─────────────────────────────────────────────────────────
    // DJI Simulator
    // ─────────────────────────────────────────────────────────

    private fun updateSimulatorButton(state: MapViewModel.SimulatorState) {
        val color = when (state) {
            MapViewModel.SimulatorState.OFF -> Color.RED
            MapViewModel.SimulatorState.LOADING -> Color.YELLOW
            MapViewModel.SimulatorState.ON -> Color.GREEN
        }

        binding.simulatorBtn.setColorFilter(color)
        binding.simulatorBtn.isEnabled = state != MapViewModel.SimulatorState.LOADING
    }

    override fun onDestroy() {
        super.onDestroy()
        mapViewModel.stopListeners()
    }
}

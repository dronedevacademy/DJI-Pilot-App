package com.dronedevacademy.djipilotapp.ui.map

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import com.dronedevacademy.djipilotapp.R
import com.dronedevacademy.djipilotapp.databinding.ActivityMapBinding
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.plugin.annotation.annotations
import com.mapbox.maps.plugin.annotation.generated.PointAnnotation
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationManager
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions
import com.mapbox.maps.plugin.annotation.generated.createPointAnnotationManager
import com.mapbox.maps.plugin.scalebar.scalebar
import dji.sdk.keyvalue.value.common.LocationCoordinate3D

class MapActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MapActivity"
    }

    private lateinit var binding: ActivityMapBinding
    private val mapViewModel: MapViewModel by viewModels()
    private lateinit var mapView: MapView

    private lateinit var pointAnnotationManager: PointAnnotationManager
    private var droneAnnotation: PointAnnotation? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupMapView()
        observeViewModel()

        mapViewModel.startListeners()

        mapViewModel.checkSimulatorStatus()

        binding.simulatorBtn.setOnClickListener(::onMapActivityClickManager)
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
    }

    private fun onMapActivityClickManager(view: View) {
        when (view.id) {
            R.id.simulatorBtn -> {
                val center = mapView.mapboxMap.cameraState.center
                mapViewModel.toggleSimulator(center.latitude(), center.longitude())
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // Drone Location
    // ─────────────────────────────────────────────────────────

    private fun updateDroneMarker(location : LocationCoordinate3D){

        val point = Point.fromLngLat(location.longitude,location.latitude)

        val annotation = droneAnnotation

        if (annotation == null){
            val iconBitmap = AppCompatResources
                .getDrawable(this,R.drawable.ic_drone)
                ?.toBitmap()
                ?:return

            droneAnnotation = pointAnnotationManager.create(
                PointAnnotationOptions()
                    .withPoint(point)
                    .withIconImage(iconBitmap)
                    .withIconSize(1.0)
                    .withSymbolSortKey(10.0)
            )
        } else{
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

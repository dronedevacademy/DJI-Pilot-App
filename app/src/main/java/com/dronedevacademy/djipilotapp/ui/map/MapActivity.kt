package com.dronedevacademy.djipilotapp.ui.map

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.dronedevacademy.djipilotapp.databinding.ActivityMapBinding
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.plugin.scalebar.scalebar

class MapActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MapActivity"
    }

    private lateinit var binding: ActivityMapBinding
    private val mapViewModel: MapViewModel by viewModels()
    private lateinit var mapView: MapView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupMapView()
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
    }
}

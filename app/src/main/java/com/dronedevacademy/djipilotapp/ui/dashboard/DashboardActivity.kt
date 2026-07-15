package com.dronedevacademy.djipilotapp.ui.dashboard

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.dronedevacademy.djipilotapp.R
import com.dronedevacademy.djipilotapp.databinding.ActivityDashboardBinding

class DashboardActivity : AppCompatActivity() {

    companion object{
        private const val TAG = "DashboardActivity"
    }

    private lateinit var binding: ActivityDashboardBinding
    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(R.layout.activity_dashboard)
    }
}
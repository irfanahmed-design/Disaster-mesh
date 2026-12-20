package com.example.disastermesh

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.disastermesh.ui.DisasterMeshApp
import com.example.disastermesh.ui.DisasterMeshViewModel
import com.example.disastermesh.ui.theme.DisasterMeshTheme

/**
 * Entry point activity hosting the Sunlight High-Contrast Disaster Mesh UI.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: DisasterMeshViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshHardwareStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestBleAndLocationPermissions()

        setContent {
            val state by viewModel.state.collectAsState()
            DisasterMeshTheme(highContrastMode = state.highContrastMode) {
                DisasterMeshApp(
                    viewModel = viewModel,
                    onRequestBlePermissions = ::requestBleAndLocationPermissions
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshHardwareStatus()
    }

    private fun requestBleAndLocationPermissions() {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
            add(Manifest.permission.RECORD_AUDIO)
        }.toTypedArray()

        permissionLauncher.launch(perms)
    }
}

package com.geolog.app

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geolog.app.data.AppTab
import com.geolog.app.ui.screens.CaptureScreen
import com.geolog.app.ui.screens.ConfigScreen
import com.geolog.app.ui.screens.ExportScreen
import com.geolog.app.ui.screens.RecordsScreen
import com.geolog.app.ui.theme.GeoLogTheme
import com.geolog.app.viewmodel.GeoLogViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GeoLogTheme {
                val vm: GeoLogViewModel = viewModel()
                val activeTab by vm.activeTab.collectAsState()
                val toastMessage by vm.toastMessage.collectAsState()

                var hasCamera by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    )
                }
                var hasLocation by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    )
                }

                val permLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { res ->
                    hasCamera = res[Manifest.permission.CAMERA] == true || hasCamera
                    hasLocation = res[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        res[Manifest.permission.ACCESS_COARSE_LOCATION] == true || hasLocation
                    vm.telemetryManager.start(hasLocation)
                }

                LaunchedEffect(Unit) {
                    if (!hasCamera || !hasLocation) {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    } else {
                        vm.telemetryManager.start(true)
                    }
                }

                // Auto-lock orientation per tab: Capture = Landscape, Others = Portrait
                LaunchedEffect(activeTab) {
                    requestedOrientation = if (activeTab == AppTab.CAPTURE) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }

                LaunchedEffect(toastMessage) {
                    val msg = toastMessage ?: return@LaunchedEffect
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    vm.clearToast()
                }

                when (activeTab) {
                    AppTab.CAPTURE -> CaptureScreen(
                        vm = vm,
                        hasCameraPermission = hasCamera,
                        onRequestPermissions = {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.CAMERA,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    )
                    AppTab.RECORDS -> RecordsScreen(vm)
                    AppTab.EXPORT -> ExportScreen(vm)
                    AppTab.CONFIG -> ConfigScreen(vm)
                }
            }
        }
    }
}

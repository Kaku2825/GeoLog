package com.geolog.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geolog.app.data.AppTab
import com.geolog.app.ui.components.OnboardingOverlay
import com.geolog.app.ui.screens.CaptureScreen
import com.geolog.app.ui.screens.ConfigScreen
import com.geolog.app.ui.screens.ExportScreen
import com.geolog.app.ui.screens.RecordsScreen
import com.geolog.app.ui.theme.GeoLogTheme
import com.geolog.app.viewmodel.GeoLogViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            GeoLogTheme {
                val vm: GeoLogViewModel = viewModel()
                val activeTab by vm.activeTab.collectAsState()
                val toastMessage by vm.toastMessage.collectAsState()
                val showOnboarding by vm.showOnboarding.collectAsState()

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
                    vm.telemetryManager.startLocation(hasLocation)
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
                        vm.telemetryManager.startLocation(true)
                    }
                }

                // Pause GPS & sensors whenever app leaves foreground to stop background heating
                DisposableEffect(this, hasLocation) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_START -> vm.telemetryManager.startLocation(hasLocation)
                            Lifecycle.Event.ON_STOP -> vm.telemetryManager.stopAll()
                            else -> {}
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose {
                        lifecycle.removeObserver(observer)
                        vm.telemetryManager.stopAll()
                    }
                }

                // Match system status bar icon contrast with current screen surface
                LaunchedEffect(activeTab, showOnboarding) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    val lightTopBar = !showOnboarding && activeTab != AppTab.CAPTURE
                    controller.isAppearanceLightStatusBars = lightTopBar
                    controller.isAppearanceLightNavigationBars = lightTopBar
                }

                LaunchedEffect(toastMessage) {
                    val msg = toastMessage ?: return@LaunchedEffect
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    vm.clearToast()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (activeTab) {
                        AppTab.CAPTURE -> CaptureScreen(
                            vm = vm,
                            hasCameraPermission = hasCamera,
                            isOnboarding = showOnboarding,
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

                    if (showOnboarding) {
                        OnboardingOverlay(
                            onSwitchTab = { vm.setTab(it) },
                            onFinish = { vm.finishOnboarding() }
                        )
                    }
                }
            }
        }
    }
}

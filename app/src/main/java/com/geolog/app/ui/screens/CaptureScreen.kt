package com.geolog.app.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Size
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.OrientationEventListener
import android.view.ScaleGestureDetector
import android.view.Surface as AndroidSurface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import coil.compose.AsyncImage
import com.geolog.app.data.AppTab
import com.geolog.app.data.FieldDefinition
import com.geolog.app.data.LiveTelemetry
import com.geolog.app.data.PhotoQuality
import com.geolog.app.data.RecordEntity
import com.geolog.app.ui.components.DynamicFieldInput
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.ui.theme.MonoStyle
import com.geolog.app.viewmodel.GeoLogViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CaptureScreen(
    vm: GeoLogViewModel,
    hasCameraPermission: Boolean,
    isOnboarding: Boolean,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val projects by vm.projects.collectAsState()
    val activeProjectId by vm.activeProjectId.collectAsState()
    val records by vm.records.collectAsState()
    val activeRecordId by vm.activeRecordId.collectAsState()
    val drawerOpen by vm.drawerOpen.collectAsState()
    val showGrid by vm.showGrid.collectAsState()
    val showStatusHud by vm.showStatusHud.collectAsState()
    val flashMode by vm.flashMode.collectAsState()
    val photoQuality by vm.photoQuality.collectAsState()
    val telemetry by vm.telemetry.collectAsState()
    val staffList by vm.staffList.collectAsState()

    val activeProject = projects.find { it.id == activeProjectId }
    val fields = remember(activeProject) { vm.decodeFields(activeProject) }
    val activeRecord = records.find { it.id == activeRecordId } ?: records.firstOrNull()
    val activeValues = remember(activeRecord) { vm.decodeValues(activeRecord) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val boundCameraRef = remember { mutableStateOf<Camera?>(null) }
    var showManualGpsDialog by remember { mutableStateOf(false) }
    var showProjectSwitcher by remember { mutableStateOf(false) }
    var showCameraToolsDrawer by remember { mutableStateOf(false) }

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var minZoomRatio by remember { mutableFloatStateOf(1.0f) }
    var maxZoomRatio by remember { mutableFloatStateOf(4.0f) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    var lastActivityTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var cameraSleeping by remember { mutableStateOf(false) }

    var uiRotationDeg by remember { mutableFloatStateOf(0f) }
    var captureTargetRotation by remember { mutableIntStateOf(AndroidSurface.ROTATION_0) }
    val animatedRot by animateFloatAsState(
        targetValue = uiRotationDeg,
        animationSpec = tween(durationMillis = 220),
        label = "cameraIconRotation"
    )

    // Status HUD transition: disappear first on orientation change, relocate while hidden, then reappear
    var displayedHudRotation by remember { mutableFloatStateOf(0f) }
    var hudTransitionHidden by remember { mutableStateOf(false) }
    LaunchedEffect(uiRotationDeg) {
        if (uiRotationDeg != displayedHudRotation) {
            hudTransitionHidden = true
            delay(170L)
            displayedHudRotation = uiRotationDeg
            delay(40L)
            hudTransitionHidden = false
        }
    }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(850L)
            focusTapOffset = null
        }
    }

    DisposableEffect(context) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                when {
                    orientation >= 330 || orientation <= 30 -> {
                        if (uiRotationDeg != 0f) uiRotationDeg = 0f
                        captureTargetRotation = AndroidSurface.ROTATION_0
                    }
                    orientation in 60..120 -> {
                        if (uiRotationDeg != -90f) uiRotationDeg = -90f
                        captureTargetRotation = AndroidSurface.ROTATION_270
                    }
                    orientation in 240..300 -> {
                        if (uiRotationDeg != 90f) uiRotationDeg = 90f
                        captureTargetRotation = AndroidSurface.ROTATION_90
                    }
                }
            }
        }
        if (listener.canDetectOrientation()) listener.enable()
        onDispose { listener.disable() }
    }

    LaunchedEffect(captureTargetRotation, imageCapture) {
        imageCapture?.targetRotation = captureTargetRotation
    }
    LaunchedEffect(flashMode, imageCapture) {
        imageCapture?.flashMode = flashMode
    }

    val currentCamera = boundCameraRef.value
    DisposableEffect(currentCamera, lifecycleOwner) {
        val cam = currentCamera
        if (cam == null) {
            onDispose {}
        } else {
            val observer = Observer<ZoomState> { zs ->
                zoomRatio = zs.zoomRatio
                minZoomRatio = zs.minZoomRatio
                maxZoomRatio = zs.maxZoomRatio
            }
            cam.cameraInfo.zoomState.observe(lifecycleOwner, observer)
            onDispose { cam.cameraInfo.zoomState.removeObserver(observer) }
        }
    }

    LaunchedEffect(lastActivityTick, drawerOpen, isOnboarding) {
        cameraSleeping = false
        if (!drawerOpen && !isOnboarding) {
            delay(90_000L)
            cameraSleeping = true
        }
    }

    val shouldRunCamera = hasCameraPermission && !cameraSleeping

    LaunchedEffect(shouldRunCamera) {
        if (shouldRunCamera) vm.telemetryManager.startCompass()
        else vm.telemetryManager.stopCompass()
    }
    DisposableEffect(Unit) {
        onDispose { vm.telemetryManager.stopCompass() }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        lastActivityTick = System.currentTimeMillis()
        if (uri != null) vm.createRecordFromGalleryUri(uri)
    }

    val zoomPresets = remember(minZoomRatio, maxZoomRatio) {
        buildList {
            if (minZoomRatio < 0.94f) add(minZoomRatio)
            add(1.0f)
            if (maxZoomRatio >= 2.0f) add(2.0f)
            if (maxZoomRatio >= 5.0f) add(5.0f)
            else if (maxZoomRatio >= 3.0f) add(3.0f)
        }
    }

    val isLandscape = uiRotationDeg != 0f
    val isLandscapeCW = uiRotationDeg == -90f
    val hudVisible = showStatusHud && !drawerOpen && !hudTransitionHidden

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Full-bleed viewfinder (transparent shutter row floats directly over viewfinder)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (shouldRunCamera) {
                    CameraPreviewSurface(
                        lensFacing = lensFacing,
                        targetRotation = captureTargetRotation,
                        flashMode = flashMode,
                        boundCameraRef = boundCameraRef,
                        onImageCaptureReady = { imageCapture = it },
                        onFocusTap = { offset -> focusTapOffset = offset },
                        onUserInteraction = { lastActivityTick = System.currentTimeMillis() }
                    )
                } else if (!hasCameraPermission) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color(0xFF14171D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("需要相机权限", color = Color.White, fontSize = 14.sp)
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = GeoColors.Accent,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clickable { onRequestPermissions() }
                            ) {
                                Text(
                                    "授予权限",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                } else if (cameraSleeping) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0E1015))
                            .clickable {
                                cameraSleeping = false
                                lastActivityTick = System.currentTimeMillis()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "省电休眠 · 轻触唤醒",
                            color = Color(0xFF9AA1AE),
                            fontSize = 13.sp,
                            modifier = Modifier.graphicsLayer { rotationZ = animatedRot }
                        )
                    }
                }

                // 3x3 Grid
                if (showGrid && shouldRunCamera) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Color.White.copy(alpha = 0.24f)
                        drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                        drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                        drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                        drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                    }
                }

                // Tap-to-Focus Indicator
                focusTapOffset?.let { tap ->
                    val ringPx = with(LocalDensity.current) { 56.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (tap.x - ringPx / 2f).roundToInt(),
                                    (tap.y - ringPx / 2f).roundToInt()
                                )
                            }
                            .size(56.dp)
                            .border(1.5.dp, GeoColors.Accent, RoundedCornerShape(4.dp))
                    )
                }

                // Record Drawer Trigger: Portrait Top-Right / Landscape Top-Left
                if (!drawerOpen) {
                    val triggerModifier = if (isLandscapeCW) {
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 104.dp)
                            .rotateLayout(-90f)
                    } else {
                        Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(top = 10.dp, end = 14.dp)
                            .rotateLayout(uiRotationDeg)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x8C111318),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
                        modifier = triggerModifier
                            .size(40.dp)
                            .zIndex(8f)
                            .clickable {
                                lastActivityTick = System.currentTimeMillis()
                                showCameraToolsDrawer = false
                                vm.setDrawerOpen(true)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isLandscape) Icons.AutoMirrored.Filled.KeyboardArrowRight
                                else Icons.Default.KeyboardArrowDown,
                                contentDescription = "展开记录抽屉",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Non-blocking Record Drawer (Portrait pulls down from Top; Landscape pulls right from Left)
                if (!isLandscapeCW) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = drawerOpen,
                        enter = slideInVertically(tween(220)) { -it } + fadeIn(tween(180)),
                        exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .zIndex(12f)
                            .statusBarsPadding()
                            .displayCutoutPadding()
                    ) {
                        if (isLandscape) {
                            Box(modifier = Modifier.fillMaxWidth().height(292.dp)) {
                                Box(modifier = Modifier.fillMaxSize().rotateLayout(90f)) {
                                    CaptureDrawerPanel(
                                        vm = vm,
                                        fields = fields,
                                        records = records,
                                        activeRecord = activeRecord,
                                        activeValues = activeValues,
                                        staffList = staffList,
                                        isLandscape = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        } else {
                            CaptureDrawerPanel(
                                vm = vm,
                                fields = fields,
                                records = records,
                                activeRecord = activeRecord,
                                activeValues = activeValues,
                                staffList = staffList,
                                isLandscape = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.45f)
                            )
                        }
                    }
                } else {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = drawerOpen,
                        enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
                        exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 90.dp)
                            .zIndex(12f)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(292.dp)) {
                            Box(modifier = Modifier.fillMaxSize().rotateLayout(-90f)) {
                                CaptureDrawerPanel(
                                    vm = vm,
                                    fields = fields,
                                    records = records,
                                    activeRecord = activeRecord,
                                    activeValues = activeValues,
                                    staffList = staffList,
                                    isLandscape = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Status HUD: Portrait Bottom-Right / Landscape Top-Right (Telemetry only, no project info)
                val hudAnchorModifier = when (displayedHudRotation) {
                    -90f -> Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(start = 14.dp, top = 12.dp)
                    else -> Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 128.dp)
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = hudVisible,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(150)),
                    modifier = hudAnchorModifier.zIndex(7f)
                ) {
                    Box(modifier = Modifier.rotateLayout(displayedHudRotation)) {
                        TelemetryStatusBadge(
                            telemetry = telemetry,
                            onClick = {
                                lastActivityTick = System.currentTimeMillis()
                                showManualGpsDialog = true
                            }
                        )
                    }
                }

                // Camera Other Tools Drawer (Grid, Flash, Gallery Import, GPS Calibration, Photo Quality)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showCameraToolsDrawer,
                    enter = slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(160)),
                    exit = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(140)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 92.dp)
                        .zIndex(15f)
                ) {
                    Surface(
                        color = Color(0xE614171E),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("相机辅助工具", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "关闭",
                                    tint = Color(0xFF9AA1AE),
                                    modifier = Modifier.size(18.dp).clickable { showCameraToolsDrawer = false }
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CameraToolItem(
                                    icon = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                                    label = if (showGrid) "网格 开" else "网格 关",
                                    active = showGrid,
                                    rot = animatedRot
                                ) {
                                    lastActivityTick = System.currentTimeMillis()
                                    vm.toggleGrid()
                                }

                                val flashIcon = when (flashMode) {
                                    ImageCapture.FLASH_MODE_ON -> Icons.Default.FlashOn
                                    ImageCapture.FLASH_MODE_AUTO -> Icons.Default.FlashAuto
                                    else -> Icons.Default.FlashOff
                                }
                                val flashLabel = when (flashMode) {
                                    ImageCapture.FLASH_MODE_ON -> "闪光 开"
                                    ImageCapture.FLASH_MODE_AUTO -> "闪光 自动"
                                    else -> "闪光 关"
                                }
                                CameraToolItem(
                                    icon = flashIcon,
                                    label = flashLabel,
                                    active = flashMode != ImageCapture.FLASH_MODE_OFF,
                                    rot = animatedRot
                                ) {
                                    lastActivityTick = System.currentTimeMillis()
                                    vm.cycleFlashMode()
                                }

                                CameraToolItem(
                                    icon = Icons.Default.PhotoLibrary,
                                    label = "相册导入",
                                    active = false,
                                    rot = animatedRot
                                ) {
                                    lastActivityTick = System.currentTimeMillis()
                                    showCameraToolsDrawer = false
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }

                                CameraToolItem(
                                    icon = Icons.Default.MyLocation,
                                    label = "校准坐标",
                                    active = telemetry.isManualLocation,
                                    rot = animatedRot
                                ) {
                                    lastActivityTick = System.currentTimeMillis()
                                    showCameraToolsDrawer = false
                                    showManualGpsDialog = true
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("画质", color = Color(0xFF9AA1AE), fontSize = 11.sp)
                                PhotoQuality.entries.forEach { q ->
                                    val selected = q == photoQuality
                                    Surface(
                                        color = if (selected) GeoColors.Accent else Color(0x33FFFFFF),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                lastActivityTick = System.currentTimeMillis()
                                                vm.setPhotoQuality(q)
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = q.label.substringBefore(" "),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Zoom Bar
                if (shouldRunCamera && !showCameraToolsDrawer) {
                    val matchedPreset = zoomPresets.minByOrNull { abs(it - zoomRatio) }
                    val isCustomZoom = matchedPreset == null || abs(matchedPreset - zoomRatio) >= 0.09f

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 88.dp)
                            .zIndex(9f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x66000000))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        zoomPresets.forEach { preset ->
                            val isSelected = !isCustomZoom && abs(zoomRatio - preset) < 0.09f
                            val label = if (preset == 1.0f || preset == 2.0f || preset == 3.0f || preset == 5.0f) {
                                "${preset.toInt()}x"
                            } else {
                                String.format(Locale.US, "%.1fx", preset)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) GeoColors.Accent else Color.Transparent)
                                    .clickable {
                                        lastActivityTick = System.currentTimeMillis()
                                        boundCameraRef.value?.cameraControl?.setZoomRatio(
                                            preset.coerceIn(minZoomRatio, maxZoomRatio)
                                        )
                                    }
                            ) {
                                Text(
                                    text = label,
                                    style = MonoStyle.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.White
                                    ),
                                    modifier = Modifier.graphicsLayer { rotationZ = animatedRot }
                                )
                            }
                        }

                        if (isCustomZoom) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GeoColors.Accent)
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1fx", zoomRatio),
                                    style = MonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White),
                                    modifier = Modifier.graphicsLayer { rotationZ = animatedRot }
                                )
                            }
                        }
                    }
                }

                // Transparent Floating Shutter Row (NO black background)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(84.dp)
                        .padding(horizontal = 10.dp)
                        .zIndex(10f)
                ) {
                    // Slot 1: Record Count Badge (Click -> Switch Project)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer { rotationZ = animatedRot }
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x78111318))
                            .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(10.dp))
                            .clickable {
                                lastActivityTick = System.currentTimeMillis()
                                showCameraToolsDrawer = false
                                showProjectSwitcher = true
                            }
                    ) {
                        val thumb = records.firstOrNull()?.thumbPath
                        if (thumb != null) {
                            AsyncImage(
                                model = File(thumb),
                                contentDescription = "切换项目",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().alpha(0.45f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = records.size.toString(),
                                style = MonoStyle.copy(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            )
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "切换项目",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    // Slot 2: Camera Other Tools Drawer
                    FloatingCameraCircleButton(
                        active = showCameraToolsDrawer,
                        rot = animatedRot,
                        onClick = {
                            lastActivityTick = System.currentTimeMillis()
                            showCameraToolsDrawer = !showCameraToolsDrawer
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = "相机其他工具",
                            tint = if (showCameraToolsDrawer) GeoColors.Accent else Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // Slot 3: Main Shutter
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color(0x3D000000))
                            .border(3.dp, GeoColors.Accent, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                lastActivityTick = System.currentTimeMillis()
                                showCameraToolsDrawer = false
                                if (cameraSleeping) {
                                    cameraSleeping = false
                                    return@clickable
                                }
                                val capture = imageCapture
                                if (capture == null) {
                                    vm.notify("相机尚未就绪")
                                    return@clickable
                                }
                                capture.targetRotation = captureTargetRotation
                                capture.flashMode = flashMode
                                val tempFile = File(context.cacheDir, "cap_${System.currentTimeMillis()}.jpg")
                                val outOpts = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                                capture.takePicture(
                                    outOpts,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(res: ImageCapture.OutputFileResults) {
                                            vm.createRecordFromCapturedFile(tempFile)
                                        }

                                        override fun onError(exc: ImageCaptureException) {
                                            vm.notify("拍摄失败: ${exc.message}")
                                        }
                                    }
                                )
                            }
                    ) {}

                    // Slot 4: Flip Camera
                    FloatingCameraCircleButton(
                        active = false,
                        rot = animatedRot,
                        onClick = {
                            lastActivityTick = System.currentTimeMillis()
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                                CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "翻转镜头",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Slot 5 (v5 Grid slot): Status Display Toggle
                    FloatingCameraCircleButton(
                        active = showStatusHud,
                        rot = animatedRot,
                        onClick = {
                            lastActivityTick = System.currentTimeMillis()
                            vm.toggleStatusHud()
                        }
                    ) {
                        Icon(
                            imageVector = if (showStatusHud) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "状态显示开关",
                            tint = if (showStatusHud) Color.White else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Bottom 3-Tab Dark Navigation Bar (54dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B0D11))
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    DarkNavItem("拍摄", Icons.Default.CameraAlt, selected = true, rot = animatedRot) {}
                    DarkNavItem("记录", Icons.Default.ListAlt, selected = false, rot = animatedRot) {
                        vm.setTab(AppTab.RECORDS)
                    }
                    DarkNavItem("配置", Icons.Default.Tune, selected = false, rot = animatedRot) {
                        vm.setTab(AppTab.CONFIG)
                    }
                }
            }
        }
    }

    if (showProjectSwitcher) {
        AlertDialog(
            onDismissRequest = { showProjectSwitcher = false },
            title = { Text("切换当前项目", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    projects.forEach { proj ->
                        val selected = proj.id == activeProjectId
                        Surface(
                            color = if (selected) GeoColors.AccentSoft else GeoColors.Canvas,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) GeoColors.Accent else GeoColors.Border),
                            modifier = Modifier.fillMaxWidth().clickable {
                                vm.selectProject(proj.id)
                                showProjectSwitcher = false
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = proj.name,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = GeoColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = GeoColors.Accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectSwitcher = false }) { Text("关闭", color = GeoColors.InkMuted) }
            }
        )
    }

    if (showManualGpsDialog) {
        var latText by remember { mutableStateOf(telemetry.latitude?.toString() ?: "") }
        var lonText by remember { mutableStateOf(telemetry.longitude?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { showManualGpsDialog = false },
            title = { Text("手动校准坐标 (WGS84)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("纬度 Latitude") }, singleLine = true)
                    OutlinedTextField(value = lonText, onValueChange = { lonText = it }, label = { Text("经度 Longitude") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    if (lat != null && lon != null) vm.telemetryManager.setManualLocation(lat, lon)
                    showManualGpsDialog = false
                }) { Text("应用", color = GeoColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = {
                    vm.telemetryManager.clearManualLocation()
                    showManualGpsDialog = false
                }) { Text("恢复自动 GPS") }
            }
        )
    }
}

@Composable
private fun FloatingCameraCircleButton(
    active: Boolean,
    rot: Float,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer { rotationZ = rot }
            .clip(CircleShape)
            .background(Color(0x66111318))
            .border(
                width = 1.dp,
                color = if (active) GeoColors.Accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.24f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun CameraToolItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    rot: Float,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (active) GeoColors.Accent.copy(alpha = 0.22f) else Color(0x26FFFFFF))
                .border(1.dp, if (active) GeoColors.Accent else Color.White.copy(alpha = 0.16f), CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) GeoColors.Accent else Color.White,
                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = rot }
            )
        }
        Text(text = label, color = if (active) Color.White else Color(0xFFC8CDD6), fontSize = 10.sp)
    }
}

@Composable
private fun TelemetryStatusBadge(
    telemetry: LiveTelemetry,
    onClick: () -> Unit
) {
    val coordLine = if (telemetry.latitude != null && telemetry.longitude != null) {
        String.format(Locale.US, "%.5f, %.5f", telemetry.latitude, telemetry.longitude)
    } else {
        "GPS 定位中..."
    }
    val accPart = when {
        telemetry.isManualLocation -> "手动"
        telemetry.accuracy != null -> "±${telemetry.accuracy.roundToInt()}m"
        else -> null
    }
    val azPart = telemetry.azimuth?.let { "${it}° ${azimuthLabel(it)}" }
    val metaLine = listOfNotNull(accPart, azPart).joinToString(" · ")

    Surface(
        color = Color(0x9E111318),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = coordLine,
                style = MonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
                maxLines = 1
            )
            if (metaLine.isNotEmpty()) {
                Text(
                    text = metaLine,
                    style = MonoStyle.copy(fontSize = 10.sp, color = Color(0xFFC8CDD6)),
                    maxLines = 1
                )
            }
        }
    }
}

private fun azimuthLabel(deg: Int): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((deg + 22.5) / 45.0).toInt()) % 8
    return dirs[idx]
}

@Composable
private fun CaptureDrawerPanel(
    vm: GeoLogViewModel,
    fields: List<FieldDefinition>,
    records: List<RecordEntity>,
    activeRecord: RecordEntity?,
    activeValues: Map<String, String>,
    staffList: List<String>,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val currIdx = if (activeRecord != null) records.indexOfFirst { it.id == activeRecord.id } else -1
    val panelShape = if (isLandscape) {
        RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
    } else {
        RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
    }

    Surface(
        color = GeoColors.Surface.copy(alpha = 0.96f),
        shape = panelShape,
        border = BorderStroke(1.dp, GeoColors.Border),
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GeoColors.Canvas)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                IconButton(onClick = { vm.setDrawerOpen(false) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (isLandscape) Icons.AutoMirrored.Filled.KeyboardArrowLeft
                        else Icons.Default.KeyboardArrowUp,
                        contentDescription = "收起抽屉",
                        tint = GeoColors.Ink
                    )
                }

                IconButton(
                    onClick = { if (currIdx in 0 until records.lastIndex) vm.selectRecord(records[currIdx + 1].id) },
                    enabled = currIdx in 0 until records.lastIndex,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上一条", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = activeRecord?.code ?: "—",
                    style = MonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GeoColors.Ink)
                )
                IconButton(
                    onClick = { if (currIdx > 0) vm.selectRecord(records[currIdx - 1].id) },
                    enabled = currIdx > 0,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下一条", modifier = Modifier.size(18.dp))
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = { vm.createRecordWithoutPhoto() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "无图新建", tint = GeoColors.Accent, modifier = Modifier.size(20.dp))
                }

                if (activeRecord != null && records.size > 1) {
                    IconButton(onClick = { vm.copyPreviousValuesInto(activeRecord) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "复用上条", tint = GeoColors.InkMuted, modifier = Modifier.size(17.dp))
                    }
                }
            }
            HorizontalDivider(color = GeoColors.Border)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                fields.forEach { field ->
                    DynamicFieldInput(
                        field = field,
                        value = activeValues[field.id] ?: "",
                        staffList = staffList,
                        onValueChange = { newVal ->
                            if (activeRecord != null) {
                                vm.updateRecordField(activeRecord, field.id, newVal)
                            } else {
                                vm.createRecordWithoutPhoto(mapOf(field.id to newVal))
                            }
                        }
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun DarkNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    rot: Float,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) GeoColors.Accent else Color(0xFF8B92A0),
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rot }
        )
        Text(text = label, fontSize = 12.sp, color = if (selected) Color.White else Color(0xFF8B92A0))
    }
}

private fun Modifier.rotateLayout(degrees: Float): Modifier = this.layout { measurable, constraints ->
    val isQuarterTurn = abs(degrees) == 90f
    val childConstraints = if (isQuarterTurn) {
        Constraints(
            minWidth = constraints.minHeight,
            maxWidth = constraints.maxHeight,
            minHeight = constraints.minWidth,
            maxHeight = constraints.maxWidth
        )
    } else {
        constraints
    }
    val placeable = measurable.measure(childConstraints)
    val outWidth = if (isQuarterTurn) placeable.height else placeable.width
    val outHeight = if (isQuarterTurn) placeable.width else placeable.height
    layout(outWidth, outHeight) {
        val x = (outWidth - placeable.width) / 2
        val y = (outHeight - placeable.height) / 2
        placeable.placeWithLayer(x, y) { rotationZ = degrees }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun CameraPreviewSurface(
    lensFacing: Int,
    targetRotation: Int,
    flashMode: Int,
    boundCameraRef: MutableState<Camera?>,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onFocusTap: (Offset) -> Unit,
    onUserInteraction: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(previewView) {
        val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val cam = boundCameraRef.value ?: return false
                    val zs = cam.cameraInfo.zoomState.value ?: return false
                    val nextZoom = (zs.zoomRatio * detector.scaleFactor)
                        .coerceIn(zs.minZoomRatio, zs.maxZoomRatio)
                    cam.cameraControl.setZoomRatio(nextZoom)
                    onUserInteraction()
                    return true
                }
            }
        )
        val tapDetector = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    val cam = boundCameraRef.value ?: return false
                    val pt = previewView.meteringPointFactory.createPoint(e.x, e.y)
                    cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(pt).build())
                    onFocusTap(Offset(e.x, e.y))
                    onUserInteraction()
                    return true
                }
            }
        )
        previewView.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            if (!scaleDetector.isInProgress) tapDetector.onTouchEvent(event)
            true
        }
        onDispose { previewView.setOnTouchListener(null) }
    }

    LaunchedEffect(lensFacing) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val lowHeatPreviewSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1280, 720),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(lowHeatPreviewSelector)
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(targetRotation)
                    .setFlashMode(flashMode)
                    .build()

                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                boundCameraRef.value = camera
                onImageCaptureReady(capture)
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            boundCameraRef.value = null
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

package com.geolog.app.ui.screens

import android.annotation.SuppressLint
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.util.Range
import android.util.Size
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.OrientationEventListener
import android.view.ScaleGestureDetector
import android.view.Surface as AndroidSurface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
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
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import com.geolog.app.data.AppTab
import com.geolog.app.data.FieldDefinition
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

private enum class CapturePopup { NONE, TOOLS, PROJECT_SWITCHER, MANUAL_GPS }

private val IconShadowColor = Color(0x8A000000)
private val HudTextShadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 1.5f), blurRadius = 4f)

// Isolated zoom state holder so stepless pinch & stepped slider NEVER recompose CaptureScreen!
@Stable
private class ZoomUiState {
    var effectiveZoom by mutableFloatStateOf(1.0f)
    var mainMinZoom by mutableFloatStateOf(1.0f)
    var mainMaxZoom by mutableFloatStateOf(4.0f)
    var fallbackWideCameraId by mutableStateOf<String?>(null)
    var fallbackWideRatio by mutableFloatStateOf(0.6f)
    var usingFallbackWide by mutableStateOf(false)
    var pendingTargetZoomAfterBind by mutableFloatStateOf(1.0f)

    val effectiveMinZoom: Float
        get() = if (fallbackWideCameraId != null && mainMinZoom >= 0.95f) {
            fallbackWideRatio
        } else {
            mainMinZoom
        }

    val effectiveMaxZoom: Float
        get() = mainMaxZoom.coerceAtLeast(1.0f)

    fun resetForLensSwitch() {
        usingFallbackWide = false
        fallbackWideCameraId = null
        mainMinZoom = 1.0f
        mainMaxZoom = 4.0f
        effectiveZoom = 1.0f
        pendingTargetZoomAfterBind = 1.0f
    }
}

@Composable
fun CaptureScreen(
    vm: GeoLogViewModel,
    hasCameraPermission: Boolean,
    isOnboarding: Boolean,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val topSafeInsetDp = with(density) {
        maxOf(
            WindowInsets.statusBars.getTop(density),
            WindowInsets.displayCutout.getTop(density)
        ).toDp()
    }

    val projects by vm.projects.collectAsState()
    val activeProjectId by vm.activeProjectId.collectAsState()
    val records by vm.records.collectAsState()
    val activeRecordId by vm.activeRecordId.collectAsState()
    val drawerOpen by vm.drawerOpen.collectAsState()
    val showGrid by vm.showGrid.collectAsState()
    val showStatusHud by vm.showStatusHud.collectAsState()
    val flashMode by vm.flashMode.collectAsState()
    val photoQuality by vm.photoQuality.collectAsState()
    val staffList by vm.staffList.collectAsState()

    val activeProject = projects.find { it.id == activeProjectId }
    val fields = remember(activeProject) { vm.decodeFields(activeProject) }
    val activeRecord = records.find { it.id == activeRecordId } ?: records.firstOrNull()
    val activeValues = remember(activeRecord) { vm.decodeValues(activeRecord) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val boundCameraRef = remember { mutableStateOf<Camera?>(null) }
    val zoomUi = remember { ZoomUiState() }
    var activePopup by remember { mutableStateOf(CapturePopup.NONE) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    // Thermal idle guard: sleep camera + GPS + sensors after 45s of no interaction (even if drawer left open)
    var lastActivityTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var cameraSleeping by remember { mutableStateOf(false) }

    var uiRotationDeg by remember { mutableFloatStateOf(0f) }
    var captureTargetRotation by remember { mutableIntStateOf(AndroidSurface.ROTATION_0) }
    val rotState: State<Float> = animateFloatAsState(
        targetValue = uiRotationDeg,
        animationSpec = tween(durationMillis = 220),
        label = "cameraIconRotation"
    )

    // Status HUD transition: fade out first, swap corner & rotation while hidden, then fade back in
    var displayedHudRotation by remember { mutableFloatStateOf(0f) }
    var hudTransitionHidden by remember { mutableStateOf(false) }
    LaunchedEffect(uiRotationDeg) {
        if (uiRotationDeg != displayedHudRotation) {
            hudTransitionHidden = true
            delay(160L)
            displayedHudRotation = uiRotationDeg
            delay(35L)
            hudTransitionHidden = false
        }
    }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(850L)
            focusTapOffset = null
        }
    }

    LaunchedEffect(lastActivityTick, isOnboarding) {
        cameraSleeping = false
        if (!isOnboarding) {
            delay(45_000L)
            cameraSleeping = true
        }
    }

    val shouldRunCamera = hasCameraPermission && !cameraSleeping && !isOnboarding

    // Sync camera awake state to ViewModel so MainActivity immediately pauses GPS when camera sleeps
    LaunchedEffect(shouldRunCamera) {
        vm.setCameraAwake(shouldRunCamera)
    }

    // Run compass ONLY when camera is active AND user has Status HUD turned ON
    LaunchedEffect(shouldRunCamera, showStatusHud) {
        if (shouldRunCamera && showStatusHud) vm.telemetryManager.startCompass()
        else vm.telemetryManager.stopCompass()
    }
    DisposableEffect(Unit) {
        onDispose {
            vm.telemetryManager.stopCompass()
            vm.setCameraAwake(false)
        }
    }

    // Run OrientationEventListener ONLY while camera is awake (eliminates idle accelerometer wakeups)
    DisposableEffect(context, shouldRunCamera) {
        if (!shouldRunCamera) {
            onDispose {}
        } else {
            val listener = object : OrientationEventListener(context) {
                private var lastEventMs = 0L
                override fun onOrientationChanged(orientation: Int) {
                    if (orientation == ORIENTATION_UNKNOWN) return
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - lastEventMs < 200L) return
                    lastEventMs = now
                    when {
                        orientation >= 330 || orientation <= 30 -> {
                            if (uiRotationDeg != 0f) uiRotationDeg = 0f
                            if (captureTargetRotation != AndroidSurface.ROTATION_0) {
                                captureTargetRotation = AndroidSurface.ROTATION_0
                            }
                        }
                        orientation in 60..120 -> {
                            if (uiRotationDeg != -90f) uiRotationDeg = -90f
                            if (captureTargetRotation != AndroidSurface.ROTATION_270) {
                                captureTargetRotation = AndroidSurface.ROTATION_270
                            }
                        }
                        orientation in 240..300 -> {
                            if (uiRotationDeg != 90f) uiRotationDeg = 90f
                            if (captureTargetRotation != AndroidSurface.ROTATION_90) {
                                captureTargetRotation = AndroidSurface.ROTATION_90
                            }
                        }
                    }
                }
            }
            if (listener.canDetectOrientation()) listener.enable()
            onDispose { listener.disable() }
        }
    }

    LaunchedEffect(captureTargetRotation, imageCapture) {
        imageCapture?.targetRotation = captureTargetRotation
    }
    LaunchedEffect(flashMode, imageCapture) {
        imageCapture?.flashMode = flashMode
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        lastActivityTick = System.currentTimeMillis()
        if (uri != null) vm.createRecordFromGalleryUri(uri)
    }

    val isLandscape = uiRotationDeg != 0f
    val isLandscapeCW = uiRotationDeg == -90f
    val hudVisible = showStatusHud && !drawerOpen && !hudTransitionHidden

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // FULL-BLEED VIEWFINDER (Hardware SurfaceView + Low-Power Camera2Interop)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (shouldRunCamera) {
                    CameraPreviewSurface(
                        lensFacing = lensFacing,
                        targetRotation = captureTargetRotation,
                        flashMode = flashMode,
                        boundCameraRef = boundCameraRef,
                        zoomUi = zoomUi,
                        onImageCaptureReady = { imageCapture = it },
                        onFocusTap = { offset ->
                            activePopup = CapturePopup.NONE
                            focusTapOffset = offset
                        },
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
                            modifier = Modifier.graphicsLayer { rotationZ = rotState.value }
                        )
                    }
                }

                // 3x3 Composition Grid
                if (showGrid && shouldRunCamera) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Color.White.copy(alpha = 0.22f)
                        drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                        drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                        drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                        drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                    }
                }

                // Tap-to-Focus Visual Indicator
                focusTapOffset?.let { tap ->
                    val ringPx = with(density) { 54.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (tap.x - ringPx / 2f).roundToInt(),
                                    (tap.y - ringPx / 2f).roundToInt()
                                )
                            }
                            .size(54.dp)
                            .border(1.5.dp, GeoColors.Accent, RoundedCornerShape(3.dp))
                    )
                }

                // RECORD DRAWER TRIGGER — Flat Icon
                if (!drawerOpen) {
                    val triggerModifier = if (isLandscapeCW) {
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, bottom = 104.dp)
                            .rotateLayout(-90f)
                    } else {
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = topSafeInsetDp + 6.dp, end = 12.dp)
                            .rotateLayout(uiRotationDeg)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = triggerModifier
                            .size(40.dp)
                            .zIndex(8f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                lastActivityTick = System.currentTimeMillis()
                                activePopup = CapturePopup.NONE
                                vm.setDrawerOpen(true)
                            }
                    ) {
                        ShadowedFlatIcon(
                            imageVector = if (isLandscape) Icons.AutoMirrored.Filled.KeyboardArrowRight
                            else Icons.Default.KeyboardArrowDown,
                            contentDescription = "展开记录抽屉",
                            tint = Color.White,
                            size = 28.dp
                        )
                    }
                }

                // FULL-BLEED NON-BLOCKING RECORD DRAWER
                if (!isLandscapeCW) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = drawerOpen,
                        enter = slideInVertically(tween(220, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(150)),
                        exit = slideOutVertically(tween(190, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(130)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .zIndex(12f)
                    ) {
                        if (isLandscape) {
                            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                                Box(modifier = Modifier.fillMaxSize().rotateLayout(90f)) {
                                    CaptureDrawerPanel(
                                        vm = vm,
                                        fields = fields,
                                        records = records,
                                        activeRecord = activeRecord,
                                        activeValues = activeValues,
                                        staffList = staffList,
                                        isLandscape = true,
                                        topSafeInsetDp = 0.dp,
                                        leftSafeInsetDp = topSafeInsetDp,
                                        onInteract = { lastActivityTick = System.currentTimeMillis() },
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
                                topSafeInsetDp = topSafeInsetDp,
                                leftSafeInsetDp = 0.dp,
                                onInteract = { lastActivityTick = System.currentTimeMillis() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.48f)
                            )
                        }
                    }
                } else {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = drawerOpen,
                        enter = slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(150)),
                        exit = slideOutVertically(tween(190, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(130)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 86.dp)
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
                                    topSafeInsetDp = 0.dp,
                                    leftSafeInsetDp = 0.dp,
                                    onInteract = { lastActivityTick = System.currentTimeMillis() },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // FRAMELESS STATUS HUD (Isolated telemetry collector -> zero parent recomposition)
                val hudAnchorModifier = when (displayedHudRotation) {
                    -90f -> Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = topSafeInsetDp + 10.dp)
                    else -> Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 140.dp)
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = hudVisible,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                    modifier = hudAnchorModifier.zIndex(7f)
                ) {
                    Box(modifier = Modifier.rotateLayout(displayedHudRotation)) {
                        TelemetryStatusOverlay(
                            vm = vm,
                            onClick = {
                                lastActivityTick = System.currentTimeMillis()
                                vm.telemetryManager.requestImmediateFixIfStale()
                                activePopup = CapturePopup.MANUAL_GPS
                            }
                        )
                    }
                }

                // UNIFIED DARK FLOATING POPUPS (Tools / Project Switcher / Manual GPS)
                androidx.compose.animation.AnimatedVisibility(
                    visible = activePopup != CapturePopup.NONE,
                    enter = slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(150)),
                    exit = slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 90.dp)
                        .imePadding()
                        .zIndex(15f)
                ) {
                    when (activePopup) {
                        CapturePopup.TOOLS -> DarkFloatingPanel(
                            title = "相机辅助工具",
                            onClose = { activePopup = CapturePopup.NONE }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CameraToolItem(
                                    icon = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                                    label = if (showGrid) "网格 开" else "网格 关",
                                    active = showGrid,
                                    rotState = rotState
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
                                    rotState = rotState
                                ) {
                                    lastActivityTick = System.currentTimeMillis()
                                    vm.cycleFlashMode()
                                }

                                CameraToolItem(
                                    icon = Icons.Default.PhotoLibrary,
                                    label = "相册导入",
                                    active = false,
                                    rotState = rotState
                                ) {
                                    lastActivityTick = System.currentTimeMillis()
                                    activePopup = CapturePopup.NONE
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }

                                CameraToolItem(
                                    icon = Icons.Default.MyLocation,
                                    label = "校准坐标",
                                    active = false,
                                    rotState = rotState
                                ) {
                                    lastActivityTick = System.currentTimeMillis()
                                    activePopup = CapturePopup.MANUAL_GPS
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                            // Photo Quality Switcher (经济 / 标准 / 高清 / 原画)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("画质", color = Color(0xFF9AA1AE), fontSize = 11.sp)
                                PhotoQuality.entries.forEach { q ->
                                    val selected = q == photoQuality
                                    Surface(
                                        color = if (selected) GeoColors.Accent else Color(0x26FFFFFF),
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

                        CapturePopup.PROJECT_SWITCHER -> DarkFloatingPanel(
                            title = "切换当前项目",
                            onClose = { activePopup = CapturePopup.NONE }
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                projects.forEach { proj ->
                                    val selected = proj.id == activeProjectId
                                    Surface(
                                        color = if (selected) GeoColors.Accent.copy(alpha = 0.22f) else Color(0x1AFFFFFF),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) GeoColors.Accent else Color.White.copy(alpha = 0.12f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                lastActivityTick = System.currentTimeMillis()
                                                vm.selectProject(proj.id)
                                                activePopup = CapturePopup.NONE
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = proj.name,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "当前项目",
                                                    tint = GeoColors.Accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        CapturePopup.MANUAL_GPS -> ManualGpsFloatingPanel(
                            vm = vm,
                            onClose = { activePopup = CapturePopup.NONE }
                        )

                        CapturePopup.NONE -> {}
                    }
                }

                // GRAPHICAL STEPPED ZOOM SLIDER (Isolated composable -> zero parent recomposition on zoom!)
                if (shouldRunCamera && activePopup == CapturePopup.NONE) {
                    ZoomControlOverlay(
                        zoomUi = zoomUi,
                        boundCameraRef = boundCameraRef,
                        rotState = rotState,
                        onUserInteraction = { lastActivityTick = System.currentTimeMillis() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 86.dp)
                            .zIndex(9f)
                    )
                }

                // TRANSPARENT FLOATING SHUTTER ROW — Flat Icons except Shutter Button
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
                    // Slot 1: Flat Record Count Badge (Click -> Switch Project)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer { rotationZ = rotState.value }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                lastActivityTick = System.currentTimeMillis()
                                activePopup = if (activePopup == CapturePopup.PROJECT_SWITCHER) {
                                    CapturePopup.NONE
                                } else {
                                    CapturePopup.PROJECT_SWITCHER
                                }
                            }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = records.size.toString(),
                                style = MonoStyle.copy(
                                    color = if (activePopup == CapturePopup.PROJECT_SWITCHER) GeoColors.Accent else Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = HudTextShadow
                                )
                            )
                            ShadowedFlatIcon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "切换项目",
                                tint = if (activePopup == CapturePopup.PROJECT_SWITCHER) GeoColors.Accent else Color.White.copy(alpha = 0.85f),
                                size = 14.dp
                            )
                        }
                    }

                    // Slot 2: Flat Camera Other Tools Drawer Trigger
                    FlatCameraIconButton(
                        rotState = rotState,
                        onClick = {
                            lastActivityTick = System.currentTimeMillis()
                            activePopup = if (activePopup == CapturePopup.TOOLS) {
                                CapturePopup.NONE
                            } else {
                                CapturePopup.TOOLS
                            }
                        }
                    ) {
                        ShadowedFlatIcon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = "相机其他工具",
                            tint = if (activePopup == CapturePopup.TOOLS) GeoColors.Accent else Color.White,
                            size = 24.dp
                        )
                    }

                    // Slot 3: Main Vermilion-Ring Shutter Button (Preserved)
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
                                activePopup = CapturePopup.NONE
                                vm.telemetryManager.requestImmediateFixIfStale()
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

                    // Slot 4: Flat Flip Camera Icon
                    FlatCameraIconButton(
                        rotState = rotState,
                        onClick = {
                            lastActivityTick = System.currentTimeMillis()
                            zoomUi.resetForLensSwitch()
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                                CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                        }
                    ) {
                        ShadowedFlatIcon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "翻转镜头",
                            tint = Color.White,
                            size = 24.dp
                        )
                    }

                    // Slot 5 (v5 Grid slot): Flat Status Display Toggle Icon
                    FlatCameraIconButton(
                        rotState = rotState,
                        onClick = {
                            lastActivityTick = System.currentTimeMillis()
                            vm.toggleStatusHud()
                        }
                    ) {
                        ShadowedFlatIcon(
                            imageVector = if (showStatusHud) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "状态显示开关",
                            tint = if (showStatusHud) Color.White else Color.White.copy(alpha = 0.45f),
                            size = 24.dp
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
                    DarkNavItem("拍摄", Icons.Default.CameraAlt, selected = true, rotState = rotState) {}
                    DarkNavItem("记录", Icons.Default.ListAlt, selected = false, rotState = rotState) {
                        vm.setTab(AppTab.RECORDS)
                    }
                    DarkNavItem("配置", Icons.Default.Tune, selected = false, rotState = rotState) {
                        vm.setTab(AppTab.CONFIG)
                    }
                }
            }
        }
    }
}

// Isolated Graphical Stepped Zoom Slider + 1x-Hidden Click-to-Reset Readout
@Composable
private fun ZoomControlOverlay(
    zoomUi: ZoomUiState,
    boundCameraRef: MutableState<Camera?>,
    rotState: State<Float>,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentZoom = zoomUi.effectiveZoom
    val minZ = zoomUi.effectiveMinZoom
    val maxZ = zoomUi.effectiveMaxZoom

    // Discrete stops for the graphical stepped slider (includes ultra-wide < 1.0x when available)
    val stops = remember(minZ, maxZ) {
        buildList {
            if (minZ < 0.94f) {
                add((minZ * 10f).roundToInt() / 10f)
            }
            add(1.0f)
            if (maxZ >= 2.0f) add(2.0f)
            if (maxZ >= 3.0f) add(3.0f)
            if (maxZ >= 5.0f) add(5.0f)
            else if (maxZ >= 4.0f && !contains(3.0f)) add(4.0f)
            if (size == 1 && maxZ > 1.2f) {
                add((maxZ * 10f).roundToInt() / 10f)
            }
        }
    }

    val oneXIndex = remember(stops) { stops.indexOfFirst { abs(it - 1.0f) < 0.05f }.coerceAtLeast(0) }

    fun applyTargetZoom(targetEffective: Float) {
        onUserInteraction()
        val needsFallbackWide = zoomUi.fallbackWideCameraId != null &&
            zoomUi.mainMinZoom >= 0.95f &&
            targetEffective < 0.98f

        if (needsFallbackWide) {
            val wideHwZoom = (targetEffective / zoomUi.fallbackWideRatio).coerceAtLeast(1.0f)
            if (!zoomUi.usingFallbackWide) {
                zoomUi.pendingTargetZoomAfterBind = wideHwZoom
                zoomUi.effectiveZoom = targetEffective
                zoomUi.usingFallbackWide = true
            } else {
                boundCameraRef.value?.cameraControl?.setZoomRatio(wideHwZoom)
            }
        } else {
            val clamped = targetEffective.coerceIn(zoomUi.mainMinZoom, zoomUi.mainMaxZoom)
            if (zoomUi.usingFallbackWide) {
                zoomUi.pendingTargetZoomAfterBind = clamped
                zoomUi.effectiveZoom = clamped
                zoomUi.usingFallbackWide = false
            } else {
                boundCameraRef.value?.cameraControl?.setZoomRatio(clamped)
            }
        }
    }

    // Piecewise-linear mapping so stepless pinch glides smoothly across discrete stop nodes
    fun zoomToTrackFraction(z: Float): Float {
        if (stops.size <= 1) return 0.5f
        if (z <= stops.first()) return 0f
        if (z >= stops.last()) return 1f
        val segCount = stops.size - 1
        for (i in 0 until segCount) {
            val a = stops[i]
            val b = stops[i + 1]
            if (z in a..b) {
                val localT = if (b > a) (z - a) / (b - a) else 0f
                return ((i + localT) / segCount.toFloat()).coerceIn(0f, 1f)
            }
        }
        return 0f
    }

    fun nearestStopIndex(z: Float): Int {
        if (stops.isEmpty()) return 0
        var best = 0
        var bestDist = abs(z - stops[0])
        for (i in 1 until stops.size) {
            val d = abs(z - stops[i])
            if (d < bestDist) {
                bestDist = d
                best = i
            }
        }
        return best
    }

    val isOneX = abs(currentZoom - 1.0f) < 0.045f
    val readoutText = if (abs(currentZoom - currentZoom.roundToInt()) < 0.05f && currentZoom >= 1.0f) {
        "${currentZoom.roundToInt()}×"
    } else {
        String.format(Locale.US, "%.1f×", currentZoom)
    }

    val thumbFraction = zoomToTrackFraction(currentZoom)
    val oneXFraction = if (stops.size > 1) oneXIndex.toFloat() / (stops.size - 1).toFloat() else 0.5f
    var lastDraggedStopIdx by remember { mutableIntStateOf(-1) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        // 1x: hidden | Zoomed in or out: show numeric badge, tap to restore 1x
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(26.dp)
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !isOneX,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(120))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .graphicsLayer { rotationZ = rotState.value }
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x88111318))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            applyTargetZoom(1.0f)
                        }
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = readoutText,
                        style = MonoStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            shadow = HudTextShadow
                        )
                    )
                }
            }
        }

        if (stops.size > 1) {
            // Graphical Stepped Slider: [ZoomOut Icon] — [Node Rail + Active Thumb] — [ZoomIn Icon]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { rotationZ = rotState.value }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val idx = nearestStopIndex(currentZoom)
                            val targetIdx = if (currentZoom > stops[idx] + 0.06f) idx else (idx - 1).coerceAtLeast(0)
                            if (targetIdx != idx || abs(currentZoom - stops[targetIdx]) > 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                applyTargetZoom(stops[targetIdx])
                            }
                        }
                ) {
                    ShadowedFlatIcon(
                        imageVector = Icons.Default.ZoomOut,
                        contentDescription = "缩小一级",
                        tint = if (currentZoom > stops.first() + 0.04f) Color.White else Color.White.copy(alpha = 0.35f),
                        size = 18.dp
                    )
                }

                Box(
                    modifier = Modifier
                        .width(188.dp)
                        .height(30.dp)
                        .pointerInput(stops) {
                            detectTapGestures { pos ->
                                val pad = 10.dp.toPx()
                                val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                val f = ((pos.x - pad) / usable).coerceIn(0f, 1f)
                                val stepIdx = (f * (stops.size - 1)).roundToInt().coerceIn(0, stops.lastIndex)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                applyTargetZoom(stops[stepIdx])
                            }
                        }
                        .pointerInput(stops) {
                            detectHorizontalDragGestures(
                                onDragStart = { lastDraggedStopIdx = nearestStopIndex(zoomUi.effectiveZoom) },
                                onDragEnd = { lastDraggedStopIdx = -1 },
                                onDragCancel = { lastDraggedStopIdx = -1 },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val pad = 10.dp.toPx()
                                    val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                    val f = ((change.position.x - pad) / usable).coerceIn(0f, 1f)
                                    val stepIdx = (f * (stops.size - 1)).roundToInt().coerceIn(0, stops.lastIndex)
                                    if (stepIdx != lastDraggedStopIdx) {
                                        lastDraggedStopIdx = stepIdx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        applyTargetZoom(stops[stepIdx])
                                    }
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 10.dp.toPx()
                        val left = pad
                        val right = size.width - pad
                        val usable = (right - left).coerceAtLeast(1f)
                        val cy = size.height / 2f

                        // Soft dark rail shadow for outdoor contrast
                        drawLine(
                            color = Color(0x77000000),
                            start = Offset(left, cy),
                            end = Offset(right, cy),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Base clean track rail
                        drawLine(
                            color = Color.White.copy(alpha = 0.42f),
                            start = Offset(left, cy),
                            end = Offset(right, cy),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Active span between 1x anchor and current zoom thumb
                        val oneXPos = left + oneXFraction * usable
                        val thumbX = left + thumbFraction * usable
                        if (abs(thumbX - oneXPos) > 2f) {
                            drawLine(
                                color = GeoColors.Accent.copy(alpha = 0.85f),
                                start = Offset(oneXPos, cy),
                                end = Offset(thumbX, cy),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Discrete graphical stop nodes
                        val segCount = (stops.size - 1).coerceAtLeast(1)
                        stops.forEachIndexed { idx, _ ->
                            val nx = left + (idx.toFloat() / segCount.toFloat()) * usable
                            val isAnchorOneX = idx == oneXIndex
                            val outerR = if (isAnchorOneX) 4.5.dp.toPx() else 3.2.dp.toPx()
                            drawCircle(Color(0x99000000), radius = outerR + 1.dp.toPx(), center = Offset(nx, cy))
                            drawCircle(
                                color = if (isAnchorOneX) Color.White else Color.White.copy(alpha = 0.72f),
                                radius = outerR,
                                center = Offset(nx, cy)
                            )
                            if (isAnchorOneX) {
                                drawCircle(Color(0xFF14171E), radius = 1.8.dp.toPx(), center = Offset(nx, cy))
                            }
                        }

                        // Active graphical thumb knob
                        drawCircle(Color(0xAA000000), radius = 7.8.dp.toPx(), center = Offset(thumbX, cy))
                        drawCircle(Color.White, radius = 6.5.dp.toPx(), center = Offset(thumbX, cy))
                        drawCircle(GeoColors.Accent, radius = 4.2.dp.toPx(), center = Offset(thumbX, cy))
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { rotationZ = rotState.value }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val idx = nearestStopIndex(currentZoom)
                            val targetIdx = if (currentZoom < stops[idx] - 0.06f) idx else (idx + 1).coerceAtMost(stops.lastIndex)
                            if (targetIdx != idx || abs(currentZoom - stops[targetIdx]) > 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                applyTargetZoom(stops[targetIdx])
                            }
                        }
                ) {
                    ShadowedFlatIcon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "放大一级",
                        tint = if (currentZoom < stops.last() - 0.04f) Color.White else Color.White.copy(alpha = 0.35f),
                        size = 18.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun FlatCameraIconButton(
    rotState: State<Float>,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer { rotationZ = rotState.value }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        content()
    }
}

@Composable
private fun ShadowedFlatIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    size: Dp
) {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = IconShadowColor,
            modifier = Modifier.size(size).offset(x = 0.dp, y = 1.dp)
        )
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}

@Composable
private fun DarkFloatingPanel(
    title: String,
    onClose: () -> Unit,
    content: @Composable () -> Unit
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
                Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "关闭",
                    tint = Color(0xFF9AA1AE),
                    modifier = Modifier.size(18.dp).clickable(onClick = onClose)
                )
            }
            content()
        }
    }
}

@Composable
private fun ManualGpsFloatingPanel(
    vm: GeoLogViewModel,
    onClose: () -> Unit
) {
    val telemetry by vm.telemetry.collectAsState()
    var latText by remember { mutableStateOf(telemetry.latitude?.toString() ?: "") }
    var lonText by remember { mutableStateOf(telemetry.longitude?.toString() ?: "") }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GeoColors.Accent,
        unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = Color(0xFFC8CDD6),
        unfocusedLabelColor = Color(0xFF9AA1AE),
        focusedContainerColor = Color(0x1AFFFFFF),
        unfocusedContainerColor = Color(0x14FFFFFF)
    )

    DarkFloatingPanel(title = "手动校准坐标 (WGS84)", onClose = onClose) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { Text("纬度", fontSize = 11.sp) },
                singleLine = true,
                textStyle = MonoStyle.copy(fontSize = 12.sp),
                colors = darkFieldColors,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lonText,
                onValueChange = { lonText = it },
                label = { Text("经度", fontSize = 11.sp) },
                singleLine = true,
                textStyle = MonoStyle.copy(fontSize = 12.sp),
                colors = darkFieldColors,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            TextButton(onClick = {
                vm.telemetryManager.clearManualLocation()
                onClose()
            }) {
                Text("恢复自动 GPS", color = Color(0xFFC8CDD6), fontSize = 12.sp)
            }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    if (lat != null && lon != null) vm.telemetryManager.setManualLocation(lat, lon)
                    onClose()
                },
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text("应用", fontSize = 12.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun CameraToolItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    rotState: State<Float>,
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
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) GeoColors.Accent else Color.White,
            modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = rotState.value }
        )
        Text(text = label, color = if (active) Color.White else Color(0xFFC8CDD6), fontSize = 10.sp)
    }
}

@Composable
private fun TelemetryStatusOverlay(
    vm: GeoLogViewModel,
    onClick: () -> Unit
) {
    val telemetry by vm.telemetry.collectAsState()
    val coordLine = if (telemetry.latitude != null && telemetry.longitude != null) {
        String.format(Locale.US, "%.5f, %.5f", telemetry.latitude, telemetry.longitude)
    } else {
        "GPS 定位中..."
    }
    val accPart = when {
        telemetry.isManualLocation -> "手动"
        telemetry.accuracy != null -> "±${telemetry.accuracy!!.roundToInt()}m"
        else -> null
    }
    val azPart = telemetry.azimuth?.let { "${it}° ${azimuthLabel(it)}" }
    val metaLine = listOfNotNull(accPart, azPart).joinToString(" · ")

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = coordLine,
            style = MonoStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                shadow = HudTextShadow
            ),
            maxLines = 1
        )
        if (metaLine.isNotEmpty()) {
            Text(
                text = metaLine,
                style = MonoStyle.copy(
                    fontSize = 10.sp,
                    color = Color(0xFFE6E9EF),
                    shadow = HudTextShadow
                ),
                maxLines = 1
            )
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
    topSafeInsetDp: Dp,
    leftSafeInsetDp: Dp,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currIdx = if (activeRecord != null) records.indexOfFirst { it.id == activeRecord.id } else -1
    val panelShape = if (isLandscape) {
        RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
    } else {
        RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
    }

    Surface(
        color = GeoColors.Surface.copy(alpha = 0.97f),
        shape = panelShape,
        border = BorderStroke(1.dp, GeoColors.Border),
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onInteract() }
            )
            .let { base ->
                if (isLandscape) {
                    base.pointerInput(Unit) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                totalDrag += dragAmount
                                if (totalDrag < -72f) {
                                    vm.setDrawerOpen(false)
                                    totalDrag = 0f
                                }
                            }
                        )
                    }
                } else {
                    base
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GeoColors.Canvas)
                    .padding(top = topSafeInsetDp, start = leftSafeInsetDp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    if (isLandscape) {
                        IconButton(onClick = { vm.setDrawerOpen(false) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "收起抽屉",
                                tint = GeoColors.Ink
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onInteract()
                            if (currIdx in 0 until records.lastIndex) vm.selectRecord(records[currIdx + 1].id)
                        },
                        enabled = currIdx in 0 until records.lastIndex,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上一条", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = activeRecord?.code ?: "—",
                        style = MonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GeoColors.Ink)
                    )
                    IconButton(
                        onClick = {
                            onInteract()
                            if (currIdx > 0) vm.selectRecord(records[currIdx - 1].id)
                        },
                        enabled = currIdx > 0,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下一条", modifier = Modifier.size(18.dp))
                    }

                    Spacer(Modifier.weight(1f))

                    IconButton(
                        onClick = {
                            onInteract()
                            vm.createRecordWithoutPhoto()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "无图新建", tint = GeoColors.Accent, modifier = Modifier.size(20.dp))
                    }

                    if (activeRecord != null && records.size > 1) {
                        IconButton(
                            onClick = {
                                onInteract()
                                vm.copyPreviousValuesInto(activeRecord)
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "复用上条", tint = GeoColors.InkMuted, modifier = Modifier.size(17.dp))
                        }
                    }

                    if (!isLandscape) {
                        IconButton(onClick = { vm.setDrawerOpen(false) }, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "收起抽屉",
                                tint = GeoColors.Ink,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = GeoColors.Border)

            LazyColumn(
                contentPadding = PaddingValues(
                    start = leftSafeInsetDp + 12.dp,
                    end = 12.dp,
                    top = 6.dp,
                    bottom = 14.dp
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
            ) {
                items(
                    items = fields,
                    key = { it.id },
                    contentType = { it.type }
                ) { field ->
                    DynamicFieldInput(
                        field = field,
                        value = activeValues[field.id] ?: "",
                        staffList = staffList,
                        onValueChange = { newVal ->
                            onInteract()
                            if (activeRecord != null) {
                                vm.updateRecordField(activeRecord, field.id, newVal)
                            } else {
                                vm.createRecordWithoutPhoto(mapOf(field.id to newVal))
                            }
                        }
                    )
                }
            }

            if (!isLandscape) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .pointerInput(Unit) {
                            var totalDrag = 0f
                            detectVerticalDragGestures(
                                onDragStart = { totalDrag = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    totalDrag += dragAmount
                                    if (totalDrag < -36f) {
                                        vm.setDrawerOpen(false)
                                        totalDrag = 0f
                                    }
                                }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { vm.setDrawerOpen(false) }
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(GeoColors.Border)
                    )
                }
            }
        }
    }
}

@Composable
private fun DarkNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    rotState: State<Float>,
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
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotState.value }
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

@OptIn(ExperimentalCamera2Interop::class)
private fun selectLowPowerFpsRange(cameraInfo: CameraInfo?): Range<Int>? {
    if (cameraInfo == null) return null
    return runCatching {
        val ranges = Camera2CameraInfo.from(cameraInfo)
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?: return null
        val candidates = ranges.filter { it.upper in 20..30 && it.lower >= 5 }
        if (candidates.isEmpty()) return null
        // Prefer variable FPS range (lower < upper) with lower ceiling (<=24fps) to cut ISP heat
        candidates.minWithOrNull(
            compareBy<Range<Int>>(
                { if (it.lower < it.upper) 0 else 1 },
                { if (it.upper <= 24) 0 else 1 },
                { it.upper },
                { it.lower }
            )
        )
    }.getOrNull()
}

@OptIn(ExperimentalCamera2Interop::class)
private fun discoverFallbackUltraWide(
    provider: ProcessCameraProvider,
    mainBackInfo: CameraInfo
): Pair<String, Float>? {
    return runCatching {
        val mainC2 = Camera2CameraInfo.from(mainBackInfo)
        val mainId = mainC2.cameraId
        val mainFocal = mainC2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.firstOrNull() ?: return null
        if (mainFocal <= 0f) return null

        var bestWideId: String? = null
        var bestWideFocal = mainFocal

        for (info in provider.availableCameraInfos) {
            val c2 = Camera2CameraInfo.from(info)
            if (c2.cameraId == mainId) continue
            val facing = c2.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
            if (facing != CameraCharacteristics.LENS_FACING_BACK) continue
            val focal = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                ?.firstOrNull() ?: continue
            if (focal > 0.5f && focal < mainFocal * 0.85f && focal < bestWideFocal) {
                bestWideFocal = focal
                bestWideId = c2.cameraId
            }
        }

        val wideId = bestWideId ?: return null
        val estRatio = ((bestWideFocal / mainFocal).coerceIn(0.45f, 0.75f) * 10f).roundToInt() / 10f
        wideId to estRatio
    }.getOrNull()
}

@SuppressLint("ClickableViewAccessibility")
@OptIn(ExperimentalCamera2Interop::class)
@Composable
private fun CameraPreviewSurface(
    lensFacing: Int,
    targetRotation: Int,
    flashMode: Int,
    boundCameraRef: MutableState<Camera?>,
    zoomUi: ZoomUiState,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onFocusTap: (Offset) -> Unit,
    onUserInteraction: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val useFallbackWide = zoomUi.usingFallbackWide && lensFacing == CameraSelector.LENS_FACING_BACK

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Observe hardware zoom state and map seamlessly to ZoomUiState
    val currentCamera = boundCameraRef.value
    DisposableEffect(currentCamera, lifecycleOwner, useFallbackWide) {
        val cam = currentCamera
        if (cam == null) {
            onDispose {}
        } else {
            val observer = Observer<ZoomState> { zs ->
                if (useFallbackWide) {
                    zoomUi.effectiveZoom = (zoomUi.fallbackWideRatio * zs.zoomRatio)
                        .coerceIn(zoomUi.fallbackWideRatio, 0.99f)
                } else {
                    zoomUi.mainMinZoom = zs.minZoomRatio
                    zoomUi.mainMaxZoom = zs.maxZoomRatio
                    zoomUi.effectiveZoom = zs.zoomRatio
                }
            }
            cam.cameraInfo.zoomState.observe(lifecycleOwner, observer)
            onDispose { cam.cameraInfo.zoomState.removeObserver(observer) }
        }
    }

    // Stepless pinch-to-zoom (including seamless ultra-wide handoff) + tap-to-focus
    DisposableEffect(previewView) {
        val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                private var pinchOutAccum = 1.0f

                override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                    pinchOutAccum = 1.0f
                    return true
                }

                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val cam = boundCameraRef.value ?: return false
                    val zs = cam.cameraInfo.zoomState.value ?: return false
                    onUserInteraction()

                    if (zoomUi.usingFallbackWide) {
                        val nextWideHw = zs.zoomRatio * detector.scaleFactor
                        val nextEffective = zoomUi.fallbackWideRatio * nextWideHw
                        if (nextEffective >= 0.98f) {
                            // Crossed 1.0x upward -> switch back to main back camera seamlessly
                            zoomUi.pendingTargetZoomAfterBind = 1.0f
                            zoomUi.usingFallbackWide = false
                            return true
                        }
                        val clampedHw = nextWideHw.coerceIn(
                            zs.minZoomRatio,
                            minOf(zs.maxZoomRatio, 0.99f / zoomUi.fallbackWideRatio)
                        )
                        cam.cameraControl.setZoomRatio(clampedHw)
                        return true
                    }

                    val nextZoom = zs.zoomRatio * detector.scaleFactor
                    if (nextZoom < zs.minZoomRatio &&
                        zs.minZoomRatio >= 0.95f &&
                        zoomUi.fallbackWideCameraId != null
                    ) {
                        pinchOutAccum *= detector.scaleFactor
                        if (pinchOutAccum < 0.88f) {
                            // Pinched out past 1.0x -> engage fallback ultra-wide lens
                            zoomUi.pendingTargetZoomAfterBind = 1.0f
                            zoomUi.usingFallbackWide = true
                            pinchOutAccum = 1.0f
                        }
                        return true
                    }

                    cam.cameraControl.setZoomRatio(nextZoom.coerceIn(zs.minZoomRatio, zs.maxZoomRatio))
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

    LaunchedEffect(lensFacing, useFallbackWide) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val targetWideId = if (useFallbackWide) zoomUi.fallbackWideCameraId else null

                val selector = if (targetWideId != null) {
                    CameraSelector.Builder()
                        .addCameraFilter { infos ->
                            val matched = infos.filter {
                                runCatching { Camera2CameraInfo.from(it).cameraId == targetWideId }.getOrDefault(false)
                            }
                            matched.ifEmpty { infos }
                        }
                        .build()
                } else {
                    CameraSelector.Builder().requireLensFacing(lensFacing).build()
                }

                val targetInfo = if (targetWideId != null) {
                    provider.availableCameraInfos.firstOrNull {
                        runCatching { Camera2CameraInfo.from(it).cameraId == targetWideId }.getOrDefault(false)
                    }
                } else {
                    val wantFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                        CameraCharacteristics.LENS_FACING_FRONT
                    } else {
                        CameraCharacteristics.LENS_FACING_BACK
                    }
                    provider.availableCameraInfos.firstOrNull {
                        runCatching {
                            Camera2CameraInfo.from(it)
                                .getCameraCharacteristic(CameraCharacteristics.LENS_FACING) == wantFacing
                        }.getOrDefault(false)
                    }
                }

                val lowHeatPreviewSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(960, 720),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val previewBuilder = Preview.Builder()
                    .setResolutionSelector(lowHeatPreviewSelector)

                // Low-power Camera2Interop hints: cap variable preview FPS (e.g. 15-24fps) & disable preview EIS
                runCatching {
                    val extender = Camera2Interop.Extender(previewBuilder)
                    selectLowPowerFpsRange(targetInfo)?.let { fps ->
                        extender.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fps)
                    }
                    extender.setCaptureRequestOption(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                    )
                    extender.setCaptureRequestOption(
                        CaptureRequest.EDGE_MODE,
                        CaptureRequest.EDGE_MODE_FAST
                    )
                    extender.setCaptureRequestOption(
                        CaptureRequest.NOISE_REDUCTION_MODE,
                        CaptureRequest.NOISE_REDUCTION_MODE_FAST
                    )
                }

                val preview = previewBuilder.build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(targetRotation)
                    .setFlashMode(flashMode)
                    .build()

                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)

                // Discover fallback ultra-wide back camera if default back camera reports minZoomRatio >= 0.95
                if (lensFacing == CameraSelector.LENS_FACING_BACK && !useFallbackWide) {
                    val zs = camera.cameraInfo.zoomState.value
                    if (zs != null) {
                        zoomUi.mainMinZoom = zs.minZoomRatio
                        zoomUi.mainMaxZoom = zs.maxZoomRatio
                    }
                    if ((zs?.minZoomRatio ?: 1.0f) >= 0.95f && zoomUi.fallbackWideCameraId == null) {
                        discoverFallbackUltraWide(provider, camera.cameraInfo)?.let { (wideId, wideRatio) ->
                            zoomUi.fallbackWideCameraId = wideId
                            zoomUi.fallbackWideRatio = wideRatio
                        }
                    }
                }

                // Restore desired zoom ratio after lens switch
                val pending = zoomUi.pendingTargetZoomAfterBind
                if (abs(pending - 1.0f) > 0.02f) {
                    val zs = camera.cameraInfo.zoomState.value
                    val clamped = if (zs != null) pending.coerceIn(zs.minZoomRatio, zs.maxZoomRatio) else pending
                    camera.cameraControl.setZoomRatio(clamped)
                    zoomUi.pendingTargetZoomAfterBind = 1.0f
                }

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

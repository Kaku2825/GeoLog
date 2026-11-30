package com.geolog.app.ui.screens

import android.net.Uri
import android.util.Size
import android.view.OrientationEventListener
import android.view.Surface as AndroidSurface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.geolog.app.data.AppTab
import com.geolog.app.ui.components.DynamicFieldInput
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.ui.theme.MonoStyle
import com.geolog.app.viewmodel.GeoLogViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun CaptureScreen(
    vm: GeoLogViewModel,
    hasCameraPermission: Boolean,
    isOnboarding: Boolean,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current

    val projects by vm.projects.collectAsState()
    val activeProjectId by vm.activeProjectId.collectAsState()
    val records by vm.records.collectAsState()
    val activeRecordId by vm.activeRecordId.collectAsState()
    val drawerOpen by vm.drawerOpen.collectAsState()
    val drawerPinned by vm.drawerPinned.collectAsState()
    val showGrid by vm.showGrid.collectAsState()
    val telemetry by vm.telemetry.collectAsState()
    val staffList by vm.staffList.collectAsState()

    val activeProject = projects.find { it.id == activeProjectId }
    val fields = remember(activeProject) { vm.decodeFields(activeProject) }
    val activeRecord = records.find { it.id == activeRecordId } ?: records.firstOrNull()
    val activeValues = remember(activeRecord) { vm.decodeValues(activeRecord) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var showManualGpsDialog by remember { mutableStateOf(false) }

    // Thermal idle guard: sleep camera after 90s without capture/interaction
    var lastActivityTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var cameraSleeping by remember { mutableStateOf(false) }

    // System-camera in-place 90° icon rotation via physical device orientation sensor
    var uiRotationDeg by remember { mutableFloatStateOf(0f) }
    var captureTargetRotation by remember { mutableIntStateOf(AndroidSurface.ROTATION_0) }
    val animatedRot by animateFloatAsState(
        targetValue = uiRotationDeg,
        animationSpec = tween(durationMillis = 220),
        label = "cameraIconRotation"
    )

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

    // Keep ImageCapture EXIF rotation synced with physical hold angle without rebinding
    LaunchedEffect(captureTargetRotation, imageCapture) {
        imageCapture?.targetRotation = captureTargetRotation
    }

    // Auto-sleep camera after 90s idle to prevent overheating in field use
    LaunchedEffect(lastActivityTick, drawerOpen, isOnboarding) {
        cameraSleeping = false
        if (!drawerOpen && !isOnboarding) {
            delay(90_000L)
            cameraSleeping = true
        }
    }

    // Unbind camera when unpinned drawer covers screen or while sleeping to save battery & heat
    val shouldRunCamera = hasCameraPermission && !cameraSleeping && !(drawerOpen && !drawerPinned)

    // Control compass sensor based on active preview state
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

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // LAYER 0: Fixed System-Camera Portrait Layout (Viewfinder + Bottom Control Dock)
        Column(modifier = Modifier.fillMaxSize()) {
            // Viewfinder Region (Edge-to-Edge under status bar)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (shouldRunCamera) {
                    CameraPreviewSurface(
                        lensFacing = lensFacing,
                        targetRotation = captureTargetRotation,
                        onImageCaptureReady = { imageCapture = it }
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
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF101319)))
                }

                // 3x3 Composition Grid
                if (showGrid && shouldRunCamera) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Color.White.copy(alpha = 0.24f)
                        drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                        drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                        drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                        drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                    }
                }

                // Top Overlay Bar — COMPLETELY HIDDEN when drawer is open (Zero overlap!)
                if (!drawerOpen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        // Top-Left Minimal Arrow Trigger ONLY
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xB3111318),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .size(40.dp)
                                .clickable {
                                    lastActivityTick = System.currentTimeMillis()
                                    vm.setDrawerOpen(true)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "展开表单",
                                    tint = Color.White,
                                    modifier = Modifier.graphicsLayer { rotationZ = animatedRot }
                                )
                            }
                        }

                        // Project & Count pill
                        Surface(
                            color = Color(0xB3111318),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = "${activeProject?.name ?: "默认"} · ${records.size}",
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }

                        // Live GPS + Compass pill (tap to manually set/override GPS)
                        Surface(
                            color = Color(0xB3111318),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.clickable {
                                lastActivityTick = System.currentTimeMillis()
                                showManualGpsDialog = true
                            }
                        ) {
                            val az = telemetry.azimuth?.let { " ${it}°" } ?: ""
                            val coordText = if (telemetry.latitude != null && telemetry.longitude != null) {
                                String.format(Locale.US, "%.4f,%.4f%s", telemetry.latitude, telemetry.longitude, az)
                            } else {
                                if (az.isNotEmpty()) "--$az" else "--"
                            }
                            Text(
                                text = coordText,
                                style = MonoStyle.copy(fontSize = 11.sp, color = Color.White),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // PINNED DRAWER: Docks inside viewfinder on the left so bottom shutter dock remains 100% clickable!
                if (drawerOpen && drawerPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .zIndex(10f)
                            .statusBarsPadding()
                            .displayCutoutPadding()
                    ) {
                        CaptureDrawerPanel(
                            vm = vm,
                            fields = fields,
                            records = records,
                            activeRecord = activeRecord,
                            activeValues = activeValues,
                            staffList = staffList,
                            isPinned = true,
                            drawerWidthDp = 282
                        )
                    }
                }
            }

            // Bottom System-Camera Control Dock (Safe-area padded for full-screen gesture bar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GeoColors.DarkBar)
                    .navigationBarsPadding()
            ) {
                // Row 1: Shutter & Camera Controls (In-place 90° rotating icons)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .padding(horizontal = 10.dp)
                ) {
                    // Latest record thumbnail
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer { rotationZ = animatedRot }
                            .clip(RoundedCornerShape(6.dp))
                            .background(GeoColors.DarkSurface)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                            .clickable { vm.setTab(AppTab.RECORDS) }
                    ) {
                        val thumb = records.firstOrNull()?.thumbPath
                        if (thumb != null) {
                            AsyncImage(
                                model = File(thumb),
                                contentDescription = "最新记录",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = records.size.toString(),
                                style = MonoStyle.copy(color = Color.White, fontSize = 12.sp)
                            )
                        }
                    }

                    // Gallery import
                    IconButton(onClick = {
                        lastActivityTick = System.currentTimeMillis()
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(
                            Icons.Default.PhotoLibrary,
                            contentDescription = "相册导入",
                            tint = Color.White,
                            modifier = Modifier.graphicsLayer { rotationZ = animatedRot }
                        )
                    }

                    // Main Vermilion-Ring Shutter Button (1 photo = 1 record)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(3.dp, GeoColors.Accent, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                lastActivityTick = System.currentTimeMillis()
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

                    // Flip camera
                    IconButton(onClick = {
                        lastActivityTick = System.currentTimeMillis()
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                            CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                    }) {
                        Icon(
                            Icons.Default.Cameraswitch,
                            contentDescription = "翻转镜头",
                            tint = Color.White,
                            modifier = Modifier.graphicsLayer { rotationZ = animatedRot }
                        )
                    }

                    // Grid toggle
                    IconButton(onClick = {
                        lastActivityTick = System.currentTimeMillis()
                        vm.toggleGrid()
                    }) {
                        Icon(
                            imageVector = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                            contentDescription = "网格",
                            tint = if (showGrid) Color.White else Color.Gray,
                            modifier = Modifier.graphicsLayer { rotationZ = animatedRot }
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Row 2: 3-Tab Dark Navigation Bar
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(Color(0xFF0B0D11))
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

        // LAYER 1: FLOATING DRAWER (When open & NOT pinned — full-height, zero overlap, 100% interactive with IME)
        if (drawerOpen && !drawerPinned) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(20f)
                    .background(Color(0x88000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { vm.setDrawerOpen(false) }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .imePadding()
                ) {
                    CaptureDrawerPanel(
                        vm = vm,
                        fields = fields,
                        records = records,
                        activeRecord = activeRecord,
                        activeValues = activeValues,
                        staffList = staffList,
                        isPinned = false,
                        drawerWidthDp = 318
                    )
                }
            }
        }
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
                    if (lat != null && lon != null) {
                        vm.telemetryManager.setManualLocation(lat, lon)
                    }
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
private fun CaptureDrawerPanel(
    vm: GeoLogViewModel,
    fields: List<com.geolog.app.data.FieldDefinition>,
    records: List<com.geolog.app.data.RecordEntity>,
    activeRecord: com.geolog.app.data.RecordEntity?,
    activeValues: Map<String, String>,
    staffList: List<String>,
    isPinned: Boolean,
    drawerWidthDp: Int
) {
    val currIdx = if (activeRecord != null) records.indexOfFirst { it.id == activeRecord.id } else -1

    Surface(
        color = GeoColors.Surface,
        border = BorderStroke(1.dp, GeoColors.Border),
        modifier = Modifier
            .width(drawerWidthDp.dp)
            .fillMaxHeight()
            // Consume background clicks cleanly without blocking child input controls
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Drawer Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GeoColors.Canvas)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = { vm.setDrawerOpen(false) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "收起", tint = GeoColors.Ink)
                }

                IconButton(
                    onClick = {
                        if (currIdx in 0 until records.lastIndex) vm.selectRecord(records[currIdx + 1].id)
                    },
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
                    onClick = {
                        if (currIdx > 0) vm.selectRecord(records[currIdx - 1].id)
                    },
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

                IconButton(onClick = { vm.toggleDrawerPin() }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "固定抽屉",
                        tint = if (isPinned) GeoColors.Accent else GeoColors.InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(color = GeoColors.Border)

            // Dynamic Form Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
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
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun DarkNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = rot }
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) Color.White else Color(0xFF8B92A0)
        )
    }
}

@Composable
private fun CameraPreviewSurface(
    lensFacing: Int,
    targetRotation: Int,
    onImageCaptureReady: (ImageCapture) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            // TextureView mode prevents SurfaceView z-fighting and guarantees Compose drawer touch works 100%
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(lensFacing) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                // Limit preview resolution to 720p to minimize ISP heat & battery drain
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
                    .build()

                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                onImageCaptureReady(capture)
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

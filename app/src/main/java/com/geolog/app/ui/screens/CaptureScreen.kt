package com.geolog.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.geolog.app.data.AppTab
import com.geolog.app.ui.components.DynamicFieldInput
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.ui.theme.MonoStyle
import com.geolog.app.viewmodel.GeoLogViewModel
import java.io.File
import java.util.Locale

@Composable
fun CaptureScreen(
    vm: GeoLogViewModel,
    hasCameraPermission: Boolean,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) vm.createRecordFromGalleryUri(uri)
    }

    Row(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Pinned drawer docks on the left and pushes viewfinder
        if (drawerOpen && drawerPinned) {
            CaptureDrawerPanel(
                vm = vm,
                fields = fields,
                records = records,
                activeRecord = activeRecord,
                activeValues = activeValues,
                staffList = staffList,
                isPinned = true
            )
        }

        // Center Viewfinder Area
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (hasCameraPermission) {
                CameraPreviewSurface(
                    lensFacing = lensFacing,
                    onImageCaptureReady = { imageCapture = it }
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0xFF14171D)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("需要相机权限以开启实时取景", color = Color.White, fontSize = 14.sp)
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
            }

            // 3x3 Composition Grid
            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Color.White.copy(alpha = 0.25f)
                    drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                    drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                    drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                    drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                }
            }

            // Floating Drawer (when open and NOT pinned)
            if (drawerOpen && !drawerPinned) {
                Box(modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight()) {
                    CaptureDrawerPanel(
                        vm = vm,
                        fields = fields,
                        records = records,
                        activeRecord = activeRecord,
                        activeValues = activeValues,
                        staffList = staffList,
                        isPinned = false
                    )
                }
            }

            // Top-Left Minimal Arrow Trigger ONLY (No vertical bar!)
            if (!drawerOpen) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xAA111318),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = 14.dp)
                        .size(40.dp)
                        .clickable { vm.setDrawerOpen(true) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "展开表单",
                            tint = Color.White
                        )
                    }
                }
            }

            // Minimal Top HUD Pills (offset right of the 40dp arrow when collapsed)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = if (!drawerOpen) 66.dp else 14.dp,
                        top = 14.dp,
                        end = 14.dp
                    )
            ) {
                // Project & Count pill
                Surface(
                    color = Color(0xAA111318),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = "${activeProject?.name ?: "默认项目"} · ${records.size}",
                        color = Color.White,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                // Live GPS + Compass pill (tap to manually set/override GPS)
                Surface(
                    color = Color(0xAA111318),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.clickable { showManualGpsDialog = true }
                ) {
                    val coordText = if (telemetry.latitude != null && telemetry.longitude != null) {
                        val acc = telemetry.accuracy?.let { " ±${it.toInt()}m" } ?: ""
                        val az = telemetry.azimuth?.let { " · ${it}°" } ?: ""
                        String.format(Locale.US, "%.5f, %.5f%s%s", telemetry.latitude, telemetry.longitude, acc, az)
                    } else {
                        val az = telemetry.azimuth?.let { " · ${it}°" } ?: ""
                        "GPS 定位中...$az"
                    }
                    Text(
                        text = coordText,
                        style = MonoStyle.copy(fontSize = 11.sp, color = Color.White),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Right Vertical Shutter Rail (76dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .width(76.dp)
                .fillMaxHeight()
                .background(GeoColors.DarkBar)
                .padding(vertical = 12.dp)
        ) {
            IconButton(onClick = { vm.toggleGrid() }) {
                Icon(
                    imageVector = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                    contentDescription = "网格",
                    tint = if (showGrid) Color.White else Color.Gray
                )
            }

            IconButton(onClick = {
                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                    CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
            }) {
                Icon(Icons.Default.Cameraswitch, contentDescription = "翻转镜头", tint = Color.White)
            }

            // Main Vermilion Shutter Button (1 photo = 1 record)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .border(3.dp, GeoColors.Accent, CircleShape)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        val capture = imageCapture
                        if (capture == null) {
                            vm.notify("相机尚未就绪")
                            return@clickable
                        }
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

            IconButton(onClick = {
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "相册导入", tint = Color.White)
            }

            // Latest record thumbnail
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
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
        }

        // Far-Right Vertical 3-Tab Navigation Bar (58dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(58.dp)
                .fillMaxHeight()
                .background(Color(0xFF0B0D11))
        ) {
            VerticalNavItem("拍摄", Icons.Default.CameraAlt, selected = true) { }
            Spacer(Modifier.height(18.dp))
            VerticalNavItem("记录", Icons.Default.ListAlt, selected = false) { vm.setTab(AppTab.RECORDS) }
            Spacer(Modifier.height(18.dp))
            VerticalNavItem("配置", Icons.Default.Tune, selected = false) { vm.setTab(AppTab.CONFIG) }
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
                        vm.notify("已应用手动坐标")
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
    isPinned: Boolean
) {
    val currIdx = if (activeRecord != null) records.indexOfFirst { it.id == activeRecord.id } else -1

    Surface(
        color = GeoColors.Surface,
        border = BorderStroke(1.dp, GeoColors.Border),
        modifier = Modifier.width(332.dp).fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Drawer Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GeoColors.Canvas)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = { vm.setDrawerOpen(false) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "收起", tint = GeoColors.Ink)
                }

                // Record pager < PT_001 >
                IconButton(
                    onClick = {
                        if (currIdx in 0 until records.lastIndex) vm.selectRecord(records[currIdx + 1].id)
                    },
                    enabled = currIdx in 0 until records.lastIndex,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上一条", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = activeRecord?.code ?: "暂无记录",
                    style = MonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GeoColors.Ink)
                )
                IconButton(
                    onClick = {
                        if (currIdx > 0) vm.selectRecord(records[currIdx - 1].id)
                    },
                    enabled = currIdx > 0,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下一条", modifier = Modifier.size(18.dp))
                }

                Spacer(Modifier.weight(1f))

                // + Create without photo
                IconButton(onClick = { vm.createRecordWithoutPhoto() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "无图新建", tint = GeoColors.Accent, modifier = Modifier.size(20.dp))
                }

                // Copy previous
                if (activeRecord != null && records.size > 1) {
                    IconButton(onClick = { vm.copyPreviousValuesInto(activeRecord) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "复用上条", tint = GeoColors.InkMuted, modifier = Modifier.size(17.dp))
                    }
                }

                // Pin toggle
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (activeRecord == null) {
                    Text(
                        text = "直接拍照或点击右上角「+」新建记录，亦可直接填写下方字段自动建档。",
                        fontSize = 12.sp,
                        color = GeoColors.InkMuted,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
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
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun VerticalNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) GeoColors.Accent else Color(0xFF8B92A0),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (selected) Color.White else Color(0xFF8B92A0)
        )
    }
}

@Composable
private fun CameraPreviewSurface(
    lensFacing: Int,
    onImageCaptureReady: (ImageCapture) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(lensFacing) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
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

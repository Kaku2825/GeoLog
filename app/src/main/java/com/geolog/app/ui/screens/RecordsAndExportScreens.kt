package com.geolog.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.geolog.app.data.AppTab
import com.geolog.app.data.RecordEntity
import com.geolog.app.ui.components.DynamicFieldInput
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.ui.theme.MonoStyle
import com.geolog.app.util.DataExporter
import com.geolog.app.viewmodel.GeoLogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PortraitBottomNav(activeTab: AppTab, onSelect: (AppTab) -> Unit) {
    NavigationBar(containerColor = GeoColors.Surface, tonalElevation = 0.dp) {
        NavigationBarItem(
            selected = activeTab == AppTab.CAPTURE,
            onClick = { onSelect(AppTab.CAPTURE) },
            icon = { Icon(Icons.Default.CameraAlt, contentDescription = "拍摄") },
            label = { Text("拍摄", fontSize = 11.sp) },
            colors = navColors()
        )
        NavigationBarItem(
            selected = activeTab == AppTab.RECORDS || activeTab == AppTab.EXPORT,
            onClick = { onSelect(AppTab.RECORDS) },
            icon = { Icon(Icons.Default.ListAlt, contentDescription = "记录") },
            label = { Text("记录", fontSize = 11.sp) },
            colors = navColors()
        )
        NavigationBarItem(
            selected = activeTab == AppTab.CONFIG,
            onClick = { onSelect(AppTab.CONFIG) },
            icon = { Icon(Icons.Default.Tune, contentDescription = "配置") },
            label = { Text("配置", fontSize = 11.sp) },
            colors = navColors()
        )
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = GeoColors.Accent,
    selectedTextColor = GeoColors.Accent,
    indicatorColor = GeoColors.AccentSoft,
    unselectedIconColor = GeoColors.InkMuted,
    unselectedTextColor = GeoColors.InkMuted
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(vm: GeoLogViewModel) {
    val projects by vm.projects.collectAsState()
    val activeProjectId by vm.activeProjectId.collectAsState()
    val records by vm.records.collectAsState()
    val staffList by vm.staffList.collectAsState()

    val activeProject = projects.find { it.id == activeProjectId }
    val fields = remember(activeProject) { vm.decodeFields(activeProject) }
    var editingRecordId by remember { mutableStateOf<String?>(null) }
    val editingRecord = records.find { it.id == editingRecordId }

    val attachPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val rec = editingRecord
        if (uri != null && rec != null) vm.attachPhotoToRecord(rec, uri)
    }

    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }

    Scaffold(
        containerColor = GeoColors.Canvas,
        topBar = {
            Column(modifier = Modifier.background(GeoColors.Surface)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeProject?.name ?: "记录",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = GeoColors.Ink
                        )
                        Text(
                            text = "${records.size} 条记录",
                            style = MonoStyle.copy(fontSize = 11.sp, color = GeoColors.InkMuted)
                        )
                    }
                    OutlinedButton(
                        onClick = { vm.createRecordWithoutPhoto() },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, GeoColors.Border)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = GeoColors.Ink)
                        Spacer(Modifier.width(4.dp))
                        Text("新建", fontSize = 12.sp, color = GeoColors.Ink)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { vm.setTab(AppTab.EXPORT) },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("导出", fontSize = 12.sp)
                    }
                }
                HorizontalDivider(color = GeoColors.Border)
            }
        },
        bottomBar = { PortraitBottomNav(AppTab.RECORDS) { vm.setTab(it) } }
    ) { padding ->
        if (records.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无记录，去拍摄或点击右上角「新建」", color = GeoColors.InkMuted, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(records, key = { it.id }) { rec ->
                    val vals = remember(rec.valuesJson) { vm.decodeValues(rec) }
                    val summary = fields.filter { it.showOnCard }
                        .mapNotNull { f -> vals[f.id]?.takeIf { it.isNotBlank() }?.let { "${f.label}: $it" } }
                        .take(2)
                        .joinToString(" · ")

                    Surface(
                        color = GeoColors.Surface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GeoColors.Border),
                        modifier = Modifier.fillMaxWidth().clickable { editingRecordId = rec.id }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GeoColors.Canvas)
                            ) {
                                if (rec.thumbPath != null) {
                                    AsyncImage(
                                        model = File(rec.thumbPath),
                                        contentDescription = rec.code,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = GeoColors.InkMuted)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(rec.code, style = MonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        timeFmt.format(Date(rec.createdAt)),
                                        style = MonoStyle.copy(fontSize = 11.sp, color = GeoColors.InkMuted)
                                    )
                                }
                                if (rec.latitude != null && rec.longitude != null) {
                                    Text(
                                        String.format(Locale.US, "%.5f, %.5f", rec.latitude, rec.longitude),
                                        style = MonoStyle.copy(fontSize = 11.sp, color = GeoColors.InkMuted)
                                    )
                                }
                                if (summary.isNotBlank()) {
                                    Text(
                                        summary,
                                        fontSize = 12.sp,
                                        color = GeoColors.Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingRecord != null) {
        val vals = remember(editingRecord.valuesJson) { vm.decodeValues(editingRecord) }
        ModalBottomSheet(
            onDismissRequest = { editingRecordId = null },
            containerColor = GeoColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(editingRecord.code, style = MonoStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold))
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        attachPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(if (editingRecord.photoPath == null) "关联照片" else "更换照片", color = GeoColors.Accent)
                    }
                    IconButton(onClick = {
                        vm.deleteRecord(editingRecord)
                        editingRecordId = null
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = GeoColors.InkMuted)
                    }
                }
                if (editingRecord.photoPath != null) {
                    AsyncImage(
                        model = File(editingRecord.photoPath),
                        contentDescription = editingRecord.code,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                }
                fields.forEach { field ->
                    DynamicFieldInput(
                        field = field,
                        value = vals[field.id] ?: "",
                        staffList = staffList,
                        onValueChange = { vm.updateRecordField(editingRecord, field.id, it) }
                    )
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
fun ExportScreen(vm: GeoLogViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val projects by vm.projects.collectAsState()
    val activeProjectId by vm.activeProjectId.collectAsState()
    val records by vm.records.collectAsState()

    val activeProject = projects.find { it.id == activeProjectId }
    val fields = remember(activeProject) { vm.decodeFields(activeProject) }

    var zipCsv by remember { mutableStateOf(true) }
    var zipJson by remember { mutableStateOf(true) }
    var zipGeoJson by remember { mutableStateOf(true) }
    var zipKml by remember { mutableStateOf(false) }
    var zipPhotos by remember { mutableStateOf(true) }

    fun exportSingle(ext: String, mime: String, builder: (List<RecordEntity>) -> String) {
        val proj = activeProject ?: return
        scope.launch {
            val asc = vm.getRecordsAscForExport(proj.id)
            if (asc.isEmpty()) {
                vm.notify("当前项目暂无可导出记录")
                return@launch
            }
            val file = withContext(Dispatchers.IO) {
                DataExporter.writeSingleFile(context, proj.name, ext, builder(asc))
            }
            DataExporter.shareFile(context, file, mime)
        }
    }

    Scaffold(
        containerColor = GeoColors.Canvas,
        topBar = {
            Column(modifier = Modifier.background(GeoColors.Surface)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = { vm.setTab(AppTab.RECORDS) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                    Text("数据导出 · ${activeProject?.name ?: ""}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = GeoColors.Border)
            }
        },
        bottomBar = { PortraitBottomNav(AppTab.EXPORT) { vm.setTab(it) } }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            Text("单文件极速导出 (${records.size} 条)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GeoColors.InkMuted)
            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportSingle("csv", "text/csv") { DataExporter.buildCsv(fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("CSV (Excel)", fontSize = 12.sp, color = GeoColors.Ink) }

                        OutlinedButton(
                            onClick = { exportSingle("json", "application/json") { DataExporter.buildJson(activeProject!!, fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("JSON 结构", fontSize = 12.sp, color = GeoColors.Ink) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportSingle("geojson", "application/geo+json") { DataExporter.buildGeoJson(fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("GeoJSON (QGIS)", fontSize = 12.sp, color = GeoColors.Ink) }

                        OutlinedButton(
                            onClick = { exportSingle("kml", "application/vnd.google-earth.kml+xml") { DataExporter.buildKml(activeProject!!, fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("KML (奥维/GE)", fontSize = 12.sp, color = GeoColors.Ink) }
                    }
                }
            }

            Text("自定义组合打包 (.ZIP)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GeoColors.InkMuted)
            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    ZipOptionRow("CSV 表格 (UTF-8 BOM)", zipCsv) { zipCsv = it }
                    ZipOptionRow("JSON 元数据与记录", zipJson) { zipJson = it }
                    ZipOptionRow("GeoJSON 点位图层 (EPSG:4326)", zipGeoJson) { zipGeoJson = it }
                    ZipOptionRow("KML 地理标记", zipKml) { zipKml = it }
                    ZipOptionRow("photos/ 现场照片原图", zipPhotos) { zipPhotos = it }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val proj = activeProject ?: return@Button
                            scope.launch {
                                val asc = vm.getRecordsAscForExport(proj.id)
                                if (asc.isEmpty()) {
                                    vm.notify("当前项目暂无可导出记录")
                                    return@launch
                                }
                                val zip = withContext(Dispatchers.IO) {
                                    DataExporter.writeZipBundle(
                                        context, proj, fields, asc,
                                        zipCsv, zipJson, zipGeoJson, zipKml, zipPhotos
                                    )
                                }
                                DataExporter.shareFile(context, zip, "application/zip")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent)
                    ) {
                        Text("打包并分享 ZIP 数据包")
                    }
                }
            }

            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("QGIS 快速导入提示", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("1. 解压 ZIP 后，直接将 survey_data.geojson 拖入 QGIS 画布（坐标系 WGS84 / EPSG:4326）。", fontSize = 12.sp, color = GeoColors.InkMuted)
                    Text("2. 双击图层 → 属性表单 → 选择 photo_path 字段 → 控件类型设为「附件 (Attachment)」。", fontSize = 12.sp, color = GeoColors.InkMuted)
                    Text("3. 勾选「相对路径」与「集成文档查看器」，即可在 QGIS 中点选点位直接看图。", fontSize = 12.sp, color = GeoColors.InkMuted)
                }
            }
        }
    }
}

@Composable
private fun ZipOptionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = GeoColors.Accent)
        )
        Text(label, fontSize = 13.sp, color = GeoColors.Ink)
    }
}

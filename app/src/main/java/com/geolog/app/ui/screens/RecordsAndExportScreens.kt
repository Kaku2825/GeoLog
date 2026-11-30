package com.geolog.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.geolog.app.data.AppTab
import com.geolog.app.data.FieldDefinition
import com.geolog.app.data.FieldType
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

// Unified 54dp height matching CaptureScreen; icon-only on Records / Export / Config tabs
@Composable
fun PortraitBottomNav(activeTab: AppTab, onSelect: (AppTab) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GeoColors.Surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = GeoColors.Border)
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            LightIconNavItem(
                icon = Icons.Default.CameraAlt,
                contentDescription = "拍摄",
                selected = activeTab == AppTab.CAPTURE
            ) { onSelect(AppTab.CAPTURE) }

            LightIconNavItem(
                icon = Icons.Default.ListAlt,
                contentDescription = "记录",
                selected = activeTab == AppTab.RECORDS || activeTab == AppTab.EXPORT
            ) { onSelect(AppTab.RECORDS) }

            LightIconNavItem(
                icon = Icons.Default.Tune,
                contentDescription = "配置",
                selected = activeTab == AppTab.CONFIG
            ) { onSelect(AppTab.CONFIG) }
        }
    }
}

@Composable
private fun LightIconNavItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) GeoColors.AccentSoft else GeoColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) GeoColors.Accent else GeoColors.InkMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchEditSheet by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    val selectedRecords = remember(records, selectedIds) {
        records.filter { it.id in selectedIds }
    }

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
            Column(modifier = Modifier.background(GeoColors.Surface).statusBarsPadding()) {
                if (selectionMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        IconButton(onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "退出多选", tint = GeoColors.Ink)
                        }
                        Text(
                            text = "已选 ${selectedIds.size} / ${records.size}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GeoColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        val allSelected = records.isNotEmpty() && selectedIds.size == records.size
                        TextButton(onClick = {
                            selectedIds = if (allSelected) emptySet() else records.map { it.id }.toSet()
                        }) {
                            Text(if (allSelected) "取消全选" else "全选", color = GeoColors.Accent, fontSize = 13.sp)
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeProject?.name ?: "记录",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = GeoColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${records.size} 条",
                                style = MonoStyle.copy(fontSize = 11.sp, color = GeoColors.InkMuted)
                            )
                        }
                        if (records.isNotEmpty()) {
                            IconButton(onClick = {
                                selectionMode = true
                                selectedIds = emptySet()
                            }) {
                                Icon(Icons.Default.Checklist, contentDescription = "批量选择", tint = GeoColors.Ink)
                            }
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
                }
                HorizontalDivider(color = GeoColors.Border)
            }
        },
        bottomBar = {
            Column {
                if (selectionMode) {
                    Surface(
                        color = GeoColors.Surface,
                        border = BorderStroke(1.dp, GeoColors.Border)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Button(
                                enabled = selectedRecords.isNotEmpty(),
                                onClick = { showBatchEditSheet = true },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("批量编辑 (${selectedRecords.size})", fontSize = 13.sp)
                            }
                            OutlinedButton(
                                enabled = selectedRecords.isNotEmpty(),
                                onClick = { showBatchDeleteConfirm = true },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, GeoColors.Border)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "批量删除", tint = GeoColors.Accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("删除", fontSize = 13.sp, color = GeoColors.Accent)
                            }
                        }
                    }
                }
                PortraitBottomNav(AppTab.RECORDS) { vm.setTab(it) }
            }
        }
    ) { padding ->
        if (records.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无记录", color = GeoColors.InkMuted, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(records, key = { it.id }) { rec ->
                    val isSelected = rec.id in selectedIds
                    val vals = remember(rec.valuesJson) { vm.decodeValues(rec) }
                    val summary = fields.filter { it.showOnCard }
                        .mapNotNull { f -> vals[f.id]?.takeIf { it.isNotBlank() }?.let { "${f.label}: $it" } }
                        .take(2)
                        .joinToString(" · ")

                    Surface(
                        color = if (isSelected) GeoColors.AccentSoft else GeoColors.Surface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) GeoColors.Accent else GeoColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = if (isSelected) selectedIds - rec.id else selectedIds + rec.id
                                    } else {
                                        editingRecordId = rec.id
                                    }
                                },
                                onLongClick = {
                                    if (!selectionMode) selectionMode = true
                                    selectedIds = selectedIds + rec.id
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            if (selectionMode) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + rec.id else selectedIds - rec.id
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = GeoColors.Accent)
                                )
                            }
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
                    .imePadding()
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
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showBatchEditSheet && selectedRecords.isNotEmpty()) {
        BatchEditSheet(
            selectedCount = selectedRecords.size,
            fields = fields,
            staffList = staffList,
            onDismiss = { showBatchEditSheet = false },
            onApply = { updates ->
                vm.batchUpdateRecords(selectedRecords, updates)
                showBatchEditSheet = false
                selectionMode = false
                selectedIds = emptySet()
            }
        )
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("批量删除记录", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("确定删除已选中的 ${selectedRecords.size} 条记录及其照片吗？此操作不可撤销。", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    vm.batchDeleteRecords(selectedRecords)
                    showBatchDeleteConfirm = false
                    selectionMode = false
                    selectedIds = emptySet()
                }) { Text("删除", color = GeoColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchEditSheet(
    selectedCount: Int,
    fields: List<FieldDefinition>,
    staffList: List<String>,
    onDismiss: () -> Unit,
    onApply: (Map<String, String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editableFields = remember(fields) { fields.filter { it.type != FieldType.AUTO_NUMBER } }
    val pendingUpdates = remember { mutableStateMapOf<String, String>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GeoColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "批量编辑 ($selectedCount 条)",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoColors.Ink
                    )
                    Text(
                        text = "仅覆写已修改字段，未改动字段保持各记录原值",
                        fontSize = 11.sp,
                        color = GeoColors.InkMuted
                    )
                }
                Button(
                    enabled = pendingUpdates.isNotEmpty(),
                    onClick = { onApply(pendingUpdates.toMap()) },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent)
                ) {
                    Text("应用 (${pendingUpdates.size})", fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = GeoColors.Border)
            Spacer(Modifier.height(6.dp))

            editableFields.forEach { field ->
                val isModified = pendingUpdates.containsKey(field.id)
                Surface(
                    color = if (isModified) GeoColors.AccentSoft.copy(alpha = 0.55f) else GeoColors.Surface,
                    shape = RoundedCornerShape(8.dp),
                    border = if (isModified) BorderStroke(1.dp, GeoColors.Accent.copy(alpha = 0.45f)) else null,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        if (isModified) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("● 将覆写此字段", fontSize = 10.sp, color = GeoColors.Accent, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = "撤销",
                                    fontSize = 11.sp,
                                    color = GeoColors.InkMuted,
                                    modifier = Modifier.clickable { pendingUpdates.remove(field.id) }
                                )
                            }
                        }
                        DynamicFieldInput(
                            field = field,
                            value = pendingUpdates[field.id] ?: "",
                            staffList = staffList,
                            onValueChange = { newVal -> pendingUpdates[field.id] = newVal }
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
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
            Column(modifier = Modifier.background(GeoColors.Surface).statusBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = { vm.setTab(AppTab.RECORDS) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                    Text("导出", fontSize = 17.sp, fontWeight = FontWeight.Bold)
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
            Text("单文件 (${records.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GeoColors.InkMuted)
            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportSingle("csv", "text/csv") { DataExporter.buildCsv(fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("CSV", fontSize = 12.sp, color = GeoColors.Ink) }

                        OutlinedButton(
                            onClick = { exportSingle("json", "application/json") { DataExporter.buildJson(activeProject!!, fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("JSON", fontSize = 12.sp, color = GeoColors.Ink) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportSingle("geojson", "application/geo+json") { DataExporter.buildGeoJson(fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("GeoJSON", fontSize = 12.sp, color = GeoColors.Ink) }

                        OutlinedButton(
                            onClick = { exportSingle("kml", "application/vnd.google-earth.kml+xml") { DataExporter.buildKml(activeProject!!, fields, it) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("KML", fontSize = 12.sp, color = GeoColors.Ink) }
                    }
                }
            }

            Text("ZIP 打包", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GeoColors.InkMuted)
            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    ZipOptionRow("CSV", zipCsv) { zipCsv = it }
                    ZipOptionRow("JSON", zipJson) { zipJson = it }
                    ZipOptionRow("GeoJSON", zipGeoJson) { zipGeoJson = it }
                    ZipOptionRow("KML", zipKml) { zipKml = it }
                    ZipOptionRow("照片原图", zipPhotos) { zipPhotos = it }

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
                        Text("导出 ZIP")
                    }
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

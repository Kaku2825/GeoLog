package com.geolog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geolog.app.data.AppTab
import com.geolog.app.data.FieldDefinition
import com.geolog.app.data.FieldType
import com.geolog.app.data.PhotoQuality
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.viewmodel.GeoLogViewModel
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfigScreen(vm: GeoLogViewModel) {
    val projects by vm.projects.collectAsState()
    val activeProjectId by vm.activeProjectId.collectAsState()
    val photoQuality by vm.photoQuality.collectAsState()
    val staffList by vm.staffList.collectAsState()
    val activeStaff by vm.activeStaff.collectAsState()

    val activeProject = projects.find { it.id == activeProjectId }
    val fields = remember(activeProject) { vm.decodeFields(activeProject) }

    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showAddFieldDialog by remember { mutableStateOf(false) }
    var newStaffText by remember { mutableStateOf("") }

    Scaffold(
        containerColor = GeoColors.Canvas,
        topBar = {
            Column(modifier = Modifier.background(GeoColors.Surface)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text("项目与表单配置", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showNewProjectDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = GeoColors.Accent)
                        Text("新建项目", color = GeoColors.Accent, fontSize = 13.sp)
                    }
                }
                HorizontalDivider(color = GeoColors.Border)
            }
        },
        bottomBar = { PortraitBottomNav(AppTab.CONFIG) { vm.setTab(it) } }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            // 1. Project Switcher
            SectionTitle("当前项目")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                projects.forEach { proj ->
                    val selected = proj.id == activeProjectId
                    FilterChip(
                        selected = selected,
                        onClick = { vm.selectProject(proj.id) },
                        label = { Text(proj.name, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GeoColors.Ink,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // 2. Custom Multidimensional-Table Fields
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                SectionTitle("自定义表单字段 (${fields.size})")
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showAddFieldDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = GeoColors.Accent)
                    Text("添加字段", color = GeoColors.Accent, fontSize = 12.sp)
                }
            }
            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column {
                    if (fields.isEmpty()) {
                        Text("暂无自定义字段，点击右上角「添加字段」", fontSize = 12.sp, color = GeoColors.InkMuted, modifier = Modifier.padding(14.dp))
                    } else {
                        fields.forEachIndexed { idx, f ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(f.label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        Text(f.type.label, fontSize = 11.sp, color = GeoColors.InkMuted)
                                        if (f.liveDefault) {
                                            Text("● 实况", fontSize = 10.sp, color = GeoColors.Accent)
                                        }
                                    }
                                    Text("导出列名: ${f.key}", fontSize = 11.sp, color = GeoColors.InkMuted)
                                }
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val proj = activeProject ?: return@IconButton
                                        val list = fields.toMutableList()
                                        val item = list.removeAt(idx)
                                        list.add(idx - 1, item)
                                        vm.updateProjectFields(proj, list)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = "上移", modifier = Modifier.size(16.dp)) }

                                IconButton(
                                    enabled = idx < fields.lastIndex,
                                    onClick = {
                                        val proj = activeProject ?: return@IconButton
                                        val list = fields.toMutableList()
                                        val item = list.removeAt(idx)
                                        list.add(idx + 1, item)
                                        vm.updateProjectFields(proj, list)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = "下移", modifier = Modifier.size(16.dp)) }

                                IconButton(
                                    onClick = {
                                        val proj = activeProject ?: return@IconButton
                                        vm.updateProjectFields(proj, fields.filterNot { it.id == f.id })
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) { Icon(Icons.Default.Delete, contentDescription = "删除", tint = GeoColors.InkMuted, modifier = Modifier.size(16.dp)) }
                            }
                            if (idx < fields.lastIndex) HorizontalDivider(color = GeoColors.Border)
                        }
                    }
                }
            }

            // 3. Recorder / Staff Settings
            SectionTitle("人员名单与当前记录人（用于「人员」实况默认）")
            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        staffList.forEach { person ->
                            FilterChip(
                                selected = person == activeStaff,
                                onClick = { vm.setActiveStaff(person) },
                                label = { Text(person, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GeoColors.Accent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newStaffText,
                            onValueChange = { newStaffText = it },
                            placeholder = { Text("添加人员姓名", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                vm.addStaff(newStaffText)
                                newStaffText = ""
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Ink)
                        ) { Text("添加", fontSize = 12.sp) }
                    }
                }
            }

            // 4. Photo Compression Preset
            SectionTitle("照片压缩画质（平衡清晰度与存储空间）")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoQuality.entries.forEach { q ->
                    FilterChip(
                        selected = q == photoQuality,
                        onClick = { vm.setPhotoQuality(q) },
                        label = { Text(q.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GeoColors.Ink,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Delete Current Project
            if (projects.size > 1 && activeProject != null) {
                TextButton(onClick = { vm.deleteProject(activeProject) }) {
                    Text("删除当前项目「${activeProject.name}」", color = GeoColors.Accent, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showNewProjectDialog) {
        var name by remember { mutableStateOf("") }
        var templateIdx by remember { mutableIntStateOf(0) }
        val templates = listOf("通用现场拍摄", "设施与环境巡检", "自然与生态观测", "空白自定义")
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = { Text("新建项目", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("项目名称") },
                        singleLine = true
                    )
                    Text("选择初始表单模板：", fontSize = 12.sp, color = GeoColors.InkMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        templates.forEachIndexed { i, t ->
                            FilterChip(
                                selected = templateIdx == i,
                                onClick = { templateIdx = i },
                                label = { Text(t, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createProject(name, templateIdx)
                    showNewProjectDialog = false
                }) { Text("创建", color = GeoColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) { Text("取消") }
            }
        )
    }

    if (showAddFieldDialog && activeProject != null) {
        var label by remember { mutableStateOf("") }
        var key by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(FieldType.TEXT) }
        var liveDefault by remember { mutableStateOf(false) }
        var optionsText by remember { mutableStateOf("选项A, 选项B, 选项C") }
        var unitText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddFieldDialog = false },
            title = { Text("添加自定义字段", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("字段名称") }, singleLine = true)
                    OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("导出列名 Key (可选)") }, singleLine = true)

                    Text("字段类型 (15类通用多维表)", fontSize = 12.sp, color = GeoColors.InkMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FieldType.entries.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = {
                                    selectedType = t
                                    liveDefault = t.supportsLiveDefault
                                },
                                label = { Text(t.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (selectedType.supportsLiveDefault) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("默认值设为「● 实况记录」", fontSize = 13.sp)
                            Switch(
                                checked = liveDefault,
                                onCheckedChange = { liveDefault = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = GeoColors.Accent)
                            )
                        }
                    }

                    if (selectedType == FieldType.SINGLE_SELECT || selectedType == FieldType.MULTI_SELECT) {
                        OutlinedTextField(
                            value = optionsText,
                            onValueChange = { optionsText = it },
                            label = { Text("选项列表（逗号分隔）") }
                        )
                    }

                    if (selectedType == FieldType.NUMBER) {
                        OutlinedTextField(
                            value = unitText,
                            onValueChange = { unitText = it },
                            label = { Text("单位（如 m / ㎡ / 个）") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleanLabel = label.trim().ifBlank { selectedType.label }
                    val cleanKey = key.trim().ifBlank { "field_${System.currentTimeMillis() % 10000}" }
                    val opts = optionsText.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }
                    val newField = FieldDefinition(
                        id = "f_${UUID.randomUUID().toString().take(6)}",
                        key = cleanKey,
                        label = cleanLabel,
                        type = selectedType,
                        liveDefault = selectedType.supportsLiveDefault && liveDefault,
                        unit = unitText.trim(),
                        options = opts
                    )
                    vm.updateProjectFields(activeProject, fields + newField)
                    showAddFieldDialog = false
                }) { Text("添加", color = GeoColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAddFieldDialog = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GeoColors.InkMuted)
}

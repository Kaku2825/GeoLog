package com.geolog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geolog.app.data.AppTab
import com.geolog.app.data.DefaultMode
import com.geolog.app.data.FieldDefinition
import com.geolog.app.data.FieldType
import com.geolog.app.data.PhotoQuality
import com.geolog.app.data.SavedTemplate
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.ui.theme.MonoStyle
import com.geolog.app.viewmodel.GeoLogViewModel
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(vm: GeoLogViewModel) {
    val projects by vm.projects.collectAsState()
    val activeProjectId by vm.activeProjectId.collectAsState()
    val photoQuality by vm.photoQuality.collectAsState()
    val staffList by vm.staffList.collectAsState()
    val activeStaff by vm.activeStaff.collectAsState()
    val savedTemplates by vm.savedTemplates.collectAsState()

    val activeProject = projects.find { it.id == activeProjectId }
    val fields = remember(activeProject) { vm.decodeFields(activeProject) }

    var showNewProjectSheet by remember { mutableStateOf(false) }
    var showSaveTemplateSheet by remember { mutableStateOf(false) }
    var showFieldEditor by remember { mutableStateOf(false) }
    var editingField by remember { mutableStateOf<FieldDefinition?>(null) }
    var newStaffText by remember { mutableStateOf("") }

    // Click already-selected project chip (select then click again) to rename inline
    var renamingProjectId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    val renameFocusRequester = remember { FocusRequester() }

    LaunchedEffect(renamingProjectId) {
        if (renamingProjectId != null) {
            try {
                renameFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    Scaffold(
        containerColor = GeoColors.Canvas,
        topBar = {
            Column(modifier = Modifier.background(GeoColors.Surface).statusBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("配置", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { vm.openOnboarding() }) {
                        Text("功能指引", color = GeoColors.InkMuted, fontSize = 13.sp)
                    }
                    TextButton(onClick = { showNewProjectSheet = true }) {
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
            // 1. Project Switcher (Select then click again to rename inline)
            SectionTitle("项目（再次点击当前项目可改名）")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                projects.forEach { proj ->
                    val selected = proj.id == activeProjectId
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) {
                                renamingProjectId = proj.id
                                renameDraft = proj.name
                            } else {
                                renamingProjectId = null
                                vm.selectProject(proj.id)
                            }
                        },
                        label = { Text(proj.name, fontSize = 12.sp) },
                        trailingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "编辑名称",
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GeoColors.Ink,
                            selectedLabelColor = Color.White,
                            selectedTrailingIconColor = Color.White.copy(alpha = 0.85f)
                        )
                    )
                }
            }

            if (renamingProjectId != null && activeProject != null && renamingProjectId == activeProject.id) {
                Surface(
                    color = GeoColors.Surface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GeoColors.Ink)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = renameDraft,
                            onValueChange = { renameDraft = it },
                            label = { Text("修改项目名称", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            colors = configInputColors(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    vm.renameProject(activeProject, renameDraft)
                                    renamingProjectId = null
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(renameFocusRequester)
                        )
                        IconButton(onClick = {
                            vm.renameProject(activeProject, renameDraft)
                            renamingProjectId = null
                        }) {
                            Icon(Icons.Default.Check, contentDescription = "保存名称", tint = GeoColors.Accent)
                        }
                        IconButton(onClick = { renamingProjectId = null }) {
                            Icon(Icons.Default.Close, contentDescription = "取消", tint = GeoColors.InkMuted)
                        }
                    }
                }
            }

            // 2. Airtable-style Editable Field List
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                SectionTitle("表单字段 (${fields.size})")
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    editingField = null
                    showFieldEditor = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = GeoColors.Accent)
                    Text("添加字段", color = GeoColors.Accent, fontSize = 12.sp)
                }
            }
            Surface(color = GeoColors.Surface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, GeoColors.Border)) {
                Column {
                    if (fields.isEmpty()) {
                        Text("暂无字段", fontSize = 12.sp, color = GeoColors.InkMuted, modifier = Modifier.padding(14.dp))
                    } else {
                        fields.forEachIndexed { idx, f ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingField = f
                                        showFieldEditor = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(f.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GeoColors.Ink)
                                        if (f.required) {
                                            Text("*", fontSize = 12.sp, color = GeoColors.Accent, fontWeight = FontWeight.Bold)
                                        }
                                        if (f.isLiveEnabled()) {
                                            Text("●", fontSize = 8.sp, color = GeoColors.Accent)
                                        }
                                    }
                                    val defaultTag = when (f.resolvedDefaultMode()) {
                                        DefaultMode.LIVE -> " · 实况"
                                        DefaultMode.CUSTOM -> if (f.defaultValue.isNotBlank()) " · 默认:${f.defaultValue}" else ""
                                        DefaultMode.NONE -> ""
                                    }
                                    Text(
                                        text = "${f.key}$defaultTag",
                                        style = MonoStyle.copy(fontSize = 11.sp, color = GeoColors.InkMuted)
                                    )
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

                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "编辑",
                                    tint = GeoColors.InkMuted,
                                    modifier = Modifier.padding(start = 6.dp).size(16.dp)
                                )
                            }
                            if (idx < fields.lastIndex) HorizontalDivider(color = GeoColors.Border)
                        }
                    }
                }
            }

            // 3. Staff Settings
            SectionTitle("人员")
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
                            placeholder = { Text("添加人员", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            colors = configInputColors(),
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

            // 4. Photo Quality
            SectionTitle("画质")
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

            // 5. Bottom Project Actions (Underlined text links, consistent styling)
            if (activeProject != null) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(onClick = { showSaveTemplateSheet = true }) {
                        Text(
                            text = "将当前项目「${activeProject.name}」保存到模板",
                            color = GeoColors.Ink,
                            fontSize = 12.sp,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                    if (projects.size > 1) {
                        TextButton(onClick = { vm.deleteProject(activeProject) }) {
                            Text(
                                text = "删除当前项目「${activeProject.name}」",
                                color = GeoColors.Accent,
                                fontSize = 12.sp,
                                textDecoration = TextDecoration.Underline
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    // Unified ModalBottomSheet: Save Project as Template (matches FieldEditorSheet & BatchEditSheet style)
    if (showSaveTemplateSheet && activeProject != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var templateName by remember(activeProject) { mutableStateOf("${activeProject.name} 模板") }

        ModalBottomSheet(
            onDismissRequest = { showSaveTemplateSheet = false },
            sheetState = sheetState,
            containerColor = GeoColors.Surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("保存为模板", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GeoColors.Ink)
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            vm.saveProjectAsTemplate(activeProject, templateName)
                            showSaveTemplateSheet = false
                        },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent)
                    ) { Text("保存", fontSize = 13.sp) }
                }
                HorizontalDivider(color = GeoColors.Border)
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it },
                    label = { Text("模板名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    colors = configInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "将保存当前项目的 ${fields.size} 个字段配置与默认值规则。",
                    fontSize = 12.sp,
                    color = GeoColors.InkMuted
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Unified ModalBottomSheet: New Project (matches FieldEditorSheet & BatchEditSheet style)
    if (showNewProjectSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var name by remember { mutableStateOf("") }
        var builtinIdx by remember { mutableIntStateOf(0) }
        var selectedCustomTemplate by remember { mutableStateOf<SavedTemplate?>(null) }
        val builtinTemplates = listOf("通用现场拍摄", "设施与环境巡检", "自然与生态观测", "空白自定义")

        ModalBottomSheet(
            onDismissRequest = { showNewProjectSheet = false },
            sheetState = sheetState,
            containerColor = GeoColors.Surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("新建项目", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GeoColors.Ink)
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            val custom = selectedCustomTemplate
                            if (custom != null) {
                                vm.createProjectFromSavedTemplate(name, custom)
                            } else {
                                vm.createProject(name, builtinIdx)
                            }
                            showNewProjectSheet = false
                        },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent)
                    ) { Text("创建", fontSize = 13.sp) }
                }

                HorizontalDivider(color = GeoColors.Border)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("项目名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    colors = configInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                SectionTitle("内置模板")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    builtinTemplates.forEachIndexed { i, t ->
                        val selected = selectedCustomTemplate == null && builtinIdx == i
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedCustomTemplate = null
                                builtinIdx = i
                            },
                            label = { Text(t, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GeoColors.Ink,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (savedTemplates.isNotEmpty()) {
                    SectionTitle("已保存模板")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        savedTemplates.forEach { tpl ->
                            val isChosen = selectedCustomTemplate?.id == tpl.id
                            FilterChip(
                                selected = isChosen,
                                onClick = { selectedCustomTemplate = tpl },
                                label = { Text(tpl.name, fontSize = 12.sp) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "删除模板",
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable {
                                                if (isChosen) selectedCustomTemplate = null
                                                vm.deleteSavedTemplate(tpl.id)
                                            }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GeoColors.Ink,
                                    selectedLabelColor = Color.White,
                                    selectedTrailingIconColor = Color.White.copy(alpha = 0.85f)
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
        }
    }

    if (showFieldEditor && activeProject != null) {
        FieldEditorSheet(
            initialField = editingField,
            staffList = staffList,
            onDismiss = { showFieldEditor = false },
            onSave = { savedField ->
                val updated = if (editingField == null) {
                    fields + savedField
                } else {
                    fields.map { if (it.id == savedField.id) savedField else it }
                }
                vm.updateProjectFields(activeProject, updated)
                showFieldEditor = false
            },
            onDelete = if (editingField != null) {
                {
                    val targetId = editingField!!.id
                    vm.updateProjectFields(activeProject, fields.filterNot { it.id == targetId })
                    showFieldEditor = false
                }
            } else null
        )
    }
}

@Composable
private fun configInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GeoColors.Ink,
    unfocusedBorderColor = GeoColors.Border,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FieldEditorSheet(
    initialField: FieldDefinition?,
    staffList: List<String>,
    onDismiss: () -> Unit,
    onSave: (FieldDefinition) -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var label by remember(initialField) { mutableStateOf(initialField?.label ?: "") }
    var key by remember(initialField) { mutableStateOf(initialField?.key ?: "") }
    var selectedType by remember(initialField) { mutableStateOf(initialField?.type ?: FieldType.TEXT) }
    var defaultMode by remember(initialField) {
        mutableStateOf(initialField?.resolvedDefaultMode() ?: DefaultMode.NONE)
    }
    var customDefault by remember(initialField) { mutableStateOf(initialField?.defaultValue ?: "") }
    var unitText by remember(initialField) { mutableStateOf(initialField?.unit ?: "") }
    var stepText by remember(initialField) { mutableStateOf((initialField?.step ?: 1.0).toString()) }
    var precision by remember(initialField) { mutableIntStateOf(initialField?.precision ?: 0) }
    var maxRating by remember(initialField) { mutableIntStateOf(initialField?.maxRating ?: 5) }
    var dateFormat by remember(initialField) { mutableStateOf(initialField?.dateFormat ?: "yyyy-MM-dd HH:mm") }
    var required by remember(initialField) { mutableStateOf(initialField?.required ?: false) }
    var showOnCard by remember(initialField) { mutableStateOf(initialField?.showOnCard ?: true) }

    val options = remember(initialField) {
        mutableStateListOf<String>().apply {
            addAll(initialField?.options?.takeIf { it.isNotEmpty() } ?: listOf("选项A", "选项B"))
        }
    }
    val optionColors = remember(initialField) {
        mutableStateMapOf<String, String>().apply {
            initialField?.optionColors?.let { putAll(it) }
        }
    }
    var newOptionText by remember { mutableStateOf("") }

    val fieldGroups = remember { FieldType.entries.groupBy { it.group } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GeoColors.Surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            // Sheet Top Bar
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (initialField == null) "添加字段" else "编辑字段",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = GeoColors.Ink
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        val cleanLabel = label.trim().ifBlank { selectedType.label }
                        val cleanKey = key.trim().ifBlank { "field_${System.currentTimeMillis() % 10000}" }
                        val finalMode = if (selectedType == FieldType.AUTO_NUMBER) DefaultMode.NONE
                        else if (defaultMode == DefaultMode.LIVE && !selectedType.supportsLiveDefault) DefaultMode.NONE
                        else defaultMode

                        val saved = FieldDefinition(
                            id = initialField?.id ?: "f_${UUID.randomUUID().toString().take(6)}",
                            key = cleanKey,
                            label = cleanLabel,
                            type = selectedType,
                            required = required,
                            liveDefault = finalMode == DefaultMode.LIVE,
                            defaultMode = finalMode,
                            defaultValue = if (finalMode == DefaultMode.CUSTOM) customDefault.trim() else "",
                            unit = unitText.trim(),
                            step = stepText.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0,
                            precision = precision,
                            maxRating = maxRating,
                            dateFormat = dateFormat,
                            options = options.toList(),
                            optionColors = optionColors.toMap(),
                            showOnCard = showOnCard
                        )
                        onSave(saved)
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Accent)
                ) { Text("保存", fontSize = 13.sp) }
            }

            // Basic Identity
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("列名 Key") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Grouped Airtable-style Type Picker
            SectionTitle("字段类型")
            fieldGroups.forEach { (groupName, types) ->
                Text(groupName, fontSize = 11.sp, color = GeoColors.InkMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    types.forEach { t ->
                        val selected = selectedType == t
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedType = t
                                if (defaultMode == DefaultMode.LIVE && !t.supportsLiveDefault) {
                                    defaultMode = DefaultMode.NONE
                                }
                            },
                            label = { Text(t.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GeoColors.Ink,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            // Type-specific Airtable Options
            if (selectedType == FieldType.SINGLE_SELECT || selectedType == FieldType.MULTI_SELECT) {
                SectionTitle("选项配置（点击色点换色）")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEachIndexed { idx, opt ->
                        val currHex = optionColors[opt] ?: GeoColors.OptionPaletteHex[idx % GeoColors.OptionPaletteHex.size]
                        val currColor = GeoColors.parseHexColor(currHex, GeoColors.Ink)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GeoColors.Canvas, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(currColor)
                                    .border(1.dp, Color.White, CircleShape)
                                    .clickable {
                                        val nextIdx = (GeoColors.OptionPaletteHex.indexOf(currHex) + 1) % GeoColors.OptionPaletteHex.size
                                        optionColors[opt] = GeoColors.OptionPaletteHex[nextIdx]
                                    }
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(opt, fontSize = 13.sp, color = GeoColors.Ink, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    if (options.size > 1) {
                                        options.removeAt(idx)
                                        optionColors.remove(opt)
                                    }
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "移除", modifier = Modifier.size(15.dp), tint = GeoColors.InkMuted)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newOptionText,
                            onValueChange = { newOptionText = it },
                            placeholder = { Text("新增选项", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = newOptionText.trim()
                                if (clean.isNotEmpty() && !options.contains(clean)) {
                                    options.add(clean)
                                    optionColors[clean] = GeoColors.OptionPaletteHex[options.size % GeoColors.OptionPaletteHex.size]
                                    newOptionText = ""
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GeoColors.Ink)
                        ) { Text("添加", fontSize = 12.sp) }
                    }
                }
            }

            if (selectedType == FieldType.NUMBER) {
                SectionTitle("数值格式")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = unitText,
                        onValueChange = { unitText = it },
                        label = { Text("单位") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { stepText = it },
                        label = { Text("步进") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("精度", fontSize = 12.sp, color = GeoColors.InkMuted)
                    listOf(0 to "整数", 1 to "0.1", 2 to "0.01").forEach { (p, lbl) ->
                        FilterChip(
                            selected = precision == p,
                            onClick = { precision = p },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
            }

            if (selectedType == FieldType.RATING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("评分上限", fontSize = 12.sp, color = GeoColors.InkMuted)
                    listOf(3, 5, 10).forEach { m ->
                        FilterChip(
                            selected = maxRating == m,
                            onClick = { maxRating = m },
                            label = { Text("$m 级", fontSize = 11.sp) }
                        )
                    }
                }
            }

            if (selectedType == FieldType.DATETIME) {
                SectionTitle("时间格式")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "yyyy-MM-dd HH:mm" to "年-月-日 时:分",
                        "yyyy-MM-dd" to "年-月-日",
                        "HH:mm:ss" to "时:分:秒"
                    ).forEach { (fmt, lbl) ->
                        FilterChip(
                            selected = dateFormat == fmt,
                            onClick = { dateFormat = fmt },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Default Value Mode (NONE / LIVE / CUSTOM) — Airtable style
            if (selectedType != FieldType.AUTO_NUMBER) {
                SectionTitle("默认值")
                val availableModes = if (selectedType.supportsLiveDefault) {
                    listOf(DefaultMode.NONE, DefaultMode.LIVE, DefaultMode.CUSTOM)
                } else {
                    listOf(DefaultMode.NONE, DefaultMode.CUSTOM)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableModes.forEach { m ->
                        val selected = defaultMode == m
                        FilterChip(
                            selected = selected,
                            onClick = { defaultMode = m },
                            label = {
                                Text(
                                    text = if (m == DefaultMode.LIVE) "● 直接记录实况" else m.label,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (m == DefaultMode.LIVE) GeoColors.Accent else GeoColors.Ink,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (defaultMode == DefaultMode.CUSTOM) {
                    when (selectedType) {
                        FieldType.PERSON -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                staffList.forEach { person ->
                                    FilterChip(
                                        selected = customDefault == person,
                                        onClick = { customDefault = person },
                                        label = { Text(person, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                        FieldType.SINGLE_SELECT -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                options.forEach { opt ->
                                    FilterChip(
                                        selected = customDefault == opt,
                                        onClick = { customDefault = opt },
                                        label = { Text(opt, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                        FieldType.CHECKBOX -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("是", "否").forEach { v ->
                                    FilterChip(
                                        selected = customDefault == v,
                                        onClick = { customDefault = v },
                                        label = { Text(v, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                        else -> {
                            OutlinedTextField(
                                value = customDefault,
                                onValueChange = { customDefault = it },
                                label = { Text("自定义默认值") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Display & Validation Toggles
            HorizontalDivider(color = GeoColors.Border)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("在记录卡片显示", fontSize = 13.sp, color = GeoColors.Ink)
                Switch(
                    checked = showOnCard,
                    onCheckedChange = { showOnCard = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = GeoColors.Accent)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("必填", fontSize = 13.sp, color = GeoColors.Ink)
                Switch(
                    checked = required,
                    onCheckedChange = { required = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = GeoColors.Accent)
                )
            }

            if (onDelete != null) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("删除此字段", color = GeoColors.Accent, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GeoColors.InkMuted)
}

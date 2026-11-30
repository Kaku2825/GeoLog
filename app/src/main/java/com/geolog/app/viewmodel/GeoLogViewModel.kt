package com.geolog.app.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.geolog.app.data.AppTab
import com.geolog.app.data.DefaultMode
import com.geolog.app.data.FieldDefinition
import com.geolog.app.data.FieldType
import com.geolog.app.data.GeoLogDatabase
import com.geolog.app.data.LiveTelemetry
import com.geolog.app.data.PhotoQuality
import com.geolog.app.data.ProjectEntity
import com.geolog.app.data.ProjectTemplates
import com.geolog.app.data.RecordEntity
import com.geolog.app.data.SavedTemplate
import com.geolog.app.util.ImageStorage
import com.geolog.app.util.TelemetryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class GeoLogViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GeoLogDatabase.getInstance(application)
    private val projectDao = db.projectDao()
    private val recordDao = db.recordDao()
    private val prefs = application.getSharedPreferences("geolog_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val telemetryManager = TelemetryManager(application)
    val telemetry: StateFlow<LiveTelemetry> = telemetryManager.telemetry

    private val _activeTab = MutableStateFlow(AppTab.CAPTURE)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _activeRecordId = MutableStateFlow<String?>(null)
    val activeRecordId: StateFlow<String?> = _activeRecordId.asStateFlow()

    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()

    private val _showGrid = MutableStateFlow(prefs.getBoolean("show_grid", true))
    val showGrid: StateFlow<Boolean> = _showGrid.asStateFlow()

    private val _showStatusHud = MutableStateFlow(prefs.getBoolean("show_status_hud", true))
    val showStatusHud: StateFlow<Boolean> = _showStatusHud.asStateFlow()

    private val _cameraAwake = MutableStateFlow(true)
    val cameraAwake: StateFlow<Boolean> = _cameraAwake.asStateFlow()

    private val _flashMode = MutableStateFlow(ImageCapture.FLASH_MODE_OFF)
    val flashMode: StateFlow<Int> = _flashMode.asStateFlow()

    private val _showOnboarding = MutableStateFlow(!prefs.getBoolean("onboarding_v5_done", false))
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _onboardingSession = MutableStateFlow(0)
    val onboardingSession: StateFlow<Int> = _onboardingSession.asStateFlow()

    private var onboardingReturnTab: AppTab = AppTab.CAPTURE

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _photoQuality = MutableStateFlow(
        PhotoQuality.entries.getOrElse(
            prefs.getInt("photo_quality", PhotoQuality.ORIGINAL.ordinal)
        ) { PhotoQuality.ORIGINAL }
    )
    val photoQuality: StateFlow<PhotoQuality> = _photoQuality.asStateFlow()

    private val _staffList = MutableStateFlow(loadStaffList())
    val staffList: StateFlow<List<String>> = _staffList.asStateFlow()

    private val _activeStaff = MutableStateFlow(prefs.getString("active_staff", "记录员A") ?: "记录员A")
    val activeStaff: StateFlow<String> = _activeStaff.asStateFlow()

    private val _savedTemplates = MutableStateFlow(loadSavedTemplates())
    val savedTemplates: StateFlow<List<SavedTemplate>> = _savedTemplates.asStateFlow()

    val projects: StateFlow<List<ProjectEntity>> = projectDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val records: StateFlow<List<RecordEntity>> = _activeProjectId
        .flatMapLatest { pid -> if (pid == null) flowOf(emptyList()) else recordDao.observeByProject(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val existing = projectDao.getAllOnce()
            if (existing.isEmpty()) {
                val defaultProj = ProjectEntity(
                    id = "proj_default",
                    name = "通用现场记录",
                    description = "户外通用点位拍摄与属性记录",
                    fieldsJson = json.encodeToString(ProjectTemplates.generalFields()),
                    createdAt = System.currentTimeMillis()
                )
                projectDao.upsert(defaultProj)
                _activeProjectId.value = defaultProj.id
            } else {
                val savedId = prefs.getString("active_project_id", null)
                _activeProjectId.value = existing.find { it.id == savedId }?.id ?: existing.first().id
            }
        }
    }

    private fun loadStaffList(): List<String> {
        val raw = prefs.getString("staff_list", null)
        return if (raw.isNullOrBlank()) listOf("记录员A", "记录员B")
        else raw.split("|").filter { it.isNotBlank() }
    }

    private fun loadSavedTemplates(): List<SavedTemplate> {
        val raw = prefs.getString("saved_templates_json", null) ?: return emptyList()
        return try {
            json.decodeFromString(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistSavedTemplates(list: List<SavedTemplate>) {
        _savedTemplates.value = list
        prefs.edit().putString("saved_templates_json", json.encodeToString(list)).apply()
    }

    fun setTab(tab: AppTab) {
        if (tab != AppTab.CAPTURE) {
            _drawerOpen.value = false
        }
        _activeTab.value = tab
    }

    fun selectProject(projectId: String) {
        _activeProjectId.value = projectId
        _activeRecordId.value = null
        prefs.edit().putString("active_project_id", projectId).apply()
    }

    fun setDrawerOpen(open: Boolean) {
        _drawerOpen.value = open
    }

    fun setCameraAwake(awake: Boolean) {
        _cameraAwake.value = awake
    }

    fun toggleGrid() {
        val next = !_showGrid.value
        _showGrid.value = next
        prefs.edit().putBoolean("show_grid", next).apply()
    }

    fun toggleStatusHud() {
        val next = !_showStatusHud.value
        _showStatusHud.value = next
        prefs.edit().putBoolean("show_status_hud", next).apply()
    }

    fun cycleFlashMode() {
        _flashMode.value = when (_flashMode.value) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
            else -> ImageCapture.FLASH_MODE_OFF
        }
    }

    fun finishOnboarding() {
        _showOnboarding.value = false
        _activeTab.value = onboardingReturnTab
        prefs.edit().putBoolean("onboarding_v5_done", true).apply()
    }

    fun openOnboarding() {
        _drawerOpen.value = false
        onboardingReturnTab = _activeTab.value
        _onboardingSession.value += 1
        _showOnboarding.value = true
    }

    fun selectRecord(recordId: String?) {
        _activeRecordId.value = recordId
    }

    fun setPhotoQuality(q: PhotoQuality) {
        _photoQuality.value = q
        prefs.edit().putInt("photo_quality", q.ordinal).apply()
    }

    fun setActiveStaff(name: String) {
        _activeStaff.value = name
        prefs.edit().putString("active_staff", name).apply()
    }

    fun addStaff(name: String) {
        val clean = name.trim()
        if (clean.isBlank() || _staffList.value.contains(clean)) return
        val updated = _staffList.value + clean
        _staffList.value = updated
        prefs.edit().putString("staff_list", updated.joinToString("|")).apply()
    }

    fun removeStaff(name: String) {
        if (_staffList.value.size <= 1) return
        val updated = _staffList.value.filterNot { it == name }
        _staffList.value = updated
        prefs.edit().putString("staff_list", updated.joinToString("|")).apply()
        if (_activeStaff.value == name) setActiveStaff(updated.first())
    }

    fun notify(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun decodeFields(project: ProjectEntity?): List<FieldDefinition> {
        if (project == null) return emptyList()
        return try {
            json.decodeFromString(project.fieldsJson)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun decodeValues(record: RecordEntity?): Map<String, String> {
        if (record == null) return emptyMap()
        return try {
            json.decodeFromString(record.valuesJson)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun buildInitialValues(
        project: ProjectEntity,
        nextIndex: Int,
        t: LiveTelemetry
    ): Map<String, String> {
        val fields = decodeFields(project)
        val now = Date()
        val map = mutableMapOf<String, String>()
        for (f in fields) {
            val mode = f.resolvedDefaultMode()
            map[f.id] = when {
                f.type == FieldType.AUTO_NUMBER -> String.format(Locale.US, "%03d", nextIndex)
                mode == DefaultMode.LIVE -> when (f.type) {
                    FieldType.DATETIME -> {
                        val pattern = f.dateFormat.ifBlank { "yyyy-MM-dd HH:mm" }
                        try {
                            SimpleDateFormat(pattern, Locale.US).format(now)
                        } catch (_: Exception) {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(now)
                        }
                    }
                    FieldType.LOCATION -> {
                        if (t.latitude != null && t.longitude != null)
                            String.format(Locale.US, "%.6f, %.6f", t.latitude, t.longitude)
                        else ""
                    }
                    FieldType.PERSON -> _activeStaff.value
                    FieldType.AZIMUTH -> t.azimuth?.let { "${it}°" } ?: ""
                    else -> ""
                }
                mode == DefaultMode.CUSTOM -> f.defaultValue
                else -> ""
            }
        }
        return map
    }

    fun createRecordWithoutPhoto(initialOverride: Map<String, String> = emptyMap()) {
        val proj = projects.value.find { it.id == _activeProjectId.value } ?: return
        viewModelScope.launch {
            val nextIdx = recordDao.countByProject(proj.id) + 1
            val code = String.format(Locale.US, "PT_%03d", nextIdx)
            val t = telemetry.value
            val vals = buildInitialValues(proj, nextIdx, t).toMutableMap()
            vals.putAll(initialOverride)
            val rec = RecordEntity(
                id = UUID.randomUUID().toString(),
                projectId = proj.id,
                code = code,
                createdAt = System.currentTimeMillis(),
                latitude = t.latitude,
                longitude = t.longitude,
                accuracy = t.accuracy,
                azimuth = t.azimuth,
                photoPath = null,
                thumbPath = null,
                valuesJson = json.encodeToString(vals)
            )
            recordDao.upsert(rec)
            _activeRecordId.value = rec.id
        }
    }

    fun createRecordFromCapturedFile(tempPhotoFile: File) {
        val proj = projects.value.find { it.id == _activeProjectId.value } ?: return
        viewModelScope.launch {
            try {
                val nextIdx = recordDao.countByProject(proj.id) + 1
                val code = String.format(Locale.US, "PT_%03d", nextIdx)
                val (fullPath, thumbPath) = withContext(Dispatchers.IO) {
                    val pair = ImageStorage.compressAndSave(
                        getApplication(), tempPhotoFile, code, _photoQuality.value
                    )
                    tempPhotoFile.delete()
                    pair
                }
                val t = telemetry.value
                val vals = buildInitialValues(proj, nextIdx, t)
                val rec = RecordEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = proj.id,
                    code = code,
                    createdAt = System.currentTimeMillis(),
                    latitude = t.latitude,
                    longitude = t.longitude,
                    accuracy = t.accuracy,
                    azimuth = t.azimuth,
                    photoPath = fullPath,
                    thumbPath = thumbPath,
                    valuesJson = json.encodeToString(vals)
                )
                recordDao.upsert(rec)
                _activeRecordId.value = rec.id
            } catch (e: Exception) {
                notify("保存照片失败: ${e.message}")
            }
        }
    }

    fun createRecordFromGalleryUri(uri: Uri) {
        val proj = projects.value.find { it.id == _activeProjectId.value } ?: return
        viewModelScope.launch {
            try {
                val nextIdx = recordDao.countByProject(proj.id) + 1
                val code = String.format(Locale.US, "PT_%03d", nextIdx)
                val (fullPath, thumbPath) = withContext(Dispatchers.IO) {
                    ImageStorage.compressUriAndSave(getApplication(), uri, code, _photoQuality.value)
                }
                val t = telemetry.value
                val vals = buildInitialValues(proj, nextIdx, t)
                val rec = RecordEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = proj.id,
                    code = code,
                    createdAt = System.currentTimeMillis(),
                    latitude = t.latitude,
                    longitude = t.longitude,
                    accuracy = t.accuracy,
                    azimuth = t.azimuth,
                    photoPath = fullPath,
                    thumbPath = thumbPath,
                    valuesJson = json.encodeToString(vals)
                )
                recordDao.upsert(rec)
                _activeRecordId.value = rec.id
            } catch (e: Exception) {
                notify("导入图片失败: ${e.message}")
            }
        }
    }

    fun attachPhotoToRecord(record: RecordEntity, uri: Uri) {
        viewModelScope.launch {
            try {
                val (fullPath, thumbPath) = withContext(Dispatchers.IO) {
                    ImageStorage.deletePhotoFiles(record.photoPath, record.thumbPath)
                    ImageStorage.compressUriAndSave(getApplication(), uri, record.code, _photoQuality.value)
                }
                recordDao.update(record.copy(photoPath = fullPath, thumbPath = thumbPath))
            } catch (e: Exception) {
                notify("关联照片失败: ${e.message}")
            }
        }
    }

    fun updateRecordField(record: RecordEntity, fieldId: String, newValue: String) {
        viewModelScope.launch {
            val map = decodeValues(record).toMutableMap()
            map[fieldId] = newValue
            recordDao.update(record.copy(valuesJson = json.encodeToString(map)))
        }
    }

    fun batchUpdateRecords(recordsToUpdate: List<RecordEntity>, fieldUpdates: Map<String, String>) {
        if (recordsToUpdate.isEmpty() || fieldUpdates.isEmpty()) return
        viewModelScope.launch {
            recordsToUpdate.forEach { rec ->
                val map = decodeValues(rec).toMutableMap()
                map.putAll(fieldUpdates)
                recordDao.update(rec.copy(valuesJson = json.encodeToString(map)))
            }
            notify("已批量更新 ${recordsToUpdate.size} 条记录")
        }
    }

    fun batchDeleteRecords(recordsToDelete: List<RecordEntity>) {
        if (recordsToDelete.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                recordsToDelete.forEach { ImageStorage.deletePhotoFiles(it.photoPath, it.thumbPath) }
            }
            recordsToDelete.forEach { rec ->
                recordDao.deleteById(rec.id)
                if (_activeRecordId.value == rec.id) {
                    _activeRecordId.value = null
                }
            }
            notify("已删除 ${recordsToDelete.size} 条记录")
        }
    }

    fun copyPreviousValuesInto(target: RecordEntity) {
        val list = records.value
        val idx = list.indexOfFirst { it.id == target.id }
        val prev = list.getOrNull(idx + 1) ?: run {
            notify("没有上一条可复用记录")
            return
        }
        val proj = projects.value.find { it.id == target.projectId } ?: return
        val fields = decodeFields(proj)
        val prevVals = decodeValues(prev)
        val currVals = decodeValues(target).toMutableMap()
        fields.forEach { f ->
            if (!f.isLiveEnabled() && f.type != FieldType.AUTO_NUMBER) {
                prevVals[f.id]?.let { currVals[f.id] = it }
            }
        }
        viewModelScope.launch {
            recordDao.update(target.copy(valuesJson = json.encodeToString(currVals)))
        }
    }

    fun deleteRecord(record: RecordEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ImageStorage.deletePhotoFiles(record.photoPath, record.thumbPath)
            }
            recordDao.deleteById(record.id)
            if (_activeRecordId.value == record.id) {
                _activeRecordId.value = null
            }
        }
    }

    fun createProject(name: String, templateIndex: Int) {
        val clean = name.trim().ifBlank { "未命名项目" }
        val fields = when (templateIndex) {
            0 -> ProjectTemplates.generalFields()
            1 -> ProjectTemplates.inspectionFields()
            2 -> ProjectTemplates.ecologyFields()
            else -> emptyList()
        }
        createProjectWithFields(clean, fields)
    }

    fun createProjectFromSavedTemplate(name: String, template: SavedTemplate) {
        val clean = name.trim().ifBlank { template.name }
        val cloned = template.fields.map { f ->
            f.copy(id = "f_${UUID.randomUUID().toString().take(6)}")
        }
        createProjectWithFields(clean, cloned)
    }

    private fun createProjectWithFields(name: String, fields: List<FieldDefinition>) {
        viewModelScope.launch {
            val proj = ProjectEntity(
                id = "proj_${UUID.randomUUID().toString().take(8)}",
                name = name,
                description = "",
                fieldsJson = json.encodeToString(fields),
                createdAt = System.currentTimeMillis()
            )
            projectDao.upsert(proj)
            selectProject(proj.id)
        }
    }

    fun renameProject(project: ProjectEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) {
            notify("项目名称不能为空")
            return
        }
        if (clean == project.name) return
        viewModelScope.launch {
            projectDao.upsert(project.copy(name = clean))
            notify("已重命名为「$clean」")
        }
    }

    fun saveProjectAsTemplate(project: ProjectEntity, templateName: String) {
        val clean = templateName.trim().ifBlank { "${project.name} 模板" }
        val fields = decodeFields(project)
        val tpl = SavedTemplate(
            id = "tpl_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            fields = fields
        )
        persistSavedTemplates(_savedTemplates.value + tpl)
        notify("已保存到模板「$clean」")
    }

    fun deleteSavedTemplate(templateId: String) {
        persistSavedTemplates(_savedTemplates.value.filterNot { it.id == templateId })
        notify("已移除自定义模板")
    }

    fun updateProjectFields(project: ProjectEntity, newFields: List<FieldDefinition>) {
        viewModelScope.launch {
            projectDao.upsert(project.copy(fieldsJson = json.encodeToString(newFields)))
        }
    }

    fun deleteProject(project: ProjectEntity) {
        if (projects.value.size <= 1) {
            notify("至少保留一个项目")
            return
        }
        viewModelScope.launch {
            val recs = recordDao.getByProjectAsc(project.id)
            withContext(Dispatchers.IO) {
                recs.forEach { ImageStorage.deletePhotoFiles(it.photoPath, it.thumbPath) }
            }
            recordDao.deleteByProject(project.id)
            projectDao.deleteById(project.id)
            val remaining = projects.value.firstOrNull { it.id != project.id }
            remaining?.let { selectProject(it.id) }
        }
    }

    suspend fun getRecordsAscForExport(projectId: String): List<RecordEntity> =
        recordDao.getByProjectAsc(projectId)

    override fun onCleared() {
        telemetryManager.stopAll()
        super.onCleared()
    }
}

package com.geolog.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class FieldType(val label: String, val group: String, val supportsLiveDefault: Boolean = false) {
    TEXT("单行文本", "基础与数值"),
    LONG_TEXT("多行文本", "基础与数值"),
    NUMBER("数字", "基础与数值"),
    AUTO_NUMBER("自动编号", "基础与数值"),
    SINGLE_SELECT("单选", "选择与状态"),
    MULTI_SELECT("多选", "选择与状态"),
    CHECKBOX("开关", "选择与状态"),
    RATING("评分", "选择与状态"),
    PROGRESS("进度", "选择与状态"),
    DATETIME("日期时间", "实况与时空", true),
    LOCATION("地理位置", "实况与时空", true),
    PERSON("人员", "实况与时空", true),
    AZIMUTH("朝向 / 方位", "实况与时空", true),
    CONTACT("电话 / 链接", "拓展"),
    NOTE_TAG("快捷标签", "拓展")
}

@Serializable
enum class DefaultMode(val label: String) {
    NONE("无"),
    LIVE("直接记录实况"),
    CUSTOM("自定义")
}

@Serializable
data class FieldDefinition(
    val id: String,
    val key: String,
    val label: String,
    val type: FieldType,
    val required: Boolean = false,
    val liveDefault: Boolean = false,
    val defaultMode: DefaultMode? = null,
    val defaultValue: String = "",
    val unit: String = "",
    val step: Double = 1.0,
    val precision: Int = 0,
    val maxRating: Int = 5,
    val dateFormat: String = "yyyy-MM-dd HH:mm",
    val options: List<String> = emptyList(),
    val optionColors: Map<String, String> = emptyMap(),
    val showOnCard: Boolean = true
) {
    fun resolvedDefaultMode(): DefaultMode {
        val explicit = defaultMode
        if (explicit != null) {
            return if (explicit == DefaultMode.LIVE && !type.supportsLiveDefault) DefaultMode.NONE else explicit
        }
        return when {
            liveDefault && type.supportsLiveDefault -> DefaultMode.LIVE
            defaultValue.isNotBlank() -> DefaultMode.CUSTOM
            else -> DefaultMode.NONE
        }
    }

    fun isLiveEnabled(): Boolean = resolvedDefaultMode() == DefaultMode.LIVE
}

@Serializable
data class SavedTemplate(
    val id: String,
    val name: String,
    val fields: List<FieldDefinition>
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val fieldsJson: String,
    val createdAt: Long
)

@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val code: String,
    val createdAt: Long,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val azimuth: Int?,
    val photoPath: String?,
    val thumbPath: String?,
    val valuesJson: String
)

enum class AppTab { CAPTURE, RECORDS, EXPORT, CONFIG }

enum class PhotoQuality(val label: String, val maxEdgePx: Int, val jpegQuality: Int) {
    ECONOMY("经济 1200px", 1200, 75),
    STANDARD("标准 1600px", 1600, 84),
    HIGH("高清 2400px", 2400, 92),
    ORIGINAL("原画", 0, 100)
}

data class LiveTelemetry(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracy: Float? = null,
    val azimuth: Int? = null,
    val isManualLocation: Boolean = false
)

object ProjectTemplates {
    fun generalFields(): List<FieldDefinition> = listOf(
        FieldDefinition("f_title", "title", "点位名称", FieldType.TEXT, showOnCard = true),
        FieldDefinition(
            id = "f_cat",
            key = "category",
            label = "分类标签",
            type = FieldType.SINGLE_SELECT,
            options = listOf("常规点位", "重点关注", "异常问题", "待复查"),
            optionColors = mapOf(
                "常规点位" to "#111318",
                "重点关注" to "#2563EB",
                "异常问题" to "#E8451E",
                "待复查" to "#D97706"
            ),
            showOnCard = true
        ),
        FieldDefinition("f_time", "capture_time", "记录时间", FieldType.DATETIME, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = false),
        FieldDefinition("f_loc", "location_text", "坐标位置", FieldType.LOCATION, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = false),
        FieldDefinition("f_az", "heading", "拍摄朝向", FieldType.AZIMUTH, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = false),
        FieldDefinition("f_person", "recorder", "记录人", FieldType.PERSON, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = true),
        FieldDefinition("f_rating", "condition", "现状评级", FieldType.RATING, defaultMode = DefaultMode.CUSTOM, defaultValue = "3", maxRating = 5, showOnCard = true),
        FieldDefinition("f_note", "notes", "现场说明", FieldType.LONG_TEXT, showOnCard = false)
    )

    fun inspectionFields(): List<FieldDefinition> = listOf(
        FieldDefinition("f_code", "asset_code", "巡检编号", FieldType.AUTO_NUMBER, showOnCard = true),
        FieldDefinition(
            id = "f_status",
            key = "status",
            label = "状态判定",
            type = FieldType.SINGLE_SELECT,
            options = listOf("正常", "轻微磨损", "需维修", "紧急处理"),
            optionColors = mapOf(
                "正常" to "#16A34A",
                "轻微磨损" to "#D97706",
                "需维修" to "#2563EB",
                "紧急处理" to "#E8451E"
            ),
            showOnCard = true
        ),
        FieldDefinition(
            id = "f_issues",
            key = "issues",
            label = "问题特征",
            type = FieldType.MULTI_SELECT,
            options = listOf("破损", "积水", "遮挡", "标识缺失", "安全隐患"),
            optionColors = mapOf(
                "破损" to "#E8451E",
                "积水" to "#0891B2",
                "遮挡" to "#64748B",
                "标识缺失" to "#D97706",
                "安全隐患" to "#7C3AED"
            ),
            showOnCard = true
        ),
        FieldDefinition("f_urgent", "is_urgent", "是否紧急", FieldType.CHECKBOX, showOnCard = true),
        FieldDefinition("f_time", "inspect_time", "巡检时间", FieldType.DATETIME, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = false),
        FieldDefinition("f_person", "inspector", "巡检员", FieldType.PERSON, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = false),
        FieldDefinition("f_note", "remark", "处理建议", FieldType.LONG_TEXT, showOnCard = false)
    )

    fun ecologyFields(): List<FieldDefinition> = listOf(
        FieldDefinition("f_species", "subject", "观测对象", FieldType.TEXT, showOnCard = true),
        FieldDefinition("f_count", "quantity", "观测数量", FieldType.NUMBER, unit = "个", step = 1.0, precision = 0, showOnCard = true),
        FieldDefinition("f_cover", "coverage", "覆盖度", FieldType.PROGRESS, showOnCard = true),
        FieldDefinition(
            id = "f_env",
            key = "environment",
            label = "生境特征",
            type = FieldType.MULTI_SELECT,
            options = listOf("林地", "水岸", "草地", "裸土", "人工硬质"),
            optionColors = mapOf(
                "林地" to "#16A34A",
                "水岸" to "#0891B2",
                "草地" to "#2563EB",
                "裸土" to "#D97706",
                "人工硬质" to "#64748B"
            ),
            showOnCard = true
        ),
        FieldDefinition("f_loc", "geo", "点位坐标", FieldType.LOCATION, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = false),
        FieldDefinition("f_az", "aspect", "坡向/朝向", FieldType.AZIMUTH, liveDefault = true, defaultMode = DefaultMode.LIVE, showOnCard = false),
        FieldDefinition("f_note", "obs_note", "观测笔记", FieldType.LONG_TEXT, showOnCard = false)
    )
}

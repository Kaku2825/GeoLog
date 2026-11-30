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
    RATING("评分 (1-5)", "选择与状态"),
    PROGRESS("进度 (0-100%)", "选择与状态"),
    DATETIME("日期时间", "实况与时空", true),
    LOCATION("地理位置", "实况与时空", true),
    PERSON("人员", "实况与时空", true),
    AZIMUTH("朝向 / 方位", "实况与时空", true),
    CONTACT("电话 / 链接", "拓展"),
    NOTE_TAG("快捷标签", "拓展")
}

@Serializable
data class FieldDefinition(
    val id: String,
    val key: String,
    val label: String,
    val type: FieldType,
    val required: Boolean = false,
    val liveDefault: Boolean = false,
    val defaultValue: String = "",
    val unit: String = "",
    val step: Double = 1.0,
    val options: List<String> = emptyList(),
    val showOnCard: Boolean = true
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
    ECONOMY("经济 (1200px / 75%)", 1200, 75),
    STANDARD("标准 (1600px / 84%)", 1600, 84),
    HIGH("高清 (2400px / 92%)", 2400, 92)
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
        FieldDefinition("f_cat", "category", "分类标签", FieldType.SINGLE_SELECT, options = listOf("常规点位", "重点关注", "异常问题", "待复查"), showOnCard = true),
        FieldDefinition("f_time", "capture_time", "记录时间", FieldType.DATETIME, liveDefault = true, showOnCard = false),
        FieldDefinition("f_loc", "location_text", "坐标位置", FieldType.LOCATION, liveDefault = true, showOnCard = false),
        FieldDefinition("f_az", "heading", "拍摄朝向", FieldType.AZIMUTH, liveDefault = true, showOnCard = false),
        FieldDefinition("f_person", "recorder", "记录人", FieldType.PERSON, liveDefault = true, showOnCard = true),
        FieldDefinition("f_rating", "condition", "现状评级", FieldType.RATING, defaultValue = "3", showOnCard = true),
        FieldDefinition("f_note", "notes", "现场说明", FieldType.LONG_TEXT, showOnCard = false)
    )

    fun inspectionFields(): List<FieldDefinition> = listOf(
        FieldDefinition("f_code", "asset_code", "巡检编号", FieldType.AUTO_NUMBER, showOnCard = true),
        FieldDefinition("f_status", "status", "状态判定", FieldType.SINGLE_SELECT, options = listOf("正常", "轻微磨损", "需维修", "紧急处理"), showOnCard = true),
        FieldDefinition("f_issues", "issues", "问题特征", FieldType.MULTI_SELECT, options = listOf("破损", "积水", "遮挡", "标识缺失", "安全隐患"), showOnCard = true),
        FieldDefinition("f_urgent", "is_urgent", "是否紧急", FieldType.CHECKBOX, showOnCard = true),
        FieldDefinition("f_time", "inspect_time", "巡检时间", FieldType.DATETIME, liveDefault = true, showOnCard = false),
        FieldDefinition("f_person", "inspector", "巡检员", FieldType.PERSON, liveDefault = true, showOnCard = false),
        FieldDefinition("f_note", "remark", "处理建议", FieldType.LONG_TEXT, showOnCard = false)
    )

    fun ecologyFields(): List<FieldDefinition> = listOf(
        FieldDefinition("f_species", "subject", "观测对象", FieldType.TEXT, showOnCard = true),
        FieldDefinition("f_count", "quantity", "观测数量", FieldType.NUMBER, unit = "个", step = 1.0, showOnCard = true),
        FieldDefinition("f_cover", "coverage", "覆盖度", FieldType.PROGRESS, showOnCard = true),
        FieldDefinition("f_env", "environment", "生境特征", FieldType.MULTI_SELECT, options = listOf("林地", "水岸", "草地", "裸土", "人工硬质"), showOnCard = true),
        FieldDefinition("f_loc", "geo", "点位坐标", FieldType.LOCATION, liveDefault = true, showOnCard = false),
        FieldDefinition("f_az", "aspect", "坡向/朝向", FieldType.AZIMUTH, liveDefault = true, showOnCard = false),
        FieldDefinition("f_note", "obs_note", "观测笔记", FieldType.LONG_TEXT, showOnCard = false)
    )
}

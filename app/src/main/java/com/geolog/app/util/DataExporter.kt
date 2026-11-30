package com.geolog.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.geolog.app.data.FieldDefinition
import com.geolog.app.data.ProjectEntity
import com.geolog.app.data.RecordEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object DataExporter {
    private val prettyJson = Json { prettyPrint = true }
    private val rawJson = Json { ignoreUnknownKeys = true }
    private val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    private val fileStampFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun parseValues(json: String): Map<String, String> {
        return try {
            rawJson.decodeFromString<Map<String, String>>(json)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun safeName(name: String): String =
        name.replace(Regex("[^\\w\\u4e00-\\u9fa5-]"), "_").ifBlank { "geolog" }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n') || escaped.contains('\r')) {
            "\"$escaped\""
        } else escaped
    }

    fun buildCsv(fields: List<FieldDefinition>, records: List<RecordEntity>): String {
        val sb = StringBuilder()
        sb.append("\uFEFF") // UTF-8 BOM for Excel / WPS
        val headers = mutableListOf(
            "point_id", "timestamp", "latitude", "longitude", "accuracy_m", "azimuth_deg", "photo_path"
        )
        headers.addAll(fields.map { it.key.ifBlank { it.id } })
        sb.append(headers.joinToString(",") { csvEscape(it) }).append("\n")

        for (r in records) {
            val vals = parseValues(r.valuesJson)
            val photoRel = r.photoPath?.let { "photos/${File(it).name}" } ?: ""
            val row = mutableListOf(
                r.code,
                isoFmt.format(Date(r.createdAt)),
                r.latitude?.let { String.format(Locale.US, "%.6f", it) } ?: "",
                r.longitude?.let { String.format(Locale.US, "%.6f", it) } ?: "",
                r.accuracy?.let { String.format(Locale.US, "%.1f", it) } ?: "",
                r.azimuth?.toString() ?: "",
                photoRel
            )
            fields.forEach { f -> row.add(vals[f.id] ?: "") }
            sb.append(row.joinToString(",") { csvEscape(it) }).append("\n")
        }
        return sb.toString()
    }

    fun buildJson(project: ProjectEntity, fields: List<FieldDefinition>, records: List<RecordEntity>): String {
        val root = buildJsonObject {
            put("project_name", project.name)
            put("exported_at", isoFmt.format(Date()))
            put("record_count", records.size)
            put("fields", buildJsonArray {
                fields.forEach { f ->
                    add(buildJsonObject {
                        put("id", f.id)
                        put("key", f.key)
                        put("label", f.label)
                        put("type", f.type.name)
                    })
                }
            })
            put("records", buildJsonArray {
                records.forEach { r ->
                    val vals = parseValues(r.valuesJson)
                    add(buildJsonObject {
                        put("point_id", r.code)
                        put("timestamp", isoFmt.format(Date(r.createdAt)))
                        r.latitude?.let { put("latitude", it) }
                        r.longitude?.let { put("longitude", it) }
                        r.accuracy?.let { put("accuracy_m", it) }
                        r.azimuth?.let { put("azimuth_deg", it) }
                        put("photo_path", r.photoPath?.let { "photos/${File(it).name}" } ?: "")
                        put("attributes", buildJsonObject {
                            fields.forEach { f ->
                                put(f.key.ifBlank { f.id }, vals[f.id] ?: "")
                            }
                        })
                    })
                }
            })
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    fun buildGeoJson(fields: List<FieldDefinition>, records: List<RecordEntity>): String {
        val root = buildJsonObject {
            put("type", "FeatureCollection")
            put("features", buildJsonArray {
                records.forEach { r ->
                    val vals = parseValues(r.valuesJson)
                    add(buildJsonObject {
                        put("type", "Feature")
                        if (r.latitude != null && r.longitude != null) {
                            put("geometry", buildJsonObject {
                                put("type", "Point")
                                put("coordinates", JsonArray(listOf(JsonPrimitive(r.longitude), JsonPrimitive(r.latitude))))
                            })
                        } else {
                            put("geometry", kotlinx.serialization.json.JsonNull)
                        }
                        put("properties", buildJsonObject {
                            put("point_id", r.code)
                            put("timestamp", isoFmt.format(Date(r.createdAt)))
                            r.accuracy?.let { put("accuracy_m", it) }
                            r.azimuth?.let { put("azimuth_deg", it) }
                            put("photo_path", r.photoPath?.let { "photos/${File(it).name}" } ?: "")
                            fields.forEach { f ->
                                put(f.key.ifBlank { f.id }, vals[f.id] ?: "")
                            }
                        })
                    })
                }
            })
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    fun buildKml(project: ProjectEntity, fields: List<FieldDefinition>, records: List<RecordEntity>): String {
        fun xmlEsc(s: String) = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n<Document>\n")
        sb.append("  <name>${xmlEsc(project.name)}</name>\n")
        for (r in records) {
            if (r.latitude == null || r.longitude == null) continue
            val vals = parseValues(r.valuesJson)
            val desc = fields.joinToString("\n") { f -> "${f.label}: ${vals[f.id] ?: ""}" }
            sb.append("  <Placemark>\n")
            sb.append("    <name>${xmlEsc(r.code)}</name>\n")
            sb.append("    <description>${xmlEsc(desc)}</description>\n")
            sb.append("    <Point><coordinates>${r.longitude},${r.latitude},0</coordinates></Point>\n")
            sb.append("  </Placemark>\n")
        }
        sb.append("</Document>\n</kml>")
        return sb.toString()
    }

    fun writeSingleFile(context: Context, projectName: String, ext: String, content: String): File {
        val file = File(exportDir(context), "${safeName(projectName)}_${fileStampFmt.format(Date())}.$ext")
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun writeZipBundle(
        context: Context,
        project: ProjectEntity,
        fields: List<FieldDefinition>,
        records: List<RecordEntity>,
        includeCsv: Boolean,
        includeJson: Boolean,
        includeGeoJson: Boolean,
        includeKml: Boolean,
        includePhotos: Boolean
    ): File {
        val zipFile = File(exportDir(context), "${safeName(project.name)}_${fileStampFmt.format(Date())}.zip")
        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            fun addText(name: String, text: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(text.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            if (includeCsv) addText("survey_data.csv", buildCsv(fields, records))
            if (includeJson) addText("survey_data.json", buildJson(project, fields, records))
            if (includeGeoJson) addText("survey_data.geojson", buildGeoJson(fields, records))
            if (includeKml) addText("survey_data.kml", buildKml(project, fields, records))
            if (includePhotos) {
                val added = mutableSetOf<String>()
                records.forEach { r ->
                    val path = r.photoPath ?: return@forEach
                    val f = File(path)
                    if (f.exists() && added.add(f.name)) {
                        zos.putNextEntry(ZipEntry("photos/${f.name}"))
                        FileInputStream(f).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
        }
        return zipFile
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "导出 ${file.name}"))
    }
}

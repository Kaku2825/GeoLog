package com.geolog.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.geolog.app.data.PhotoQuality
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageStorage {
    fun photosDir(context: Context): File {
        val dir = File(context.filesDir, "photos")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun compressAndSave(
        context: Context,
        sourceFile: File,
        recordCode: String,
        quality: PhotoQuality
    ): Pair<String, String> {
        if (quality == PhotoQuality.ORIGINAL) {
            return saveOriginalAndThumb(context, sourceFile, recordCode)
        }
        val bitmap = decodeOrientedBitmap(sourceFile.absolutePath, quality.maxEdgePx)
            ?: throw IllegalStateException("无法解码照片")
        return saveBitmapAndThumb(context, bitmap, recordCode, quality.jpegQuality)
    }

    fun compressUriAndSave(
        context: Context,
        uri: Uri,
        recordCode: String,
        quality: PhotoQuality
    ): Pair<String, String> {
        val temp = File(context.cacheDir, "import_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("无法读取图片")
        return try {
            compressAndSave(context, temp, recordCode, quality)
        } finally {
            temp.delete()
        }
    }

    // Zero-recompression save: preserves 100% original resolution & EXIF with minimal CPU/thermal cost
    private fun saveOriginalAndThumb(
        context: Context,
        sourceFile: File,
        recordCode: String
    ): Pair<String, String> {
        val dir = photosDir(context)
        val ts = System.currentTimeMillis()
        val fullFile = File(dir, "${recordCode}_${ts}.jpg")
        val thumbFile = File(dir, "${recordCode}_${ts}_thumb.jpg")

        sourceFile.copyTo(fullFile, overwrite = true)

        val thumb = decodeOrientedBitmap(fullFile.absolutePath, 280)
        if (thumb != null) {
            FileOutputStream(thumbFile).use { out ->
                thumb.compress(Bitmap.CompressFormat.JPEG, 76, out)
            }
            thumb.recycle()
            return fullFile.absolutePath to thumbFile.absolutePath
        }
        return fullFile.absolutePath to fullFile.absolutePath
    }

    private fun saveBitmapAndThumb(
        context: Context,
        bitmap: Bitmap,
        recordCode: String,
        jpegQuality: Int
    ): Pair<String, String> {
        val dir = photosDir(context)
        val ts = System.currentTimeMillis()
        val fullFile = File(dir, "${recordCode}_${ts}.jpg")
        val thumbFile = File(dir, "${recordCode}_${ts}_thumb.jpg")

        FileOutputStream(fullFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
        }

        val thumb = scaleToMaxEdge(bitmap, 280)
        FileOutputStream(thumbFile).use { out ->
            thumb.compress(Bitmap.CompressFormat.JPEG, 76, out)
        }
        if (thumb !== bitmap) thumb.recycle()
        bitmap.recycle()

        return fullFile.absolutePath to thumbFile.absolutePath
    }

    private fun decodeOrientedBitmap(path: String, maxEdge: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        val rawMax = max(opts.outWidth, opts.outHeight)
        var sample = 1
        while (rawMax / (sample * 2) >= maxEdge) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = BitmapFactory.decodeFile(path, decodeOpts) ?: return null

        val exif = try { ExifInterface(path) } catch (_: Exception) { null }
        val angle = when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val rotated = if (angle != 0f) {
            val m = Matrix().apply { postRotate(angle) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also { raw.recycle() }
        } else {
            raw
        }
        return scaleToMaxEdge(rotated, maxEdge).also {
            if (it !== rotated) rotated.recycle()
        }
    }

    private fun scaleToMaxEdge(src: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val w = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    fun deletePhotoFiles(photoPath: String?, thumbPath: String?) {
        photoPath?.let { File(it).delete() }
        if (thumbPath != null && thumbPath != photoPath) {
            File(thumbPath).delete()
        }
    }
}

package com.geolog.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.MeteringRectangle
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.location.Location
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Range
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.camera.core.ImageCapture
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executor
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Native Camera2 fallback host specifically for accessing OEM-hidden ultra-wide back lenses
 * (either directly via unexposed camera IDs or via API 28+ OutputConfiguration.setPhysicalCameraId)
 * when CameraX's ProcessCameraProvider only exposes the main 1.0x back camera.
 */
class UltraWideCamera2Host(
    private val context: Context,
    private val directWideId: String,
    private val logicalParentId: String?,
    private val onReady: () -> Unit,
    private val onError: (String) -> Unit
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgThread = HandlerThread("GeoLog-UltraWide2").apply { start() }
    private val bgHandler = Handler(bgThread.looper)
    private val bgExecutor = Executor { bgHandler.post(it) }

    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewSurface: Surface? = null
    private var textureView: TextureView? = null

    private var activePhysicalId: String? = null
    private var sensorOrientation: Int = 90
    private var activeArraySize: Rect? = null
    private var maxHwZoom: Float = 2.0f
    private var minHwZoom: Float = 1.0f
    private var currentHwZoom: Float = 1.0f
    private var previewSize: Size = Size(1280, 960)
    private var fpsRange: Range<Int>? = null

    private var pendingCaptureFile: File? = null
    private var pendingCaptureSuccess: (() -> Unit)? = null
    private var pendingCaptureError: ((String) -> Unit)? = null

    @Volatile
    private var closed = false
    private var triedLogicalParent = false

    fun attachTextureView(tv: TextureView) {
        textureView = tv
        tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                if (closed) return
                // Brief 90ms handoff delay so CameraX unbindAll releases the HAL cleanly
                bgHandler.postDelayed({
                    if (!closed) startCamera(st, width, height, useLogicalParent = false)
                }, 90L)
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                mainHandler.post { applyCenterCropTransform(width, height) }
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = true
            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
        }
        if (tv.isAvailable && tv.surfaceTexture != null) {
            val st = tv.surfaceTexture!!
            val w = tv.width
            val h = tv.height
            bgHandler.postDelayed({
                if (!closed) startCamera(st, w, h, useLogicalParent = false)
            }, 90L)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startCamera(
        surfaceTexture: SurfaceTexture,
        viewW: Int,
        viewH: Int,
        useLogicalParent: Boolean
    ) {
        if (closed) return
        val openId = if (useLogicalParent && logicalParentId != null) logicalParentId else directWideId
        activePhysicalId = if (useLogicalParent && logicalParentId != null) directWideId else null

        try {
            val wideChars = cameraManager.getCameraCharacteristics(directWideId)
            sensorOrientation = wideChars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            activeArraySize = wideChars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                wideChars.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)?.let { range ->
                    minHwZoom = range.lower
                    maxHwZoom = range.upper.coerceAtLeast(1.0f)
                }
            } else {
                minHwZoom = 1.0f
                maxHwZoom = (wideChars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 2.0f)
                    .coerceAtLeast(1.0f)
            }

            val map = wideChars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val jpegSizes = map?.getOutputSizes(ImageFormat.JPEG)?.toList().orEmpty()
            val bestJpeg = jpegSizes
                .filter { it.width >= it.height && abs((it.width.toFloat() / it.height) - (4f / 3f)) < 0.12f }
                .maxByOrNull { it.width.toLong() * it.height.toLong() }
                ?: jpegSizes.maxByOrNull { it.width.toLong() * it.height.toLong() }
                ?: Size(1920, 1440)

            val prevSizes = map?.getOutputSizes(SurfaceTexture::class.java)?.toList().orEmpty()
            previewSize = prevSizes
                .filter { it.width in 640..1440 && it.width >= it.height }
                .minByOrNull { abs(it.width - 960) + abs((it.width.toFloat() / it.height) - (4f / 3f)) * 500f }
                ?: Size(1280, 960)

            val ranges = wideChars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            fpsRange = ranges?.filter { it.upper == 30 && it.lower in 5..20 }?.minByOrNull { it.lower }

            surfaceTexture.setDefaultBufferSize(previewSize.width, previewSize.height)
            mainHandler.post { applyCenterCropTransform(viewW, viewH) }

            previewSurface?.release()
            previewSurface = Surface(surfaceTexture)

            imageReader?.close()
            imageReader = ImageReader.newInstance(bestJpeg.width, bestJpeg.height, ImageFormat.JPEG, 2).apply {
                setOnImageAvailableListener({ reader ->
                    val img = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                    try {
                        val buffer = img.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        val outFile = pendingCaptureFile
                        val onOk = pendingCaptureSuccess
                        pendingCaptureFile = null
                        pendingCaptureSuccess = null
                        pendingCaptureError = null
                        if (outFile != null) {
                            FileOutputStream(outFile).use { it.write(bytes) }
                            mainHandler.post { onOk?.invoke() }
                        }
                    } catch (e: Exception) {
                        val onErr = pendingCaptureError
                        pendingCaptureFile = null
                        pendingCaptureSuccess = null
                        pendingCaptureError = null
                        mainHandler.post { onErr?.invoke(e.message ?: "保存失败") }
                    } finally {
                        img.close()
                    }
                }, bgHandler)
            }

            cameraManager.openCamera(openId, object : CameraDevice.StateCallback() {
                override fun onOpened(device: CameraDevice) {
                    if (closed) {
                        device.close()
                        return
                    }
                    cameraDevice = device
                    createSession(device)
                }

                override fun onDisconnected(device: CameraDevice) {
                    device.close()
                    if (cameraDevice === device) cameraDevice = null
                }

                override fun onError(device: CameraDevice, error: Int) {
                    device.close()
                    if (cameraDevice === device) cameraDevice = null
                    fallbackOrFail(surfaceTexture, viewW, viewH, "打开超广角失败(err=$error)")
                }
            }, bgHandler)
        } catch (e: Exception) {
            fallbackOrFail(surfaceTexture, viewW, viewH, e.message ?: "无法打开超广角")
        }
    }

    private fun fallbackOrFail(st: SurfaceTexture, viewW: Int, viewH: Int, reason: String) {
        if (closed) return
        if (!triedLogicalParent && logicalParentId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            triedLogicalParent = true
            bgHandler.post { startCamera(st, viewW, viewH, useLogicalParent = true) }
        } else {
            mainHandler.post { onError(reason) }
        }
    }

    @Suppress("DEPRECATION")
    private fun createSession(device: CameraDevice) {
        val pSurf = previewSurface ?: return
        val rSurf = imageReader?.surface ?: return
        try {
            val callback = object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    if (closed) {
                        session.close()
                        return
                    }
                    captureSession = session
                    updatePreviewRepeating()
                    mainHandler.post { onReady() }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    val tv = textureView
                    val st = tv?.surfaceTexture
                    if (st != null) {
                        fallbackOrFail(st, tv.width, tv.height, "超广角会话配置失败")
                    } else {
                        mainHandler.post { onError("超广角会话配置失败") }
                    }
                }
            }

            val physId = activePhysicalId
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val outPreview = OutputConfiguration(pSurf).apply {
                    if (physId != null) setPhysicalCameraId(physId)
                }
                val outCapture = OutputConfiguration(rSurf).apply {
                    if (physId != null) setPhysicalCameraId(physId)
                }
                val sessionConfig = SessionConfiguration(
                    SessionConfiguration.SESSION_REGULAR,
                    listOf(outPreview, outCapture),
                    bgExecutor,
                    callback
                )
                device.createCaptureSession(sessionConfig)
            } else {
                device.createCaptureSession(listOf(pSurf, rSurf), callback, bgHandler)
            }
        } catch (e: Exception) {
            mainHandler.post { onError(e.message ?: "超广角会话异常") }
        }
    }

    private fun applyZoomToBuilder(builder: CaptureRequest.Builder, zoom: Float) {
        val clamped = zoom.coerceIn(minHwZoom, maxHwZoom)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, clamped)
        } else {
            val rect = activeArraySize ?: return
            val cropW = (rect.width() / clamped).roundToInt().coerceAtLeast(1)
            val cropH = (rect.height() / clamped).roundToInt().coerceAtLeast(1)
            val cx = rect.centerX()
            val cy = rect.centerY()
            builder.set(
                CaptureRequest.SCALER_CROP_REGION,
                Rect(cx - cropW / 2, cy - cropH / 2, cx + cropW / 2, cy + cropH / 2)
            )
        }
    }

    private fun updatePreviewRepeating(meteringRect: MeteringRectangle? = null) {
        val device = cameraDevice ?: return
        val session = captureSession ?: return
        val pSurf = previewSurface ?: return
        try {
            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(pSurf)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                set(
                    CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                    CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                )
                fpsRange?.let { set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, it) }
                applyZoomToBuilder(this, currentHwZoom)
                if (meteringRect != null) {
                    set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(meteringRect))
                    set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(meteringRect))
                }
            }
            session.setRepeatingRequest(req.build(), null, bgHandler)
        } catch (_: Exception) {
        }
    }

    fun setHwZoomRatio(ratio: Float) {
        currentHwZoom = ratio.coerceIn(minHwZoom, maxHwZoom)
        bgHandler.post {
            if (!closed) updatePreviewRepeating()
        }
    }

    fun getCurrentHwZoom(): Float = currentHwZoom
    fun getMaxHwZoom(): Float = maxHwZoom

    fun triggerFocus(normX: Float, normY: Float) {
        val rect = activeArraySize ?: return
        bgHandler.post {
            if (closed) return@post
            val cx = (rect.left + normX.coerceIn(0f, 1f) * rect.width()).roundToInt()
            val cy = (rect.top + normY.coerceIn(0f, 1f) * rect.height()).roundToInt()
            val half = (minOf(rect.width(), rect.height()) * 0.08f).roundToInt().coerceAtLeast(32)
            val focusRect = MeteringRectangle(
                (cx - half).coerceAtLeast(rect.left),
                (cy - half).coerceAtLeast(rect.top),
                (half * 2).coerceAtMost(rect.width()),
                (half * 2).coerceAtMost(rect.height()),
                MeteringRectangle.METERING_WEIGHT_MAX - 1
            )
            updatePreviewRepeating(focusRect)
        }
    }

    fun takePicture(
        outputFile: File,
        targetRotation: Int,
        flashMode: Int,
        location: Location?,
        onSuccess: () -> Unit,
        onFail: (String) -> Unit
    ) {
        bgHandler.post {
            val device = cameraDevice
            val session = captureSession
            val rSurf = imageReader?.surface
            if (closed || device == null || session == null || rSurf == null) {
                mainHandler.post { onFail("超广角尚未就绪") }
                return@post
            }
            try {
                pendingCaptureFile = outputFile
                pendingCaptureSuccess = onSuccess
                pendingCaptureError = onFail

                val surfaceDeg = when (targetRotation) {
                    Surface.ROTATION_90 -> 90
                    Surface.ROTATION_180 -> 180
                    Surface.ROTATION_270 -> 270
                    else -> 0
                }
                val jpegOrientation = (sensorOrientation - surfaceDeg + 360) % 360

                val aeMode = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH
                    ImageCapture.FLASH_MODE_AUTO -> CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH
                    else -> CaptureRequest.CONTROL_AE_MODE_ON
                }

                val req = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                    addTarget(rSurf)
                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    set(CaptureRequest.CONTROL_AE_MODE, aeMode)
                    set(CaptureRequest.JPEG_QUALITY, 98.toByte())
                    set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation)
                    set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
                    set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY)
                    set(
                        CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE,
                        CameraMetadata.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                    )
                    if (location != null) {
                        set(CaptureRequest.JPEG_GPS_LOCATION, location)
                    }
                    applyZoomToBuilder(this, currentHwZoom)
                }
                session.capture(req.build(), null, bgHandler)
            } catch (e: Exception) {
                pendingCaptureFile = null
                pendingCaptureSuccess = null
                pendingCaptureError = null
                mainHandler.post { onFail(e.message ?: "超广角拍摄失败") }
            }
        }
    }

    private fun applyCenterCropTransform(viewW: Int, viewH: Int) {
        val tv = textureView ?: return
        if (viewW <= 0 || viewH <= 0) return
        val swapped = sensorOrientation == 90 || sensorOrientation == 270
        val srcW = if (swapped) previewSize.height else previewSize.width
        val srcH = if (swapped) previewSize.width else previewSize.height
        if (srcW <= 0 || srcH <= 0) return

        val srcAspect = srcW.toFloat() / srcH.toFloat()
        val viewAspect = viewW.toFloat() / viewH.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (srcAspect > viewAspect) {
            scaleX = srcAspect / viewAspect
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewAspect / srcAspect
        }
        val m = Matrix()
        m.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        tv.setTransform(m)
    }

    fun close() {
        if (closed) return
        closed = true
        bgHandler.post {
            try { captureSession?.close() } catch (_: Exception) {}
            try { cameraDevice?.close() } catch (_: Exception) {}
            try { imageReader?.close() } catch (_: Exception) {}
            try { previewSurface?.release() } catch (_: Exception) {}
            captureSession = null
            cameraDevice = null
            imageReader = null
            previewSurface = null
            bgThread.quitSafely()
        }
    }
}

package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object IntruderSelfieManager {

    private const val TAG = "IntruderSelfie"
    private const val DIR_NAME = "vault_intruders"
    private val isCapturing = AtomicBoolean(false)

    fun getIntruderDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun getIntruderPhotos(context: Context): List<File> {
        val dir = getIntruderDir(context)
        return runCatching {
            dir.listFiles()
                ?.filter { it.isFile && resolveSafeFile(dir, it.name) != null }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun deleteIntruderPhoto(context: Context, file: File): Boolean {
        val dir = getIntruderDir(context)
        val safe = resolveSafeFile(dir, file.name) ?: return false
        return if (safe.exists()) safe.delete() else false
    }

    fun clearAll(context: Context) {
        val dir = getIntruderDir(context)
        runCatching {
            dir.listFiles()?.forEach { file ->
                resolveSafeFile(dir, file.name)?.delete()
            }
        }
    }

    fun captureSilently(context: Context, lifecycleOwner: LifecycleOwner) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return
        if (!isCapturing.compareAndSet(false, true)) return

        val appContext = context.applicationContext
        val cameraProviderFuture = ProcessCameraProvider.getInstance(appContext)
        cameraProviderFuture.addListener({
            var cameraProvider: ProcessCameraProvider? = null
            try {
                cameraProvider = cameraProviderFuture.get()
                val selector = CameraSelector.DEFAULT_FRONT_CAMERA
                if (!cameraProvider.hasCamera(selector)) {
                    isCapturing.set(false)
                    return@addListener
                }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, imageCapture)

                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.getDefault()).format(Date())
                val dir = getIntruderDir(appContext)
                val photoFile = resolveSafeFile(dir, "INTRUDER_$timeStamp.jpg") ?: run {
                    cameraProvider.unbindAll()
                    isCapturing.set(false)
                    return@addListener
                }
                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(appContext),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            runCatching { cameraProvider.unbindAll() }
                            isCapturing.set(false)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e(TAG, "Capture failed: ${exception.message}")
                            runCatching { photoFile.delete() }
                            runCatching { cameraProvider.unbindAll() }
                            isCapturing.set(false)
                        }
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "Camera error: ${e.message}")
                runCatching { cameraProvider?.unbindAll() }
                isCapturing.set(false)
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private fun resolveSafeFile(baseDir: File, fileName: String): File? {
        if (fileName.isBlank() || fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) {
            return null
        }
        val base = baseDir.canonicalFile
        val target = File(base, fileName).canonicalFile
        return if (target.path.startsWith(base.path + File.separator)) target else null
    }
}

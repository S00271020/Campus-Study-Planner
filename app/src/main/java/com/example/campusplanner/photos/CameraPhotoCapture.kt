package com.example.campusplanner.photos

import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import java.io.File
import java.util.concurrent.Executor
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Adapts the CameraX callback so an abandoned capture file can be discarded. */
internal suspend fun ImageCapture.captureTo(file: File, executor: Executor): Unit =
    suspendCancellableCoroutine { continuation ->
        takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            executor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    continuation.resume(Unit) { _, _, _ -> discardCaptureFile(file) }
                }

                override fun onError(exception: ImageCaptureException) {
                    discardCaptureFile(file)
                    continuation.resumeWithException(exception)
                }
            }
        )
    }

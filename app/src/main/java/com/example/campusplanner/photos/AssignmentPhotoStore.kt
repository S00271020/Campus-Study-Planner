package com.example.campusplanner.photos

import android.graphics.BitmapFactory
import android.util.Log
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resolves app-owned photo names and prepares a fresh target for each capture. */
internal class AssignmentPhotoStore(private val directory: File) {
    fun resolve(name: String): File? =
        if (PHOTO_NAME.matches(name)) File(directory, name) else null

    suspend fun newCaptureFile(): File = withContext(Dispatchers.IO) {
        if (!directory.isDirectory && !directory.mkdirs() && !directory.isDirectory) {
            throw IOException("Could not create photo directory")
        }
        File(directory, "photo-${UUID.randomUUID()}.jpg")
    }

    suspend fun hasCapture(name: String): Boolean = withContext(Dispatchers.IO) {
        val file = resolve(name) ?: return@withContext false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        bounds.outWidth > 0 && bounds.outHeight > 0 && bounds.outMimeType == "image/jpeg"
    }

    suspend fun discard(name: String?) = withContext(Dispatchers.IO) {
        val file = name?.let(::resolve) ?: return@withContext
        discardCaptureFile(file)
    }

    private companion object {
        val PHOTO_NAME = Regex("photo-[0-9a-f-]{36}\\.jpg")
    }
}

// Camera callbacks can still finish as the capture screen is being disposed.
internal fun discardCaptureFile(file: File) {
    try {
        if (!file.delete() && file.exists()) Log.w("AssignmentPhotos", "Could not remove photo file")
    } catch (error: SecurityException) {
        Log.w("AssignmentPhotos", "Could not remove photo file", error)
    }
}

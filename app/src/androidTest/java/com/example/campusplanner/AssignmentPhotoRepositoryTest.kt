package com.example.campusplanner

import android.graphics.Bitmap
import androidx.exifinterface.media.ExifInterface
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.campusplanner.data.Assignment
import com.example.campusplanner.data.PlannerDatabase
import com.example.campusplanner.data.PlannerRepository
import com.example.campusplanner.photos.AssignmentPhotoStore
import com.example.campusplanner.photos.loadAssignmentPhoto
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AssignmentPhotoRepositoryTest {
    private lateinit var directory: File
    private lateinit var database: PlannerDatabase
    private lateinit var store: AssignmentPhotoStore
    private lateinit var repository: PlannerRepository

    @Before
    fun openPlanner() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        directory = Files.createTempDirectory(context.cacheDir.toPath(), "photo-test-").toFile()
        store = AssignmentPhotoStore(directory)
        database = Room.inMemoryDatabaseBuilder(context, PlannerDatabase::class.java).build()
        repository = PlannerRepository(database.plannerDao(), store)
    }

    @After
    fun closePlanner() {
        database.close()
        directory.deleteRecursively()
    }

    @Test
    fun failedReplacementPreservesOldPhotoAndSuccessfulWritesCleanUp() = runBlocking {
        repository.saveModule(null, "Data modelling")
        val module = repository.modules.first().single()
        repository.saveAssignment(null, Assignment(
            moduleId = module.id,
            title = "Lab notes",
            description = null,
            dueEpochDay = 21_000,
            completed = false
        ))
        val id = repository.assignments.first().single().id
        val first = captureJpeg()
        assertTrue(repository.replaceAssignmentPhoto(id, first.name))
        assertEquals(first.name, repository.assignments.first().single().photoPath)

        val corrupt = store.newCaptureFile().apply { writeText("incomplete capture") }
        assertFalse(repository.replaceAssignmentPhoto(id, corrupt.name))
        assertFalse(corrupt.exists())
        assertTrue(first.exists())
        assertEquals(first.name, repository.assignments.first().single().photoPath)

        val second = captureJpeg()
        assertTrue(repository.replaceAssignmentPhoto(id, second.name))
        assertFalse(first.exists())
        assertEquals(second.name, repository.assignments.first().single().photoPath)
        assertTrue(repository.replaceAssignmentPhoto(id, null))
        assertNull(repository.assignments.first().single().photoPath)
        assertFalse(second.exists())

        val attached = captureJpeg()
        assertTrue(repository.replaceAssignmentPhoto(id, attached.name))
        assertTrue(repository.deleteAssignment(id))
        assertFalse(attached.exists())

        val lateCapture = captureJpeg()
        assertFalse(repository.replaceAssignmentPhoto(id, lateCapture.name))
        assertFalse(lateCapture.exists())
    }

    @Test
    fun previewRespectsExifRotation() = runBlocking {
        val file = captureJpeg()
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        val bitmap = requireNotNull(loadAssignmentPhoto(file))
        try {
            assertEquals(2, bitmap.width)
            assertEquals(4, bitmap.height)
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun captureJpeg(): File {
        val file = store.newCaptureFile()
        val bitmap = Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888)
        try {
            file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        } finally {
            bitmap.recycle()
        }
        return file
    }
}

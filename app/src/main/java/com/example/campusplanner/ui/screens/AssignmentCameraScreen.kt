package com.example.campusplanner.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.campusplanner.R
import com.example.campusplanner.photos.AssignmentPhotoStore
import com.example.campusplanner.photos.captureTo
import com.example.campusplanner.state.WriteState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

@Composable
internal fun AssignmentCameraScreen(
    store: AssignmentPhotoStore,
    write: WriteState,
    onCaptured: (String) -> Unit,
    clearWrite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val hasCamera = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    var permitted by remember(context) { mutableStateOf(hasCameraPermission(context)) }
    var askedForPermission by rememberSaveable { mutableStateOf(false) }
    var takingPhoto by remember { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val cancel: () -> Unit = { if (!takingPhoto) onBack() }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permitted = granted
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permitted = hasCameraPermission(context)
    }
    ObserveWrite(submitted, write, cancel) {
        submitted = false
        onBack()
    }

    PlannerScreen(title = stringResource(R.string.assignment_camera)) {
        when {
            !hasCamera -> Text(stringResource(R.string.camera_unavailable))
            !permitted -> {
                Text(stringResource(R.string.camera_permission_needed))
                Action(
                    if (askedForPermission) R.string.camera_permission_settings else R.string.camera_permission_allow,
                    onClick = {
                        if (askedForPermission) {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(Uri.fromParts("package", context.packageName, null))
                            )
                        } else {
                            askedForPermission = true
                            requestPermission.launch(Manifest.permission.CAMERA)
                        }
                    }
                )
            }
            else -> CameraPreview(
                store = store,
                saving = write == WriteState.Saving,
                takingPhoto = takingPhoto,
                onTakingPhoto = { takingPhoto = it },
                onCaptured = { name ->
                    submitted = true
                    onCaptured(name)
                },
                clearWrite = clearWrite
            )
        }
        WriteFeedback(write)
        TextButton(enabled = !takingPhoto && write != WriteState.Saving, onClick = cancel) {
            Text(stringResource(R.string.cancel))
        }
    }
}

@Composable
private fun CameraPreview(
    store: AssignmentPhotoStore,
    saving: Boolean,
    takingPhoto: Boolean,
    onTakingPhoto: (Boolean) -> Unit,
    onCaptured: (String) -> Unit,
    clearWrite: () -> Unit
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val view = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<Int?>(null) }
    var captureError by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(owner, view, attempt) {
        cameraError = null
        captureError = false
        var provider: ProcessCameraProvider? = null
        var preview: Preview? = null
        var imageCapture: ImageCapture? = null
        try {
            provider = ProcessCameraProvider.awaitInstance(context.applicationContext)
            val selector = when {
                provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> {
                    cameraError = R.string.camera_unavailable
                    return@LaunchedEffect
                }
            }
            preview = Preview.Builder().build().apply { setSurfaceProvider(view.surfaceProvider) }
            imageCapture = ImageCapture.Builder().build()
            provider.bindToLifecycle(owner, selector, preview, imageCapture)
            capture = imageCapture
            awaitCancellation()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("AssignmentCamera", "Could not start camera", error)
            cameraError = R.string.error_camera_start
        } finally {
            // Release just these use cases when this destination leaves composition.
            val boundPreview = preview
            val boundCapture = imageCapture
            if (boundPreview != null && boundCapture != null) provider?.unbind(boundPreview, boundCapture)
            capture = null
        }
    }

    val error = cameraError
    if (error != null) {
        Text(stringResource(error), color = MaterialTheme.colorScheme.error)
        Action(R.string.retry_camera, { attempt++ })
        return
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { view },
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(4f / 3f)
        )
    }
    if (capture == null) Text(stringResource(R.string.camera_loading))
    if (captureError) Text(stringResource(R.string.error_camera_capture), color = MaterialTheme.colorScheme.error)

    Action(
        if (takingPhoto) R.string.taking_assignment_photo else R.string.take_assignment_photo,
        enabled = capture != null && !takingPhoto && !saving,
        onClick = {
            val camera = capture ?: return@Action
            onTakingPhoto(true)
            clearWrite()
            captureError = false
            scope.launch {
                try {
                    view.display?.let { camera.targetRotation = it.rotation }
                    val file = store.newCaptureFile()
                    camera.captureTo(file, ContextCompat.getMainExecutor(context))
                    onCaptured(file.name)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w("AssignmentCamera", "Could not capture photo", error)
                    captureError = true
                } finally {
                    onTakingPhoto(false)
                }
            }
        }
    )
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

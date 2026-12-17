package com.example.campusplanner.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.campusplanner.R
import com.example.campusplanner.photos.AssignmentPhotoStore
import com.example.campusplanner.photos.loadAssignmentPhoto

@Composable
internal fun AssignmentPhotoContent(
    photoName: String?,
    store: AssignmentPhotoStore,
    saving: Boolean,
    onOpenCamera: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Text(stringResource(R.string.assignment_photo), style = MaterialTheme.typography.titleMedium)
    if (photoName == null) {
        Text(stringResource(R.string.no_assignment_photo))
    } else {
        key(photoName) { SavedPhoto(photoName, store) }
    }
    Action(
        if (photoName == null) R.string.add_assignment_photo else R.string.replace_assignment_photo,
        onOpenCamera,
        enabled = !saving
    )
    if (photoName != null) {
        TextButton(onClick = onRemovePhoto, enabled = !saving) {
            Text(stringResource(R.string.remove_assignment_photo))
        }
    }
}

private sealed interface PhotoPreviewState {
    data object Loading : PhotoPreviewState
    data object Missing : PhotoPreviewState
    data class Ready(val bitmap: Bitmap) : PhotoPreviewState
}

@Composable
private fun SavedPhoto(name: String, store: AssignmentPhotoStore) {
    val state by produceState<PhotoPreviewState>(PhotoPreviewState.Loading, name, store) {
        val bitmap = store.resolve(name)?.let { loadAssignmentPhoto(it) }
        value = if (bitmap == null) PhotoPreviewState.Missing else PhotoPreviewState.Ready(bitmap)
    }
    when (val preview = state) {
        PhotoPreviewState.Loading -> Text(stringResource(R.string.loading_assignment_photo))
        PhotoPreviewState.Missing -> Text(stringResource(R.string.error_photo_missing))
        is PhotoPreviewState.Ready -> Image(
            bitmap = preview.bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.assignment_photo_description),
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            contentScale = ContentScale.Fit
        )
    }
}

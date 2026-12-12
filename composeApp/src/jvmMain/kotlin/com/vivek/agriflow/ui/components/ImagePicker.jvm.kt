package com.vivek.agriflow.ui.components

import androidx.compose.runtime.Composable

@Composable
actual fun ImagePicker(
    onImagePicked: (String) -> Unit,
    content: @Composable (onCameraClick: () -> Unit, onGalleryClick: () -> Unit) -> Unit,
) {
    // Desktop — no camera, gallery could use JFileChooser but not critical
    content(
        { /* Not available on desktop */ }, // onCameraClick
        { /* TODO: JFileChooser */ }, // onGalleryClick
    )
}

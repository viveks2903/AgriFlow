package com.vivek.agriflow.ui.components

import androidx.compose.runtime.Composable

@Composable
actual fun ImagePicker(
    onImagePicked: (String) -> Unit,
    content: @Composable (onCameraClick: () -> Unit, onGalleryClick: () -> Unit) -> Unit,
) {
    // Web — could use file input element but not critical for MVP
    content(
        { /* Not available on web */ }, // onCameraClick
        { /* TODO: HTML file input */ }, // onGalleryClick
    )
}

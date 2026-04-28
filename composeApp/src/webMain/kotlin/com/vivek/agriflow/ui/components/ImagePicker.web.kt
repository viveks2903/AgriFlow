package com.vivek.agriflow.ui.components

import androidx.compose.runtime.Composable

@Composable
actual fun ImagePicker(
    onImagePicked: (String) -> Unit,
    content: @Composable (onCameraClick: () -> Unit, onGalleryClick: () -> Unit) -> Unit,
) {
    // Web — could use file input element but not critical for MVP
    content(
        onCameraClick = { /* Not available on web */ },
        onGalleryClick = { /* TODO: HTML file input */ },
    )
}

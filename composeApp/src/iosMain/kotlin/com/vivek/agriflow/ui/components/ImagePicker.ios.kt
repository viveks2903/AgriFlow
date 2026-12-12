package com.vivek.agriflow.ui.components

import androidx.compose.runtime.Composable

@Composable
actual fun ImagePicker(
    onImagePicked: (String) -> Unit,
    content: @Composable (onCameraClick: () -> Unit, onGalleryClick: () -> Unit) -> Unit,
) {
    // iOS camera/gallery integration — to be implemented with UIImagePickerController
    content(
        { /* TODO: iOS camera */ }, // onCameraClick
        { /* TODO: iOS gallery */ }, // onGalleryClick
    )
}

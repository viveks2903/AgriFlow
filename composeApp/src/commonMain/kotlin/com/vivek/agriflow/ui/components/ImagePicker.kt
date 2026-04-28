package com.vivek.agriflow.ui.components

import androidx.compose.runtime.Composable

/**
 * Result from the image picker.
 * @param base64 Base64-encoded image data
 */
data class ImagePickResult(val base64: String)

/**
 * Platform image picker that provides camera and gallery access.
 *
 * @param onImagePicked Called with the base64-encoded image when the user picks one.
 * @param content Slot composable that receives two lambdas: onCameraClick and onGalleryClick.
 */
@Composable
expect fun ImagePicker(
    onImagePicked: (String) -> Unit,
    content: @Composable (onCameraClick: () -> Unit, onGalleryClick: () -> Unit) -> Unit,
)

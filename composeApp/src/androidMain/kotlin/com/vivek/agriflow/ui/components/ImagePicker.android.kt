package com.vivek.agriflow.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File

@Composable
actual fun ImagePicker(
    onImagePicked: (String) -> Unit,
    content: @Composable (onCameraClick: () -> Unit, onGalleryClick: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    fun preparePhotoUri(): Uri {
        val file = File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        ).also { photoUri = it }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val base64 = uriToBase64(context, it)
            if (base64 != null) onImagePicked(base64)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && photoUri != null) {
            val base64 = uriToBase64(context, photoUri!!)
            if (base64 != null) onImagePicked(base64)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture(
                context = context,
                photoUri = preparePhotoUri(),
                cameraLauncher = cameraLauncher,
                onLaunchFailed = { photoUri = null },
            )
        } else {
            photoUri = null
            Toast.makeText(context, "Camera permission is required to take a photo.", Toast.LENGTH_SHORT).show()
        }
    }

    content(
        {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCameraCapture(
                    context = context,
                    photoUri = preparePhotoUri(),
                    cameraLauncher = cameraLauncher,
                    onLaunchFailed = { photoUri = null },
                )
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        {
            galleryLauncher.launch("image/*")
        },
    )
}

private fun launchCameraCapture(
    context: Context,
    photoUri: Uri,
    cameraLauncher: ActivityResultLauncher<Uri>,
    onLaunchFailed: () -> Unit,
) {
    try {
        cameraLauncher.launch(photoUri)
    } catch (_: SecurityException) {
        onLaunchFailed()
        Toast.makeText(context, "Camera permission is unavailable. Please try again.", Toast.LENGTH_SHORT).show()
    }
}

private fun uriToBase64(context: android.content.Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(inputStream)
        inputStream.close()

        // Resize to max 800px to reduce upload size
        val maxDim = 800
        val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt(),
                (original.height * scale).toInt(),
                true,
            )
        } else original

        val outputStream = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        null
    }
}

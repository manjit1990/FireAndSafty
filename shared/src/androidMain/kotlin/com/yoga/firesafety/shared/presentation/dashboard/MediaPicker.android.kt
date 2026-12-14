package com.yoga.firesafety.shared.presentation.dashboard

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

private const val MAX_MEDIA_BYTES = 100L * 1024 * 1024

@Composable
actual fun rememberMediaPicker(
    target: MediaUploadTarget,
    onMediaSelected: (List<MediaItem>) -> Unit
): MediaPicker {
    val context = LocalContext.current
    val latestOnMediaSelected = rememberUpdatedState(onMediaSelected)
    val latestTarget = rememberUpdatedState(target)
    var tempUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraAction by rememberSaveable { mutableStateOf("") }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) tempUriString?.toUri()?.let { uri ->
            uploadAndroidMedia(context, uri, MediaType.PHOTO, latestTarget.value, latestOnMediaSelected.value)
        }
    }
    val cameraVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
        if (success) tempUriString?.toUri()?.let { uri ->
            uploadAndroidMedia(context, uri, MediaType.VIDEO, latestTarget.value, latestOnMediaSelected.value)
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        uris.forEach { uri ->
            val mediaType = if (context.contentResolver.getType(uri)?.startsWith("video/") == true) MediaType.VIDEO else MediaType.PHOTO
            uploadAndroidMedia(context, uri, mediaType, latestTarget.value, latestOnMediaSelected.value)
        }
    }

    fun launchPhotoCamera() {
        val file = createTempFile(context, ".jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        tempUriString = uri.toString()
        cameraPhotoLauncher.launch(uri)
    }

    fun launchVideoCamera() {
        val file = createTempFile(context, ".mp4")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        tempUriString = uri.toString()
        cameraVideoLauncher.launch(uri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            when (pendingCameraAction) {
                "photo" -> launchPhotoCamera()
                "video" -> launchVideoCamera()
            }
        }
        pendingCameraAction = ""
    }

    return remember(context) {
        object : MediaPicker {
            override fun pickPhoto(fromCamera: Boolean) {
                if (fromCamera) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        launchPhotoCamera()
                    } else {
                        pendingCameraAction = "photo"
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                } else {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }

            override fun pickVideo(fromCamera: Boolean) {
                if (fromCamera) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        launchVideoCamera()
                    } else {
                        pendingCameraAction = "video"
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                } else {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                }
            }
        }
    }
}

private fun uploadAndroidMedia(
    context: Context,
    sourceUri: Uri,
    type: MediaType,
    target: MediaUploadTarget,
    onUploaded: (List<MediaItem>) -> Unit
) {
    val userId = FirebaseAuth.getInstance().currentUser?.uid
    if (userId.isNullOrBlank()) {
        Toast.makeText(context, "Sign in again before attaching media.", Toast.LENGTH_LONG).show()
        return
    }

    val size = runCatching { context.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.use { it.length } ?: -1L }.getOrDefault(-1L)
    if (size >= MAX_MEDIA_BYTES) {
        Toast.makeText(context, "Choose a file smaller than 100 MB.", Toast.LENGTH_LONG).show()
        return
    }

    val uploadUri = if (type == MediaType.PHOTO) preparePhoto(context, sourceUri) else sourceUri
    if (uploadUri == null) {
        Toast.makeText(context, "Unable to read this photo. Choose another image.", Toast.LENGTH_LONG).show()
        return
    }

    val thumbnail = getThumbnail(context, sourceUri, type)
    val extension = if (type == MediaType.PHOTO) "jpg" else "mp4"
    val objectPath = target.objectPath(userId, "${UUID.randomUUID()}.$extension")
    Toast.makeText(context, "Uploading attachment…", Toast.LENGTH_SHORT).show()
    val reference = FirebaseStorage.getInstance().reference.child(objectPath)
    reference.putFile(uploadUri)
        .addOnSuccessListener {
            reference.downloadUrl
                .addOnSuccessListener { url -> onUploaded(listOf(MediaItem(url.toString(), type, thumbnail))) }
                .addOnFailureListener { error ->
                    Toast.makeText(context, "Unable to get the media link: ${error.localizedMessage ?: "upload failed"}", Toast.LENGTH_LONG).show()
                }
        }
        .addOnFailureListener { error ->
            Toast.makeText(context, "Unable to upload media: ${error.localizedMessage ?: "check your connection"}", Toast.LENGTH_LONG).show()
        }
}

private fun preparePhoto(context: Context, uri: Uri): Uri? = runCatching {
    val bitmap = context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) ?: return null
    val maxDimension = 2048
    val scale = minOf(1f, maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height))
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else bitmap
    val output = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
    if (scaled !== bitmap) scaled.recycle()
    bitmap.recycle()
    val file = File.createTempFile("media_upload_", ".jpg", context.cacheDir)
    file.writeBytes(output.toByteArray())
    Uri.fromFile(file)
}.getOrNull()

private fun createTempFile(context: Context, extension: String): File {
    val directory = context.externalCacheDir ?: context.cacheDir
    return File.createTempFile("capture_", extension, directory)
}

private fun getThumbnail(context: Context, uri: Uri, type: MediaType): ImageBitmap? = runCatching {
    val bitmap = if (type == MediaType.VIDEO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) context.contentResolver.loadThumbnail(uri, Size(512, 512), null) else null
    } else {
        context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
    }
    bitmap?.asImageBitmap()
}.getOrNull()

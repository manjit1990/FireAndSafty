package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.storage.File
import dev.gitlive.firebase.storage.storage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import platform.Foundation.NSFileManager
import platform.Foundation.NSUUID
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerMediaType
import platform.UIKit.UIImagePickerControllerMediaURL
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

// UIKit picker delegates are weakly held by their view controllers.
private var activePickerDelegate: NSObject? = null

@Composable
actual fun rememberMediaPicker(
    target: MediaUploadTarget,
    onMediaSelected: (List<MediaItem>) -> Unit
): MediaPicker {
    val latestTarget = rememberUpdatedState(target)
    val latestOnMediaSelected = rememberUpdatedState(onMediaSelected)
    val scope = rememberCoroutineScope()
    return remember(scope) {
        object : MediaPicker {
            override fun pickPhoto(fromCamera: Boolean) {
                val presenter = currentPresenter() ?: return
                if (fromCamera) openCamera(presenter, false, scope, latestTarget.value, latestOnMediaSelected.value)
                else openGallery(presenter, false, scope, latestTarget.value, latestOnMediaSelected.value)
            }

            override fun pickVideo(fromCamera: Boolean) {
                val presenter = currentPresenter() ?: return
                if (fromCamera) openCamera(presenter, true, scope, latestTarget.value, latestOnMediaSelected.value)
                else openGallery(presenter, true, scope, latestTarget.value, latestOnMediaSelected.value)
            }
        }
    }
}

private fun currentPresenter(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) controller = controller?.presentedViewController
    return controller
}

@OptIn(ExperimentalForeignApi::class)
private fun openCamera(
    rootViewController: UIViewController,
    isVideo: Boolean,
    scope: CoroutineScope,
    target: MediaUploadTarget,
    onMediaSelected: (List<MediaItem>) -> Unit
) {
    if (!UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)) return

    val pickerDelegate = object : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
        override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
            val mediaType = didFinishPickingMediaWithInfo[UIImagePickerControllerMediaType] as? String
            val selected = if (mediaType == "public.movie") {
                val url = didFinishPickingMediaWithInfo[UIImagePickerControllerMediaURL] as? NSURL
                url?.let { copyToCache(it, ".mov") }?.let { it to MediaType.VIDEO }
            } else {
                val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                image?.let { savePhotoToCache(it) }?.let { it to MediaType.PHOTO }
            }
            selected?.let { (url, type) -> uploadIosMedia(url, type, target, scope, onMediaSelected) }
            picker.dismissViewControllerAnimated(true, completion = null)
            activePickerDelegate = null
        }

        override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
            picker.dismissViewControllerAnimated(true, completion = null)
            activePickerDelegate = null
        }
    }

    val picker = UIImagePickerController().apply {
        sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        mediaTypes = if (isVideo) listOf("public.movie") else listOf("public.image")
        delegate = pickerDelegate
    }
    activePickerDelegate = pickerDelegate
    rootViewController.presentViewController(picker, animated = true, completion = null)
}

@OptIn(ExperimentalForeignApi::class)
private fun openGallery(
    rootViewController: UIViewController,
    isVideo: Boolean,
    scope: CoroutineScope,
    target: MediaUploadTarget,
    onMediaSelected: (List<MediaItem>) -> Unit
) {
    val configuration = PHPickerConfiguration().apply {
        filter = if (isVideo) PHPickerFilter.videosFilter else PHPickerFilter.imagesFilter
        selectionLimit = 10
    }
    val delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
        override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
            val mediaType = if (isVideo) MediaType.VIDEO else MediaType.PHOTO
            val fallbackExtension = if (isVideo) "mov" else "jpg"
            val typeIdentifier = if (isVideo) "public.movie" else "public.image"
            didFinishPicking.forEach { result ->
                val provider = (result as? PHPickerResult)?.itemProvider ?: return@forEach
                provider.loadFileRepresentationForTypeIdentifier(typeIdentifier) { sourceUrl, _ ->
                    if (sourceUrl != null) {
                        val extension = sourceUrl.path?.substringAfterLast('.', fallbackExtension)?.takeIf { it.isNotBlank() } ?: fallbackExtension
                        copyToCache(sourceUrl, ".$extension")?.let { localUrl ->
                            dispatch_async(dispatch_get_main_queue()) {
                                uploadIosMedia(localUrl, mediaType, target, scope, onMediaSelected)
                            }
                        }
                    }
                }
            }
            picker.dismissViewControllerAnimated(true, completion = null)
            activePickerDelegate = null
        }
    }
    val picker = PHPickerViewController(configuration).apply { delegate = delegate }
    activePickerDelegate = delegate
    rootViewController.presentViewController(picker, animated = true, completion = null)
}

private fun uploadIosMedia(
    localUrl: String,
    type: MediaType,
    target: MediaUploadTarget,
    scope: CoroutineScope,
    onMediaSelected: (List<MediaItem>) -> Unit
) {
    val userId = Firebase.auth.currentUser?.uid
    if (userId.isNullOrBlank()) return
    scope.launch(Dispatchers.Main) {
        runCatching {
            val extension = if (type == MediaType.PHOTO) "jpg" else localUrl.substringAfterLast('.').substringBefore('?')
            val objectPath = target.objectPath(userId, "${NSUUID().UUIDString}.$extension")
            val reference = Firebase.storage.reference(objectPath)
            val fileUrl = NSURL.URLWithString(localUrl) ?: error("Invalid local media file")
            reference.putFile(File(fileUrl))
            val downloadUrl = reference.getDownloadUrl()
            onMediaSelected(listOf(MediaItem(downloadUrl, type)))
        }.onFailure { error ->
            println("Unable to upload iOS media: ${error.message}")
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun savePhotoToCache(image: UIImage): String? {
    val data = UIImageJPEGRepresentation(image, 0.85) ?: return null
    val path = NSTemporaryDirectory() + "inspection_${NSUUID().UUIDString}.jpg"
    if (!data.writeToFile(path, atomically = true)) return null
    return NSURL.fileURLWithPath(path).absoluteString
}

@OptIn(ExperimentalForeignApi::class)
private fun copyToCache(sourceUrl: NSURL, extension: String): String? {
    val sourcePath = sourceUrl.path ?: return null
    val destinationPath = NSTemporaryDirectory() + "inspection_${NSUUID().UUIDString}$extension"
    val copied = NSFileManager.defaultManager.copyItemAtPath(sourcePath, toPath = destinationPath, error = null)
    return if (copied) NSURL.fileURLWithPath(destinationPath).absoluteString else null
}

package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.storage.storage
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLInputElement
import org.w3c.files.File
import kotlin.js.unsafeCast

@Composable
actual fun rememberMediaPicker(target: MediaUploadTarget, onMediaSelected: (List<MediaItem>) -> Unit): MediaPicker {
    val latestOnMediaSelected = rememberUpdatedState(onMediaSelected)
    val latestTarget = rememberUpdatedState(target)
    val scope = rememberCoroutineScope()

    return remember(scope) {
        object : MediaPicker {
            override fun pickPhoto(fromCamera: Boolean) = selectMedia(
                fromCamera = fromCamera,
                isVideo = false,
                scope = scope,
                target = latestTarget.value,
                onMediaSelected = { latestOnMediaSelected.value(it) }
            )

            override fun pickVideo(fromCamera: Boolean) = selectMedia(
                fromCamera = fromCamera,
                isVideo = true,
                scope = scope,
                target = latestTarget.value,
                onMediaSelected = { latestOnMediaSelected.value(it) }
            )
        }
    }
}

private fun selectMedia(
    fromCamera: Boolean,
    isVideo: Boolean,
    scope: kotlinx.coroutines.CoroutineScope,
    target: MediaUploadTarget,
    onMediaSelected: (List<MediaItem>) -> Unit
) {
    val input = document.createElement("input") as HTMLInputElement
    input.type = "file"
    input.accept = if (isVideo) "video/*" else "image/*"
    input.multiple = !fromCamera
    if (fromCamera) input.setAttribute("capture", "environment")
    input.style.display = "none"
    document.body?.appendChild(input)

    input.addEventListener("change", {
        val files = input.files
        val selected = if (files == null) emptyList() else {
            (0 until minOf(files.length, 10)).mapNotNull { files.item(it) }
        }
        input.parentNode?.removeChild(input)
        if (selected.isEmpty()) return@addEventListener

        scope.launch {
            WebMediaUploadOverlay.begin()
            try {
                val userId = Firebase.auth.currentUser?.uid
                if (userId.isNullOrBlank()) {
                    window.alert("Sign in again before attaching media.")
                    return@launch
                }

                selected.forEachIndexed { index, file ->
                    val browserFile = file.unsafeCast<File>()
                    val mimeType = browserFile.type.lowercase()
                    val mediaType = when {
                        isVideo && mimeType.startsWith("video/") -> MediaType.VIDEO
                        !isVideo && mimeType.startsWith("image/") -> MediaType.PHOTO
                        else -> {
                            window.alert("${browserFile.name} is not a supported ${if (isVideo) "video" else "image"}.")
                            return@forEachIndexed
                        }
                    }

                    if ((browserFile.asDynamic().size as Double) >= MAX_MEDIA_BYTES.toDouble()) {
                        window.alert("${browserFile.name} is too large. Choose a file smaller than 100 MB.")
                        return@forEachIndexed
                    }

                    try {
                        val safeName = browserFile.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val uploadId = js("Date.now().toString(36) + '-' + Math.random().toString(36).slice(2)") as String
                        val reference = Firebase.storage.reference(
                            target.objectPath(userId, "$uploadId-$index-$safeName")
                        )
                        reference.putFile(browserFile)
                        onMediaSelected(listOf(MediaItem(reference.getDownloadUrl(), mediaType)))
                    } catch (error: Throwable) {
                        window.alert("Unable to upload ${browserFile.name}: ${error.message ?: "check your connection and Storage access"}")
                    }
                }
            } finally {
                WebMediaUploadOverlay.finish()
            }
        }
    })
    input.addEventListener("cancel", { input.parentNode?.removeChild(input) })
    input.click()
}

private object WebMediaUploadOverlay {
    fun begin() {
        val overlay = document.createElement("div")
        overlay.textContent = "Uploading attachments…"
        overlay.setAttribute("role", "status")
        overlay.setAttribute("aria-live", "polite")
        overlay.setAttribute(
            "style",
            "position:fixed;inset:0;z-index:2147483647;display:flex;align-items:center;justify-content:center;" +
                "background:rgba(11,30,54,.72);color:white;font:600 16px sans-serif;pointer-events:auto;"
        )
        overlay.id = OVERLAY_ID
        document.body?.appendChild(overlay)
    }

    fun finish() {
        document.getElementById(OVERLAY_ID)?.let { overlay ->
            overlay.parentNode?.removeChild(overlay)
        }
    }

    private const val OVERLAY_ID = "firesafety-media-upload-status"
}

private const val MAX_MEDIA_BYTES = 100 * 1024 * 1024

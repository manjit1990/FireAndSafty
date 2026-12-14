package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.runtime.Composable

@Composable
expect fun rememberMediaPicker(
    target: MediaUploadTarget,
    onMediaSelected: (List<MediaItem>) -> Unit
): MediaPicker

sealed interface MediaUploadTarget {
    data class WorkOrder(val orderId: String) : MediaUploadTarget
    data class Message(val messageId: String) : MediaUploadTarget

    fun objectPath(userId: String, fileName: String): String = when (this) {
        is WorkOrder -> "workOrderMedia/$orderId/$userId/$fileName"
        is Message -> "messageMedia/$messageId/$userId/$fileName"
    }
}

interface MediaPicker {
    fun pickPhoto(fromCamera: Boolean)
    fun pickVideo(fromCamera: Boolean)
}

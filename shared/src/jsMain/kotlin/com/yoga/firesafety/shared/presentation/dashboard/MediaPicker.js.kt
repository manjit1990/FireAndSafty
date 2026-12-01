package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberMediaPicker(
    onMediaSelected: (List<MediaItem>) -> Unit
): MediaPicker = remember {
    object : MediaPicker {
        override fun pickPhoto(fromCamera: Boolean) {}
        override fun pickVideo(fromCamera: Boolean) {}
    }
}

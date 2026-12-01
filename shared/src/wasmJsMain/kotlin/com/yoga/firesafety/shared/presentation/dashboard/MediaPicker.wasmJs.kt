package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.runtime.Composable

@Composable
actual fun MediaPicker(
    onMediaSelected: (List<String>) -> Unit,
    maxItems: Int,
    allowVideo: Boolean,
    content: @Composable (onClick: () -> Unit) -> Unit
) {
    content {
        // Web media selection action
    }
}

package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.yoga.firesafety.shared.domain.model.WorkOrder

@Composable
actual fun MapView(
    modifier: Modifier,
    workOrders: List<WorkOrder>,
    selectedWorkOrder: WorkOrder?,
    onWorkOrderClick: (WorkOrder) -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize().background(Color.LightGray),
        contentAlignment = Alignment.Center
    ) {
        Text("Map View (Web Target)")
    }
}

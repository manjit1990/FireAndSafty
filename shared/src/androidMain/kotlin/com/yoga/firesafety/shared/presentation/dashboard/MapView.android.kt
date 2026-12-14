package com.yoga.firesafety.shared.presentation.dashboard

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.yoga.firesafety.shared.domain.model.WorkOrder

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun MapView(modifier: Modifier, workOrders: List<WorkOrder>) {
    val context = LocalContext.current
    val locations = remember(workOrders) {
        workOrders.mapNotNull { order ->
            val latitude = order.latitude
            val longitude = order.longitude
            if (latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                order to LatLng(latitude, longitude)
            } else null
        }
    }

    if (locations.isEmpty()) {
        Box(modifier.fillMaxSize().background(Color(0xFFF1F5F9)), contentAlignment = Alignment.Center) {
            Text(
                "No site coordinates provided. Add latitude and longitude to a work order to show it here.",
                modifier = Modifier.align(Alignment.Center),
                color = Color(0xFF475569),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val playServicesStatus = remember {
        try {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        } catch (_: Exception) {
            ConnectionResult.SERVICE_MISSING
        }
    }

    if (playServicesStatus == ConnectionResult.SUCCESS) {
        val cameraPositionState = rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(locations.first().second, 11f)
        }

        GoogleMap(modifier = modifier.fillMaxSize(), cameraPositionState = cameraPositionState) {
            locations.forEach { (order, coordinate) ->
                Marker(
                    state = MarkerState(position = coordinate),
                    title = order.buildingName,
                    snippet = order.address
                )
            }
        }
    } else {
        val htmlContent = remember(locations) {
            val markers = locations.joinToString(",") { (order, coordinate) ->
                val title = order.buildingName.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
                val address = order.address.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
                "addMarker(${coordinate.latitude}, ${coordinate.longitude}, '$title', '$address');"
            }
            val center = locations.first().second
            """
            <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
            <style>html,body,#map{margin:0;padding:0;width:100%;height:100%;background:#e5e7eb}</style>
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script></head><body><div id="map"></div><script>
            const map=L.map('map').setView([${center.latitude},${center.longitude}],11);
            L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19}).addTo(map);
            const group=L.featureGroup().addTo(map);
            function addMarker(lat,lon,title,address){L.marker([lat,lon]).addTo(group).bindPopup('<b>'+title+'</b><br>'+address);}
            $markers
            if(group.getLayers().length>1)map.fitBounds(group.getBounds().pad(0.2));
            </script></body></html>
            """.trimIndent()
        }

        AndroidView(
            modifier = modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    loadDataWithBaseURL("https://openstreetmap.org", htmlContent, "text/html", "UTF-8", null)
                }
            },
            update = { it.loadDataWithBaseURL("https://openstreetmap.org", htmlContent, "text/html", "UTF-8", null) }
        )
    }
}

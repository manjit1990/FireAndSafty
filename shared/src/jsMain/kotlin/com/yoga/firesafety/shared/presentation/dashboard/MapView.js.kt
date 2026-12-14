package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import com.yoga.firesafety.shared.domain.model.WorkOrder
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLIFrameElement

@Composable
actual fun MapView(modifier: Modifier, workOrders: List<WorkOrder>) {
    val density = LocalDensity.current
    val mapOverlay = remember { BrowserMapOverlay() }
    val html = remember(workOrders) { mapDocument(workOrders) }

    DisposableEffect(mapOverlay) {
        mapOverlay.mount()
        onDispose { mapOverlay.dispose() }
    }
    SideEffect { mapOverlay.setDocument(html) }

    Box(
        modifier = modifier.fillMaxSize().onGloballyPositioned { coordinates ->
            val position = coordinates.positionInWindow()
            val scale = density.density
            val width = coordinates.size.width / scale
            val height = coordinates.size.height / scale
            val fillsViewport = width.toDouble() >= window.innerWidth * 0.9 &&
                height.toDouble() >= window.innerHeight * 0.85
            val topInset = if (fillsViewport) FULL_SCREEN_TOP_INSET else 0f
            val bottomInset = if (fillsViewport) 0f else minOf(MAP_OVERLAY_RESERVED_HEIGHT, height * 0.3f)
            mapOverlay.setBounds(
                left = position.x / scale,
                top = position.y / scale + topInset,
                width = width,
                height = (height - topInset - bottomInset).coerceAtLeast(0f)
            )
        }
    )
}

private class BrowserMapOverlay {
    private var frame: HTMLIFrameElement? = null
    private var lastDocument: String? = null

    fun mount() {
        if (frame != null) return
        val element = document.createElement("iframe") as HTMLIFrameElement
        element.title = "Work order map"
        element.setAttribute("aria-label", "Interactive work order map")
        element.style.position = "fixed"
        element.style.zIndex = "2147483000"
        element.style.border = "0"
        element.style.backgroundColor = "#e5e3df"
        element.style.setProperty("pointer-events", "auto")
        element.style.setProperty("overflow", "hidden")
        frame = element
        document.body?.appendChild(element)
        lastDocument?.let { element.asDynamic().srcdoc = it }
    }

    fun setDocument(html: String) {
        lastDocument = html
        frame?.let { element ->
            if (element.asDynamic().__fireSafetyDocument != html) {
                element.asDynamic().__fireSafetyDocument = html
                element.asDynamic().srcdoc = html
            }
        }
    }

    fun setBounds(left: Float, top: Float, width: Float, height: Float) {
        val element = frame ?: return
        element.style.left = "${left}px"
        element.style.top = "${top}px"
        element.style.width = "${width}px"
        element.style.height = "${height}px"
        element.style.display = if (width > 0 && height > 0) "block" else "none"
    }

    fun dispose() {
        frame?.parentNode?.removeChild(frame!!)
        frame = null
    }
}

private fun mapDocument(workOrders: List<WorkOrder>): String {
    val markers = workOrders.mapNotNull { order ->
        val latitude = order.latitude ?: return@mapNotNull null
        val longitude = order.longitude ?: return@mapNotNull null
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return@mapNotNull null
        "{lat:$latitude,lng:$longitude,title:${jsonString(order.buildingName)},address:${jsonString(order.address)}}"
    }.joinToString(",")

    return """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
          <style>
            html, body, #map { width:100%; height:100%; margin:0; padding:0; background:#e5e3df; }
            body { font-family: sans-serif; }
          </style>
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        </head>
        <body>
          <div id="map" role="application" aria-label="Map of work orders"></div>
          <script>
            const markers = [$markers];
            if (markers.length === 0) {
              const message = document.createElement('div');
              message.textContent = 'No site coordinates provided. Add latitude and longitude to a work order to show it here.';
              message.style.cssText = 'font:16px sans-serif;color:#475569;padding:24px;text-align:center';
              document.body.replaceChildren(message);
            } else {
              const map = L.map('map', { zoomControl: true }).setView([markers[0].lat, markers[0].lng], 11);
              L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                maxZoom: 19,
                attribution: '&copy; OpenStreetMap contributors'
              }).addTo(map);
              const group = L.featureGroup().addTo(map);
              markers.forEach(item => {
                const marker = L.marker([item.lat, item.lng]).addTo(group);
                const popup = document.createElement('div');
                const title = document.createElement('strong');
                const address = document.createElement('div');
                title.textContent = item.title;
                address.textContent = item.address;
                popup.append(title, address);
                marker.bindPopup(popup);
              });
              if (markers.length > 1) map.fitBounds(group.getBounds().pad(0.2));
              window.addEventListener('resize', () => map.invalidateSize());
              setTimeout(() => map.invalidateSize(), 0);
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}

private const val FULL_SCREEN_TOP_INSET = 72f
private const val MAP_OVERLAY_RESERVED_HEIGHT = 144f

private fun jsonString(value: String): String = buildString {
    append('"')
    value.forEach { character ->
        when (character) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            '<' -> append("\\u003c")
            '\u2028' -> append("\\u2028")
            '\u2029' -> append("\\u2029")
            else -> append(character)
        }
    }
    append('"')
}

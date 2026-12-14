package com.yoga.firesafety.shared.presentation.dashboard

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
import androidx.compose.ui.interop.UIKitView
import com.yoga.firesafety.shared.domain.model.WorkOrder
import platform.WebKit.WKWebView

@Composable
actual fun MapView(modifier: Modifier, workOrders: List<WorkOrder>) {
    val locations = remember(workOrders) {
        workOrders.mapNotNull { order ->
            val latitude = order.latitude
            val longitude = order.longitude
            if (latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                Triple(order.buildingName, order.address, latitude to longitude)
            } else null
        }
    }

    if (locations.isEmpty()) {
        Box(modifier.fillMaxSize().background(Color(0xFFF1F5F9)), contentAlignment = Alignment.Center) {
            Text(
                "No site coordinates provided. Add latitude and longitude to a work order to show it here.",
                color = Color(0xFF475569),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val htmlContent = remember(locations) {
        val markers = locations.joinToString("\n") { (buildingName, address, point) ->
            val safeBuilding = buildingName.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
            val safeAddress = address.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
            "addMarker(${point.first}, ${point.second}, '$safeBuilding', '$safeAddress');"
        }
        val center = locations.first().third
        """
        <!doctype html><html><head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
          <style>html,body,#map{width:100%;height:100%;margin:0;padding:0;background:#e5e7eb}</style>
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        </head><body><div id="map" role="application" aria-label="Work order map"></div><script>
          const map=L.map('map',{zoomControl:true}).setView([${center.first},${center.second}],11);
          L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19}).addTo(map);
          const group=L.featureGroup().addTo(map);
          function addMarker(lat,lon,title,address){L.marker([lat,lon]).addTo(group).bindPopup('<b>'+title+'</b><br>'+address);}
          $markers
          if(group.getLayers().length>1)map.fitBounds(group.getBounds().pad(0.2));
        </script></body></html>
        """.trimIndent()
    }

    UIKitView(
        modifier = modifier,
        factory = { WKWebView().apply { loadHTMLString(htmlContent, baseURL = null) } },
        update = { it.loadHTMLString(htmlContent, baseURL = null) }
    )
}

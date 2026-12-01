package org.waterpurifier.app.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.location.Location
import com.google.android.gms.location.LocationServices
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LeafletMapPicker(
    initialLat: Double = 20.5937, // India Center
    initialLon: Double = 78.9629,
    onAddressPicked: (String, Double, Double) -> Unit
) {
    val context = LocalContext.current
    var lat by remember { mutableStateOf(initialLat) }
    var lon by remember { mutableStateOf(initialLon) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
             fusedLocationClient.lastLocation.addOnSuccessListener { loc: android.location.Location? ->
                 loc?.let {
                     lat = it.latitude
                     lon = it.longitude
                     webView?.loadUrl("javascript:updateMap(${it.latitude}, ${it.longitude})")
                 }
             }
        }
    }

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                body { margin: 0; padding: 0; }
                #map { height: 100vh; width: 100vw; }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script>
                var map = L.map('map').setView([$lat, $lon], 13);
                L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    attribution: '© OpenStreetMap'
                }).addTo(map);

                var marker = L.marker([$lat, $lon], {draggable: true}).addTo(map);

                function updateMap(newLat, newLon) {
                    map.setView([newLat, newLon], 16);
                    marker.setLatLng([newLat, newLon]);
                    Android.onLocationChanged(newLat, newLon);
                }

                marker.on('dragend', function(event) {
                    var pos = marker.getLatLng();
                    Android.onLocationChanged(pos.lat, pos.lng);
                });

                map.on('click', function(e) {
                    marker.setLatLng(e.latlng);
                    Android.onLocationChanged(e.latlng.lat, e.latlng.lng);
                });
            </script>
        </body>
        </html>
    """.trimIndent()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    webViewClient = WebViewClient()
                    settings.javaScriptEnabled = true
                    addJavascriptInterface(object {
                        @android.webkit.JavascriptInterface
                        fun onLocationChanged(newLat: Double, newLon: Double) {
                            lat = newLat
                            lon = newLon
                        }
                    }, "Android")
                    loadDataWithBaseURL("https://openstreetmap.org", html, "text/html", "UTF-8", null)
                    webView = this
                }
            }
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = {
                val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasFine) {
                    fusedLocationClient.lastLocation.addOnSuccessListener { loc: android.location.Location? ->
                        loc?.let {
                            lat = it.latitude
                            lon = it.longitude
                            webView?.loadUrl("javascript:updateMap(${it.latitude}, ${it.longitude})")
                        }
                    }
                } else {
                    launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Text("Use Current Location", style = MaterialTheme.typography.labelSmall)
        }

        Button(
            onClick = { onAddressPicked("Lat: $lat, Lon: $lon", lat, lon) },
            modifier = Modifier.weight(1f)
        ) {
            Text("Confirm Location", style = MaterialTheme.typography.labelSmall)
        }
    }
}

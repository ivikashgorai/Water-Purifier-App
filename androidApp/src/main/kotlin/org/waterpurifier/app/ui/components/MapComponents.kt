package org.waterpurifier.app.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import org.waterpurifier.app.model.GeocodedAddress
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.util.Locale

private const val MAPTILER_API_KEY = "q1TWnW3srz2HhkQ56Dc8"

private fun buildInteractiveMapHtml(
    lat: Double,
    lng: Double,
    zoom: Int,
    draggableMarker: Boolean,
    bgHex: String
): String {
    val isMarkerMode = if (draggableMarker) "true" else "false"
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <style>
                html, body, #map {
                    height: 100%;
                    width: 100%;
                    margin: 0;
                    padding: 0;
                    overflow: hidden;
                    background: $bgHex;
                    touch-action: none;
                    user-select: none;
                    -webkit-user-select: none;
                }
                .leaflet-container { background: $bgHex; }
                .leaflet-control-attribution { display: none !important; }
                .fallback-tile {
                    position: absolute;
                    width: 256px;
                    height: 256px;
                    pointer-events: none;
                    user-select: none;
                }
                .fallback-pin {
                    position: absolute;
                    width: 22px;
                    height: 22px;
                    margin-left: -11px;
                    margin-top: -22px;
                    background: #0E7490;
                    border: 3px solid #FFFFFF;
                    border-radius: 50% 50% 50% 0;
                    transform: rotate(-45deg);
                    box-shadow: 0 2px 6px rgba(0,0,0,0.35);
                    pointer-events: none;
                    z-index: 20;
                }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script>
                (function() {
                    var initLat = $lat;
                    var initLng = $lng;
                    var initZoom = $zoom;
                    var markerMode = $isMarkerMode;
                    var mapStarted = false;
                    var hasTileLoaded = false;

                    var mapTilerKey = '$MAPTILER_API_KEY';
                    var tileSources = [
                        {
                            name: 'MapTiler',
                            url: function(z, x, y) {
                                return 'https://api.maptiler.com/maps/streets-v2/256/' + z + '/' + x + '/' + y + '.png?key=' + mapTilerKey;
                            },
                            leafletUrl: 'https://api.maptiler.com/maps/streets-v2/{z}/{x}/{y}.png?key=' + mapTilerKey,
                            tileSize: 512,
                            zoomOffset: -1,
                            maxZoom: 19,
                            attribution: '© MapTiler © OpenStreetMap',
                            subdomains: ''
                        },
                        {
                            name: 'CARTO',
                            url: function(z, x, y) {
                                var subs = ['a', 'b', 'c', 'd'];
                                var s = subs[Math.abs(x + y) % subs.length];
                                return 'https://' + s + '.basemaps.cartocdn.com/rastertiles/voyager/' + z + '/' + x + '/' + y + '.png';
                            },
                            leafletUrl: 'https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png',
                            maxZoom: 19,
                            attribution: '© CARTO © OpenStreetMap',
                            subdomains: 'abcd'
                        },
                        {
                            name: 'Esri',
                            url: function(z, x, y) {
                                return 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/' + z + '/' + y + '/' + x;
                            },
                            leafletUrl: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}',
                            maxZoom: 19,
                            attribution: '© Esri',
                            subdomains: ''
                        },
                        {
                            name: 'OSM',
                            url: function(z, x, y) {
                                return 'https://tile.openstreetmap.org/' + z + '/' + x + '/' + y + '.png';
                            },
                            leafletUrl: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                            maxZoom: 19,
                            attribution: '© OpenStreetMap',
                            subdomains: 'abc'
                        }
                    ];

                    function notifyCenter(la, ln) {
                        initLat = la;
                        initLng = ln;
                        if (window.Android) {
                            if (markerMode && window.Android.onLocationChanged) {
                                window.Android.onLocationChanged(la, ln);
                            }
                            if (!markerMode && window.Android.onCenterChanged) {
                                window.Android.onCenterChanged(la, ln);
                            }
                        }
                    }

                    function notifyMoving(moving) {
                        if (window.Android && window.Android.onMapMoving) {
                            window.Android.onMapMoving(moving);
                        }
                    }

                    function notifyReady() {
                        if (!hasTileLoaded) {
                            hasTileLoaded = true;
                            if (window.Android && window.Android.onMapReady) {
                                window.Android.onMapReady();
                            }
                        }
                    }

                    function notifyTileError() {
                        if (!hasTileLoaded && window.Android && window.Android.onTileError) {
                            window.Android.onTileError();
                        }
                    }

                    function bootLeaflet() {
                        if (mapStarted || typeof L === 'undefined') return false;
                        mapStarted = true;
                        if (window._pendingLocation && window._pendingLocation.length === 2) {
                            initLat = window._pendingLocation[0];
                            initLng = window._pendingLocation[1];
                            initZoom = 16;
                            window._pendingLocation = null;
                        }
                        var el = document.getElementById('map');
                        el.innerHTML = '';

                        var map = L.map('map', { zoomControl: false, attributionControl: false }).setView([initLat, initLng], initZoom);
                        window._activeEngine = 'leaflet';
                        window._leafletMap = map;

                        var providerIdx = 0;
                        var tileLayer = null;
                        var errorCount = 0;

                        function attachLayer(idx) {
                            if (tileLayer) map.removeLayer(tileLayer);
                            providerIdx = idx;
                            errorCount = 0;
                            var src = tileSources[idx];
                            var opts = { maxZoom: src.maxZoom || 19, attribution: '' };
                            if (src.tileSize) opts.tileSize = src.tileSize;
                            if (typeof src.zoomOffset === 'number') opts.zoomOffset = src.zoomOffset;
                            if (src.subdomains) opts.subdomains = src.subdomains;
                            tileLayer = L.tileLayer(src.leafletUrl, opts);
                            tileLayer.on('tileload', function() { notifyReady(); });
                            tileLayer.on('tileerror', function() {
                                errorCount++;
                                if (!hasTileLoaded && errorCount >= 3) {
                                    if (providerIdx + 1 < tileSources.length) {
                                        attachLayer(providerIdx + 1);
                                    } else {
                                        notifyTileError();
                                    }
                                }
                            });
                            tileLayer.addTo(map);
                        }

                        attachLayer(0);

                        if (markerMode) {
                            var marker = L.marker([initLat, initLng], { draggable: true }).addTo(map);
                            marker.on('dragend', function() {
                                var p = marker.getLatLng();
                                notifyCenter(p.lat, p.lng);
                            });
                            map.on('click', function(e) {
                                marker.setLatLng(e.latlng);
                                notifyCenter(e.latlng.lat, e.latlng.lng);
                            });
                            window.updateMap = function(newLat, newLon) {
                                map.setView([newLat, newLon], 16, { animate: true });
                                marker.setLatLng([newLat, newLon]);
                                notifyCenter(newLat, newLon);
                            };
                        } else {
                            map.on('movestart', function() { notifyMoving(true); });
                            map.on('moveend', function() {
                                var c = map.getCenter();
                                notifyCenter(c.lat, c.lng);
                                notifyMoving(false);
                            });
                            map.on('click', function(e) {
                                map.panTo(e.latlng, { animate: true });
                            });
                            window.moveToLocation = function(newLat, newLon) {
                                map.setView([newLat, newLon], 16, { animate: true });
                                notifyCenter(newLat, newLon);
                            };
                        }

                        window.zoomIn = function() { map.zoomIn(); };
                        window.zoomOut = function() { map.zoomOut(); };
                        window.forceResize = function() { map.invalidateSize(true); };
                        setTimeout(function() { map.invalidateSize(true); }, 120);
                        setTimeout(function() { map.invalidateSize(true); }, 450);
                        return true;
                    }

                    // Pure JS/DOM XYZ Slippy Map fallback (guaranteed even if external Leaflet CDNs fail)
                    function bootFallbackSlippyMap() {
                        if (mapStarted) return;
                        mapStarted = true;
                        window._activeEngine = 'fallback';
                        if (window._pendingLocation && window._pendingLocation.length === 2) {
                            initLat = window._pendingLocation[0];
                            initLng = window._pendingLocation[1];
                            initZoom = 16;
                            window._pendingLocation = null;
                        }

                        var el = document.getElementById('map');
                        el.innerHTML = '';
                        var tileLayer = document.createElement('div');
                        tileLayer.style.cssText = 'position:absolute;inset:0;overflow:hidden;';
                        el.appendChild(tileLayer);

                        var z = initZoom;
                        var providerIdx = 0;
                        var failCount = 0;
                        var markerLat = initLat;
                        var markerLng = initLng;
                        var pinEl = null;
                        if (markerMode) {
                            pinEl = document.createElement('div');
                            pinEl.className = 'fallback-pin';
                            el.appendChild(pinEl);
                        }

                        function lon2tile(lon, zoom) {
                            return (lon + 180) / 360 * Math.pow(2, zoom);
                        }
                        function lat2tile(lat, zoom) {
                            var rad = lat * Math.PI / 180;
                            return (1 - Math.log(Math.tan(rad) + 1 / Math.cos(rad)) / Math.PI) / 2 * Math.pow(2, zoom);
                        }
                        function tile2lon(x, zoom) {
                            return x / Math.pow(2, zoom) * 360 - 180;
                        }
                        function tile2lat(y, zoom) {
                            var n = Math.PI - 2 * Math.PI * y / Math.pow(2, zoom);
                            return 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
                        }

                        var centerTx = lon2tile(initLng, z);
                        var centerTy = lat2tile(initLat, z);
                        var tileCache = {};

                        function render() {
                            var w = el.clientWidth || window.innerWidth || 360;
                            var h = el.clientHeight || window.innerHeight || 420;
                            var n = Math.pow(2, z);
                            var minX = Math.floor(centerTx - w / 512) - 1;
                            var maxX = Math.floor(centerTx + w / 512) + 1;
                            var minY = Math.max(0, Math.floor(centerTy - h / 512) - 1);
                            var maxY = Math.min(n - 1, Math.floor(centerTy + h / 512) + 1);
                            var needed = {};

                            for (var x = minX; x <= maxX; x++) {
                                var wrappedX = ((x % n) + n) % n;
                                for (var y = minY; y <= maxY; y++) {
                                    var key = providerIdx + '_' + z + '_' + x + '_' + y;
                                    needed[key] = true;
                                    var img = tileCache[key];
                                    if (!img) {
                                        img = document.createElement('img');
                                        img.className = 'fallback-tile';
                                        img.draggable = false;
                                        img.onload = function() { notifyReady(); };
                                        img.onerror = function() {
                                            failCount++;
                                            if (!hasTileLoaded && failCount >= 3) {
                                                if (providerIdx + 1 < tileSources.length) {
                                                    providerIdx++;
                                                    failCount = 0;
                                                    clearTiles();
                                                    render();
                                                } else {
                                                    notifyTileError();
                                                }
                                            }
                                        };
                                        img.src = tileSources[providerIdx].url(z, wrappedX, y);
                                        tileCache[key] = img;
                                        tileLayer.appendChild(img);
                                    }
                                    img.style.left = Math.round(w / 2 + (x - centerTx) * 256) + 'px';
                                    img.style.top = Math.round(h / 2 + (y - centerTy) * 256) + 'px';
                                }
                            }

                            Object.keys(tileCache).forEach(function(k) {
                                if (!needed[k]) {
                                    var old = tileCache[k];
                                    if (old && old.parentNode) old.parentNode.removeChild(old);
                                    delete tileCache[k];
                                }
                            });

                            if (pinEl) {
                                var mTx = lon2tile(markerLng, z);
                                var mTy = lat2tile(markerLat, z);
                                pinEl.style.left = Math.round(w / 2 + (mTx - centerTx) * 256) + 'px';
                                pinEl.style.top = Math.round(h / 2 + (mTy - centerTy) * 256) + 'px';
                            }
                        }

                        function clearTiles() {
                            tileLayer.innerHTML = '';
                            tileCache = {};
                        }

                        function setZoom(newZ) {
                            var clamped = Math.max(3, Math.min(18, newZ));
                            if (clamped === z) return;
                            var curLat = tile2lat(centerTy, z);
                            var curLng = tile2lon(centerTx, z);
                            z = clamped;
                            centerTx = lon2tile(curLng, z);
                            centerTy = lat2tile(curLat, z);
                            clearTiles();
                            render();
                        }

                        var dragging = false;
                        var moved = false;
                        var startX = 0, startY = 0, lastX = 0, lastY = 0;

                        function onDown(cx, cy) {
                            dragging = true;
                            moved = false;
                            startX = cx; startY = cy;
                            lastX = cx; lastY = cy;
                        }
                        function onMove(cx, cy) {
                            if (!dragging) return;
                            var dx = cx - lastX;
                            var dy = cy - lastY;
                            if (Math.abs(cx - startX) > 4 || Math.abs(cy - startY) > 4) {
                                moved = true;
                                if (!markerMode) notifyMoving(true);
                            }
                            lastX = cx; lastY = cy;
                            centerTx -= dx / 256;
                            var maxT = Math.pow(2, z) - 0.5;
                            centerTy = Math.max(0.5, Math.min(maxT, centerTy - dy / 256));
                            render();
                        }
                        function onUp(cx, cy) {
                            if (!dragging) return;
                            dragging = false;
                            if (!moved && markerMode) {
                                var w = el.clientWidth || window.innerWidth || 360;
                                var h = el.clientHeight || window.innerHeight || 420;
                                var tapTx = centerTx + (cx - w / 2) / 256;
                                var tapTy = centerTy + (cy - h / 2) / 256;
                                markerLat = tile2lat(tapTy, z);
                                markerLng = tile2lon(tapTx, z);
                                render();
                                notifyCenter(markerLat, markerLng);
                            } else if (!markerMode) {
                                notifyCenter(tile2lat(centerTy, z), tile2lon(centerTx, z));
                                notifyMoving(false);
                            }
                        }

                        el.addEventListener('touchstart', function(e) {
                            if (e.touches.length === 1) onDown(e.touches[0].clientX, e.touches[0].clientY);
                        }, { passive: true });
                        el.addEventListener('touchmove', function(e) {
                            if (e.touches.length === 1) {
                                e.preventDefault();
                                onMove(e.touches[0].clientX, e.touches[0].clientY);
                            }
                        }, { passive: false });
                        el.addEventListener('touchend', function(e) {
                            var t = e.changedTouches && e.changedTouches[0];
                            onUp(t ? t.clientX : lastX, t ? t.clientY : lastY);
                        });

                        el.addEventListener('mousedown', function(e) { onDown(e.clientX, e.clientY); });
                        window.addEventListener('mousemove', function(e) { onMove(e.clientX, e.clientY); });
                        window.addEventListener('mouseup', function(e) { onUp(e.clientX, e.clientY); });

                        window.moveToLocation = function(newLat, newLon) {
                            z = 16;
                            centerTx = lon2tile(newLon, z);
                            centerTy = lat2tile(newLat, z);
                            clearTiles();
                            render();
                            notifyCenter(newLat, newLon);
                        };
                        window.updateMap = function(newLat, newLon) {
                            markerLat = newLat;
                            markerLng = newLon;
                            z = 16;
                            centerTx = lon2tile(newLon, z);
                            centerTy = lat2tile(newLat, z);
                            clearTiles();
                            render();
                            notifyCenter(newLat, newLon);
                        };
                        window.zoomIn = function() { setZoom(z + 1); };
                        window.zoomOut = function() { setZoom(z - 1); };
                        window.forceResize = function() { render(); };

                        render();
                        setTimeout(render, 150);
                    }

                    // Try reliable Leaflet CDNs quickly, otherwise start built-in Slippy Map automatically
                    function loadLeafletWithFallback() {
                        var cdns = [
                            {
                                css: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.css',
                                js: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.js'
                            },
                            {
                                css: 'https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.min.css',
                                js: 'https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.min.js'
                            }
                        ];

                        var safetyTimer = setTimeout(function() {
                            if (!mapStarted) bootFallbackSlippyMap();
                        }, 1800);

                        function tryCdn(idx) {
                            if (mapStarted) return;
                            if (idx >= cdns.length) {
                                clearTimeout(safetyTimer);
                                bootFallbackSlippyMap();
                                return;
                            }
                            var link = document.createElement('link');
                            link.rel = 'stylesheet';
                            link.href = cdns[idx].css;
                            document.head.appendChild(link);

                            var script = document.createElement('script');
                            script.src = cdns[idx].js;
                            script.onload = function() {
                                clearTimeout(safetyTimer);
                                if (!bootLeaflet()) bootFallbackSlippyMap();
                            };
                            script.onerror = function() {
                                tryCdn(idx + 1);
                            };
                            document.head.appendChild(script);
                        }

                        tryCdn(0);
                    }

                    window.addEventListener('resize', function() {
                        if (window.forceResize) window.forceResize();
                    });

                    loadLeafletWithFallback();
                })();
            </script>
        </body>
        </html>
    """.trimIndent()
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureMapWebView(
    webView: WebView,
    bgColorHex: String,
    onPageFinishedCallback: () -> Unit = {}
) {
    webView.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    webView.setBackgroundColor(android.graphics.Color.parseColor(bgColorHex))
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        loadsImagesAutomatically = true
        blockNetworkImage = false
        useWideViewPort = true
        loadWithOverviewMode = true
        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        cacheMode = WebSettings.LOAD_DEFAULT
    }
    webView.webChromeClient = WebChromeClient()
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            view?.evaluateJavascript("if (window.forceResize) window.forceResize();", null)
            onPageFinishedCallback()
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
        }
    }
}

@SuppressLint("MissingPermission")
private fun resolveBestCurrentLocation(
    context: Context,
    fusedLocationClient: FusedLocationProviderClient,
    onLocation: (Double, Double) -> Unit,
    onUnavailable: (message: String, openSettings: Boolean) -> Unit
) {
    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) {
        onUnavailable("Location permission is required.", false)
        return
    }

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    val isLocationEnabled = if (lm == null) {
        true
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        lm.isLocationEnabled
    } else {
        @Suppress("DEPRECATION")
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    if (!isLocationEnabled) {
        onUnavailable("Device Location (GPS) is turned off.", true)
        return
    }

    fun fallbackToLastOrPlatform() {
        fusedLocationClient.lastLocation
            .addOnSuccessListener { last ->
                if (last != null) {
                    onLocation(last.latitude, last.longitude)
                } else {
                    val bestPlatform = lm?.let { mgr ->
                        listOf(
                            LocationManager.GPS_PROVIDER,
                            LocationManager.NETWORK_PROVIDER,
                            LocationManager.PASSIVE_PROVIDER
                        ).mapNotNull { provider ->
                            runCatching { mgr.getLastKnownLocation(provider) }.getOrNull()
                        }.maxByOrNull { it.time }
                    }
                    if (bestPlatform != null) {
                        onLocation(bestPlatform.latitude, bestPlatform.longitude)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && lm != null) {
                        val provider = if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                            LocationManager.NETWORK_PROVIDER
                        } else {
                            LocationManager.GPS_PROVIDER
                        }
                        runCatching {
                            lm.getCurrentLocation(provider, null, context.mainExecutor) { platformLoc ->
                                if (platformLoc != null) {
                                    onLocation(platformLoc.latitude, platformLoc.longitude)
                                } else {
                                    onUnavailable("Could not get GPS fix yet. Try searching your area or moving pin.", false)
                                }
                            }
                        }.onFailure {
                            onUnavailable("Could not get GPS fix yet. Try searching your area or moving pin.", false)
                        }
                    } else {
                        onUnavailable("Could not get GPS fix yet. Try searching your area or moving pin.", false)
                    }
                }
            }
            .addOnFailureListener {
                onUnavailable("Unable to fetch location right now. Please search your area.", false)
            }
    }

    fun tryBalanced() {
        val balancedToken = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, balancedToken.token)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    onLocation(loc.latitude, loc.longitude)
                } else {
                    fallbackToLastOrPlatform()
                }
            }
            .addOnFailureListener {
                fallbackToLastOrPlatform()
            }
    }

    val highAccuracyToken = CancellationTokenSource()
    fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, highAccuracyToken.token)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                onLocation(loc.latitude, loc.longitude)
            } else {
                tryBalanced()
            }
        }
        .addOnFailureListener {
            tryBalanced()
        }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapPickerDialog(
    initialLat: Double = 22.8046,
    initialLng: Double = 86.2029,
    vm: AppViewModel,
    onConfirm: (GeocodedAddress) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val bgHex = if (isDark) "#0B1117" else "#EFF3F7"

    val hasPresetLocation = initialLat != 0.0 && initialLng != 0.0
    val startLat = if (hasPresetLocation) initialLat else 22.8046
    val startLng = if (hasPresetLocation) initialLng else 86.2029

    var pickedLat by remember { mutableDoubleStateOf(startLat) }
    var pickedLng by remember { mutableDoubleStateOf(startLng) }
    var isMapMoving by remember { mutableStateOf(false) }
    var isMapLoading by remember { mutableStateOf(true) }
    var isLocating by remember { mutableStateOf(false) }
    var gpsHint by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var hasTileError by remember { mutableStateOf(false) }
    var isResolvingAddress by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pendingGpsTarget by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val initialHtml = remember(startLat, startLng, bgHex) {
        buildInteractiveMapHtml(startLat, startLng, zoom = 13, draggableMarker = false, bgHex = bgHex)
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length >= 3) {
            delay(350)
            vm.searchMapLocations(searchQuery)
        } else {
            vm.clearMapSearchResults()
        }
    }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    fun moveMapToCoordinates(la: Double, ln: Double) {
        pickedLat = la
        pickedLng = ln
        gpsHint = null
        if (isMapLoading || webView == null) {
            pendingGpsTarget = la to ln
        }
        val script = "if (window.moveToLocation) { moveToLocation($la, $ln); } else { window._pendingLocation = [$la, $ln]; }"
        webView?.post {
            webView?.evaluateJavascript(script, null)
        }
    }

    fun fetchCurrentGps() {
        isLocating = true
        gpsHint = null
        resolveBestCurrentLocation(
            context = context,
            fusedLocationClient = fusedLocationClient,
            onLocation = { la, ln ->
                isLocating = false
                moveMapToCoordinates(la, ln)
            },
            onUnavailable = { message, openSettings ->
                isLocating = false
                gpsHint = message to openSettings
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchCurrentGps()
        } else {
            gpsHint = "Location permission denied. Grant permission to auto-locate." to false
        }
    }

    // Auto-request permission / auto-locate user on opening Map Picker
    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            if (!hasPresetLocation) {
                fetchCurrentGps()
            }
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.destroy()
            vm.clearMapSearchResults()
        }
    }

    BackHandler {
        vm.clearMapSearchResults()
        onDismiss()
    }

    // Full-screen in-window Surface (avoids Dialog-window Chromium WebView blank-surface glitches)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header + In-Map Nominatim Search Bar
            Surface(
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 2.dp,
                border = BorderStroke(1.dp, scheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                vm.clearMapSearchResults()
                                onDismiss()
                            },
                            shape = CircleShape,
                            color = scheme.surfaceVariant,
                            tonalElevation = 0.dp,
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Pick Delivery Location",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = scheme.onSurface
                            )
                            Text(
                                "Move map or search to position the pin",
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Search Box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = scheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        "Search area, landmark, city or pincode...",
                                        fontSize = 13.sp,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = scheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(scheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        searchQuery = ""
                                        vm.clearMapSearchResults()
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Map + Fixed Center Pin + Zoom Controls + Status + Search Overlay
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            configureMapWebView(this, bgHex)
                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun onCenterChanged(newLat: Double, newLng: Double) {
                                    post {
                                        pickedLat = newLat
                                        pickedLng = newLng
                                    }
                                }

                                @JavascriptInterface
                                fun onMapMoving(moving: Boolean) {
                                    post { isMapMoving = moving }
                                }

                                @JavascriptInterface
                                fun onMapReady() {
                                    post {
                                        isMapLoading = false
                                        hasTileError = false
                                        pendingGpsTarget?.let { (targetLat, targetLng) ->
                                            pendingGpsTarget = null
                                            webView?.evaluateJavascript("if (window.moveToLocation) moveToLocation($targetLat, $targetLng);", null)
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun onTileError() {
                                    post {
                                        isMapLoading = false
                                        hasTileError = true
                                    }
                                }
                            }, "Android")
                            loadDataWithBaseURL("https://aquapure.app", initialHtml, "text/html", "UTF-8", null)
                            webView = this
                        }
                    }
                )

                // Loading / Retry Pill
                if ((isMapLoading || hasTileError) && vm.mapSearchResults.isEmpty()) {
                    Surface(
                        onClick = {
                            if (hasTileError) {
                                isMapLoading = true
                                hasTileError = false
                                webView?.loadDataWithBaseURL("https://aquapure.app", initialHtml, "text/html", "UTF-8", null)
                            }
                        },
                        shape = CircleShape,
                        color = scheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 0.dp,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isMapLoading) {
                                CircularProgressIndicator(
                                    color = scheme.secondary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "Loading map...",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Retry",
                                    tint = scheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    "Map tiles unavailable • Tap to Retry",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Swiggy/Flipkart-Style Fixed Center Pin
                val pinLift by animateDpAsState(
                    targetValue = if (isMapMoving) (-8).dp else 0.dp,
                    animationSpec = spring(dampingRatio = 0.65f),
                    label = "pinLift"
                )
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFF0F2942).copy(alpha = 0.45f), CircleShape)
                    )
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Selected pin",
                        tint = Color(0xFF0E7490),
                        modifier = Modifier
                            .offset(y = (-20).dp + pinLift)
                            .size(44.dp)
                    )
                }

                // Search Results Overlay
                MapSearchResultsOverlay(
                    visible = vm.mapSearchResults.isNotEmpty(),
                    results = vm.mapSearchResults,
                    onSelect = { result ->
                        pickedLat = result.lat
                        pickedLng = result.lng
                        webView?.evaluateJavascript(
                            "if (window.moveToLocation) moveToLocation(${result.lat}, ${result.lng});",
                            null
                        )
                        searchQuery = result.area.ifBlank { result.city }.ifBlank { result.displayName }
                        vm.clearMapSearchResults()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )

                // GPS Status / Permission Hint Banner
                gpsHint?.let { (hintMsg, openSettings) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 14.dp, end = 148.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                hintMsg,
                                fontSize = 11.sp,
                                color = scheme.onSurface,
                                lineHeight = 14.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (openSettings) "Turn On GPS" else "Allow Permission",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.secondary,
                                    modifier = Modifier.clickable {
                                        gpsHint = null
                                        if (openSettings) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                        } else {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    }
                                )
                                Text(
                                    text = "Dismiss",
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.clickable { gpsHint = null }
                                )
                            }
                        }
                    }
                }

                // Zoom Controls + My Location Button
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scheme.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, scheme.outline)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { webView?.evaluateJavascript("if (window.zoomIn) zoomIn();", null) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                            }
                            Box(Modifier.width(26.dp).height(1.dp).background(scheme.outline))
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { webView?.evaluateJavascript("if (window.zoomOut) zoomOut();", null) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (isLocating) return@Surface
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                fetchCurrentGps()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                )
                            }
                        },
                        shape = CircleShape,
                        color = scheme.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, scheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    color = scheme.secondary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Default.MyLocation,
                                    contentDescription = "Use Current Location",
                                    tint = scheme.secondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                if (isLocating) "Locating..." else "My Location",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            }

            // Bottom Confirm Location Bar
            Surface(
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 4.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.PinDrop, null, tint = scheme.secondary, modifier = Modifier.size(16.dp))
                            Text(
                                String.format(Locale.US, "Pin: %.5f, %.5f", pickedLat, pickedLng),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        if (isMapMoving) {
                            Text(
                                "Adjusting...",
                                fontSize = 11.sp,
                                color = scheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isResolvingAddress) return@Button
                            isResolvingAddress = true
                            val finalLat = pickedLat
                            val finalLng = pickedLng
                            vm.reverseGeocodeDetailed(finalLat, finalLng) { resolved ->
                                isResolvingAddress = false
                                vm.clearMapSearchResults()
                                onConfirm(
                                    resolved ?: GeocodedAddress(
                                        lat = finalLat,
                                        lng = finalLng
                                    )
                                )
                            }
                        },
                        enabled = !isResolvingAddress,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isResolvingAddress) {
                            CircularProgressIndicator(
                                color = scheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Fetching address details...",
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary,
                                fontSize = 14.sp
                            )
                        } else {
                            Icon(Icons.Default.CheckCircle, null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Confirm Location",
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapSearchResultsOverlay(
    visible: Boolean,
    results: List<GeocodedAddress>,
    onSelect: (GeocodedAddress) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                val visibleResults = results.take(4)
                visibleResults.forEachIndexed { idx, result ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(result) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Place,
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            result.displayName,
                            fontSize = 12.sp,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (idx < visibleResults.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(scheme.outline)
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LeafletMapPicker(
    initialLat: Double = 22.8046,
    initialLon: Double = 86.2029,
    onClose: (() -> Unit)? = null,
    onAddressPicked: (String, Double, Double) -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val bgHex = if (isDark) "#0B1117" else "#EFF3F7"

    var lat by remember { mutableDoubleStateOf(initialLat) }
    var lon by remember { mutableDoubleStateOf(initialLon) }
    var isLocating by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    fun fetchInlineGps() {
        isLocating = true
        resolveBestCurrentLocation(
            context = context,
            fusedLocationClient = fusedLocationClient,
            onLocation = { la, ln ->
                isLocating = false
                lat = la
                lon = ln
                val script = "if (window.updateMap) { updateMap($la, $ln); } else { window._pendingLocation = [$la, $ln]; }"
                webView?.post { webView?.evaluateJavascript(script, null) }
            },
            onUnavailable = { _, _ ->
                isLocating = false
            }
        )
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchInlineGps()
        }
    }

    val html = remember(initialLat, initialLon, bgHex) {
        buildInteractiveMapHtml(initialLat, initialLon, zoom = 13, draggableMarker = true, bgHex = bgHex)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, scheme.outline, RoundedCornerShape(14.dp))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        configureMapWebView(this, bgHex)
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun onLocationChanged(newLat: Double, newLon: Double) {
                                post {
                                    lat = newLat
                                    lon = newLon
                                }
                            }
                        }, "Android")
                        loadDataWithBaseURL("https://aquapure.app", html, "text/html", "UTF-8", null)
                        webView = this
                    }
                }
            )

            if (onClose != null) {
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = scheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 0.dp,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close map",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    if (isLocating) return@OutlinedButton
                    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (hasFine || hasCoarse) {
                        fetchInlineGps()
                    } else {
                        launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                shape = CircleShape,
                border = BorderStroke(1.dp, scheme.outline),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                if (isLocating) {
                    CircularProgressIndicator(
                        color = scheme.secondary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = scheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    if (isLocating) "Locating..." else "My Location",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = { onAddressPicked("Lat: $lat, Lon: $lon", lat, lon) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Confirm Pin",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

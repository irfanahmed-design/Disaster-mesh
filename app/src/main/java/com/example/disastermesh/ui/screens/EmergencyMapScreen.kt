package com.example.disastermesh.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.disastermesh.data.MapStyle
import com.example.disastermesh.data.OsmTileCache
import com.example.disastermesh.model.MapMarker
import com.example.disastermesh.model.MapMarkerType
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.ui.components.StatusPill
import com.example.disastermesh.ui.theme.CyberGlassBorder
import com.example.disastermesh.ui.theme.CyberNavyBg
import com.example.disastermesh.ui.theme.CyberNavySurface
import com.example.disastermesh.ui.theme.ElectricBlue
import com.example.disastermesh.ui.theme.MedicalOrange
import com.example.disastermesh.ui.theme.MeshSkyContainer
import com.example.disastermesh.ui.theme.MeshSkyInk
import com.example.disastermesh.ui.theme.NeonCyan
import com.example.disastermesh.ui.theme.SafeBadgeBg
import com.example.disastermesh.ui.theme.SafeBadgeBorder
import com.example.disastermesh.ui.theme.SafeBadgeText
import com.example.disastermesh.ui.theme.SafeEmerald
import com.example.disastermesh.ui.theme.SosBadgeBg
import com.example.disastermesh.ui.theme.SosBadgeBorder
import com.example.disastermesh.ui.theme.SosBadgeText
import com.example.disastermesh.ui.theme.SosCrimson
import com.example.disastermesh.ui.theme.SunlightInk
import com.example.disastermesh.ui.theme.SunlightMuted
import com.example.disastermesh.ui.theme.SuppliesAmber
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun EmergencyMapScreen(
    state: RuntimeState,
    onRefreshGps: () -> Unit,
    onReportHazardAtGps: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val userLat = state.gpsLat ?: 16.5062
    val userLon = state.gpsLon ?: 80.6480

    var centerLat by remember { mutableStateOf(userLat) }
    var centerLon by remember { mutableStateOf(userLon) }
    var zoom by remember { mutableIntStateOf(15) }
    var pinchScale by remember { mutableFloatStateOf(1f) }
    var mapStyle by remember { mutableStateOf(MapStyle.STREET) }
    var hasCenteredOnce by remember { mutableStateOf(false) }
    var tileTrigger by remember { mutableIntStateOf(0) }
    var loadedTileCount by remember { mutableIntStateOf(0) }
    var isCachingOffline by remember { mutableStateOf(false) }

    var showShelters by remember { mutableStateOf(true) }
    var showHospitals by remember { mutableStateOf(true) }
    var showHazards by remember { mutableStateOf(true) }
    var showPeers by remember { mutableStateOf(true) }
    var selectedMarker by remember { mutableStateOf<MapMarker?>(null) }
    var routeTarget by remember { mutableStateOf<MapMarker?>(null) }

    LaunchedEffect(state.gpsLat, state.gpsLon) {
        if (state.gpsLat != null && state.gpsLon != null && !hasCenteredOnce) {
            centerLat = state.gpsLat
            centerLon = state.gpsLon
            hasCenteredOnce = true
        }
    }

    val allMarkers = remember(
        state.packets,
        state.peers,
        state.shelters,
        state.customMarkers,
        userLat,
        userLon,
        showShelters,
        showHospitals,
        showHazards,
        showPeers
    ) {
        buildList {
            state.packets.forEach { pkt ->
                if (pkt.latitude != null && pkt.longitude != null) {
                    add(
                        MapMarker(
                            id = "pkt_${pkt.id}",
                            title = "${pkt.triageLevel.label} (${pkt.senderFingerprint})",
                            subtitle = pkt.plainText,
                            latitude = pkt.latitude,
                            longitude = pkt.longitude,
                            type = MapMarkerType.SOS_ALERT,
                            isLiveMeshData = true,
                            isVerified = true,
                            lastUpdatedText = pkt.ageText,
                            extraInfo = "Hop ${pkt.hop} • TTL ${pkt.hopsLeft}"
                        )
                    )
                }
            }

            if (showPeers) {
                state.peers.forEachIndexed { idx, peer ->
                    val angle = (idx * 67.0 + peer.fingerprint.hashCode() % 360) * Math.PI / 180.0
                    val dist = peer.distanceMeters.coerceAtLeast(15).toDouble()
                    val dLat = (dist * cos(angle)) / 111_320.0
                    val dLon = (dist * sin(angle)) / (111_320.0 * cos(Math.toRadians(userLat)).coerceAtLeast(0.2))
                    add(
                        MapMarker(
                            id = "peer_${peer.address}",
                            title = peer.label,
                            subtitle = "BLE Peer • ${peer.rssiDbm} dBm (~${peer.distanceMeters}m)",
                            latitude = userLat + dLat,
                            longitude = userLon + dLon,
                            type = MapMarkerType.BLE_PEER,
                            isLiveMeshData = true,
                            isVerified = true,
                            lastUpdatedText = peer.seenText,
                            extraInfo = "Key ${peer.fingerprint}"
                        )
                    )
                }
            }

            if (showShelters) {
                state.shelters.forEach { s ->
                    add(
                        MapMarker(
                            id = "shelter_${s.id}",
                            title = s.name,
                            subtitle = "${s.availableBeds}/${s.totalBeds} beds • ${s.area}",
                            latitude = s.latitude,
                            longitude = s.longitude,
                            type = MapMarkerType.SHELTER,
                            isLiveMeshData = false,
                            isVerified = s.isVerified,
                            lastUpdatedText = s.lastUpdatedText
                        )
                    )
                }
            }

            state.customMarkers.forEach { m ->
                val include = when (m.type) {
                    MapMarkerType.HOSPITAL -> showHospitals
                    MapMarkerType.HAZARD, MapMarkerType.BLOCKED_ROAD -> showHazards
                    else -> true
                }
                if (include) add(m)
            }
        }
    }

    // Key tile fetching on integer tile grid coordinates so continuous dragging does NOT cancel downloads!
    val baseTileX = floor(OsmTileCache.lonToTileX(centerLon, zoom)).toInt()
    val baseTileY = floor(OsmTileCache.latToTileY(centerLat, zoom)).toInt()

    LaunchedEffect(baseTileX, baseTileY, zoom, mapStyle) {
        var hits = 0
        for (dx in -2..2) {
            for (dy in -3..3) {
                launch {
                    val bmp = OsmTileCache.loadOrFetchTile(
                        context = context,
                        style = mapStyle,
                        z = zoom,
                        x = baseTileX + dx,
                        y = baseTileY + dy
                    )
                    if (bmp != null) {
                        hits++
                        loadedTileCount = hits
                        tileTrigger++
                    }
                }
            }
        }
    }

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
            setShadowLayer(5f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    val roadLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textSize = 24f
            color = android.graphics.Color.argb(180, 148, 163, 184)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top GPS & Map Style Header
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CyberNavySurface,
            border = BorderStroke(1.dp, CyberGlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = if (state.isGpsFixed) SafeEmerald else SuppliesAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (state.isGpsFixed) "LIVE GPS (${state.gpsProvider?.uppercase() ?: "FIX"})" else "SEARCHING GPS...",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = SunlightInk
                        )
                    }
                    Text(
                        text = state.gpsCoords ?: "16.50620, 80.64800 (Fallback)",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }

                // Style Switcher (Street / Dark / Sat)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MapStyle.entries.forEach { style ->
                        val active = mapStyle == style
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) NeonCyan else CyberNavyBg,
                            border = BorderStroke(1.dp, if (active) NeonCyan else CyberGlassBorder),
                            modifier = Modifier.clickable { mapStyle = style }
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color(0xFF031522) else SunlightMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Layer Filter Chips + Cache Offline Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MapFilterChip("Shelters", showShelters, SafeEmerald) { showShelters = !showShelters }
            MapFilterChip("Hospitals", showHospitals, ElectricBlue) { showHospitals = !showHospitals }
            MapFilterChip("Hazards", showHazards, MedicalOrange) { showHazards = !showHazards }
            MapFilterChip("Peers", showPeers, NeonCyan) { showPeers = !showPeers }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MeshSkyContainer,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                modifier = Modifier.clickable(enabled = !isCachingOffline) {
                    isCachingOffline = true
                    scope.launch {
                        val count = OsmTileCache.precacheRegion(context, mapStyle, centerLat, centerLon, zoom)
                        isCachingOffline = false
                        tileTrigger++
                        onShowMessage(
                            if (count > 0) "Cached $count ${mapStyle.label} map tiles for offline use."
                            else "Offline: showing local tactical vector map."
                        )
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isCachingOffline) "Caching..." else "Cache Offline",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MeshSkyInk
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SosBadgeBg,
                border = BorderStroke(1.dp, SosBadgeBorder),
                modifier = Modifier.clickable {
                    onReportHazardAtGps()
                    onShowMessage("Reported road hazard at current GPS.")
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReportProblem,
                        contentDescription = null,
                        tint = SosBadgeText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "+ Hazard",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SosBadgeText
                    )
                }
            }
        }

        // Interactive Map Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (mapStyle == MapStyle.STREET) Color(0xFFE8ECEF) else CyberNavyBg)
        ) {
            val baseTilePx = 256f

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(zoom) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val effectiveTilePx = baseTilePx * pinchScale
                            val cx = OsmTileCache.lonToTileX(centerLon, zoom) - pan.x / effectiveTilePx
                            val cy = OsmTileCache.latToTileY(centerLat, zoom) - pan.y / effectiveTilePx
                            centerLon = OsmTileCache.tileXToLon(cx, zoom).coerceIn(-179.9, 179.9)
                            centerLat = OsmTileCache.tileYToLat(cy, zoom).coerceIn(-84.0, 84.0)

                            if (gestureZoom != 1f) {
                                val nextScale = pinchScale * gestureZoom
                                if (nextScale >= 1.5f && zoom < 18) {
                                    zoom++
                                    pinchScale = nextScale / 2f
                                } else if (nextScale <= 0.7f && zoom > 4) {
                                    zoom--
                                    pinchScale = nextScale * 2f
                                } else {
                                    pinchScale = nextScale.coerceIn(0.65f, 1.6f)
                                }
                            }
                        }
                    }
                    .pointerInput(allMarkers, centerLat, centerLon, zoom, pinchScale) {
                        detectTapGestures { tap ->
                            val tileSizePx = baseTilePx * pinchScale
                            val cx = OsmTileCache.lonToTileX(centerLon, zoom)
                            val cy = OsmTileCache.latToTileY(centerLat, zoom)
                            val halfW = size.width / 2f
                            val halfH = size.height / 2f

                            var closest: MapMarker? = null
                            var bestDist = 56f
                            for (m in allMarkers) {
                                val mx = ((OsmTileCache.lonToTileX(m.longitude, zoom) - cx) * tileSizePx + halfW).toFloat()
                                val my = ((OsmTileCache.latToTileY(m.latitude, zoom) - cy) * tileSizePx + halfH).toFloat()
                                val d = hypot(tap.x - mx, tap.y - my)
                                if (d < bestDist) {
                                    bestDist = d
                                    closest = m
                                }
                            }
                            selectedMarker = closest
                        }
                    }
            ) {
                val unusedTrigger = tileTrigger
                val tileSizePx = baseTilePx * pinchScale
                val halfW = size.width / 2f
                val halfH = size.height / 2f
                val cx = OsmTileCache.lonToTileX(centerLon, zoom)
                val cy = OsmTileCache.latToTileY(centerLat, zoom)

                val minTileX = floor(cx - halfW / tileSizePx).toInt()
                val maxTileX = floor(cx + halfW / tileSizePx).toInt()
                val minTileY = floor(cy - halfH / tileSizePx).toInt()
                val maxTileY = floor(cy + halfH / tileSizePx).toInt()

                // 1. Draw real Slippy Map tiles (or rich procedural vector terrain/roads when offline)
                for (tx in minTileX..maxTileX) {
                    for (ty in minTileY..maxTileY) {
                        val screenX = ((tx - cx) * tileSizePx + halfW).toFloat()
                        val screenY = ((ty - cy) * tileSizePx + halfH).toFloat()
                        val maxIdx = 1 shl zoom
                        val wrappedX = ((tx % maxIdx) + maxIdx) % maxIdx
                        val bmp = OsmTileCache.getMemoryTile(mapStyle, zoom, wrappedX, ty)

                        if (bmp != null) {
                            drawImage(
                                image = bmp,
                                dstOffset = IntOffset(screenX.roundToInt(), screenY.roundToInt()),
                                dstSize = IntSize(tileSizePx.roundToInt() + 2, tileSizePx.roundToInt() + 2)
                            )
                        } else {
                            // Realistic Procedural Vector Map Tile Fallback (offline)
                            val isDark = mapStyle != MapStyle.STREET
                            val bg = if (isDark) Color(0xFF0A1426) else Color(0xFFE9EEF2)
                            val blockColor = if (isDark) Color(0xFF101D34) else Color(0xFFDCE3E9)
                            val majorRoad = if (isDark) Color(0xFF28426B) else Color(0xFFFFFFFF)
                            val minorRoad = if (isDark) Color(0xFF182A4A) else Color(0xFFF3F6F8)
                            val waterColor = if (isDark) Color(0xFF072B47) else Color(0xFFBAE6FD)

                            drawRect(bg, Offset(screenX, screenY), Size(tileSizePx + 1f, tileSizePx + 1f))

                            // City blocks
                            val pad = tileSizePx * 0.08f
                            val cell = tileSizePx * 0.42f
                            drawRect(blockColor, Offset(screenX + pad, screenY + pad), Size(cell, cell))
                            drawRect(blockColor, Offset(screenX + tileSizePx * 0.54f, screenY + pad), Size(cell * 0.85f, cell))
                            drawRect(blockColor, Offset(screenX + pad, screenY + tileSizePx * 0.54f), Size(cell, cell * 0.85f))

                            // Waterway band on deterministic tiles
                            if ((tx + ty) % 3 == 0) {
                                val riverPath = Path().apply {
                                    moveTo(screenX, screenY + tileSizePx * 0.35f)
                                    cubicTo(
                                        screenX + tileSizePx * 0.35f, screenY + tileSizePx * 0.25f,
                                        screenX + tileSizePx * 0.65f, screenY + tileSizePx * 0.75f,
                                        screenX + tileSizePx, screenY + tileSizePx * 0.60f
                                    )
                                }
                                drawPath(riverPath, waterColor, style = Stroke(width = tileSizePx * 0.11f))
                            }

                            // Minor street grid
                            drawLine(minorRoad, Offset(screenX, screenY + tileSizePx * 0.5f), Offset(screenX + tileSizePx, screenY + tileSizePx * 0.5f), strokeWidth = 3f)
                            drawLine(minorRoad, Offset(screenX + tileSizePx * 0.5f, screenY), Offset(screenX + tileSizePx * 0.5f, screenY + tileSizePx), strokeWidth = 3f)

                            // Major arterial roads
                            drawLine(majorRoad, Offset(screenX, screenY), Offset(screenX + tileSizePx, screenY), strokeWidth = 6f)
                            drawLine(majorRoad, Offset(screenX, screenY), Offset(screenX, screenY + tileSizePx), strokeWidth = 6f)

                            drawIntoCanvas { canvas ->
                                if (tx % 2 == 0 && ty % 2 == 0) {
                                    canvas.nativeCanvas.drawText(
                                        "SECTOR ${wrappedX % 100}-${ty % 100}",
                                        screenX + 16f,
                                        screenY + tileSizePx * 0.92f,
                                        roadLabelPaint
                                    )
                                }
                            }
                        }
                    }
                }

                fun toScreen(lat: Double, lon: Double): Offset {
                    val x = ((OsmTileCache.lonToTileX(lon, zoom) - cx) * tileSizePx + halfW).toFloat()
                    val y = ((OsmTileCache.latToTileY(lat, zoom) - cy) * tileSizePx + halfH).toFloat()
                    return Offset(x, y)
                }

                // 2. Evacuation Route Bearing Line
                val userPt = toScreen(userLat, userLon)
                routeTarget?.let { target ->
                    val targetPt = toScreen(target.latitude, target.longitude)
                    drawLine(
                        color = NeonCyan,
                        start = userPt,
                        end = targetPt,
                        strokeWidth = 7f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 12f), 0f)
                    )
                }

                // 3. Draw Realistic Pins + Labels
                for (m in allMarkers) {
                    val pt = toScreen(m.latitude, m.longitude)
                    if (pt.x < -60f || pt.x > size.width + 60f || pt.y < -60f || pt.y > size.height + 60f) continue

                    val color = when (m.type) {
                        MapMarkerType.SOS_ALERT -> SosCrimson
                        MapMarkerType.BLE_PEER -> NeonCyan
                        MapMarkerType.SHELTER -> SafeEmerald
                        MapMarkerType.HOSPITAL -> ElectricBlue
                        MapMarkerType.HAZARD, MapMarkerType.BLOCKED_ROAD -> MedicalOrange
                        MapMarkerType.RESCUE_TEAM -> SuppliesAmber
                    }

                    if (m.type == MapMarkerType.HAZARD) {
                        drawCircle(color = color.copy(alpha = 0.24f), radius = 48f, center = pt)
                    }

                    // Pin drop shadow + outer white ring + colored core
                    drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = 19f, center = pt + Offset(0f, 3f))
                    drawCircle(color = Color.White, radius = 16f, center = pt)
                    drawCircle(color = color, radius = 12f, center = pt)

                    if (selectedMarker?.id == m.id) {
                        drawCircle(color = NeonCyan, radius = 23f, center = pt, style = Stroke(width = 4f))
                    }

                    val shortLabel = m.title.replace(" [Demo]", "").take(18)
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawText(shortLabel, pt.x + 20f, pt.y + 8f, labelPaint)
                    }
                }

                // 4. User GPS Location + Accuracy Ring
                val accMeters = state.gpsAccuracyMeters ?: 25f
                val mpp = (OsmTileCache.metersPerPixel(userLat, zoom) / pinchScale).toFloat().coerceAtLeast(0.1f)
                val accRadiusPx = (accMeters / mpp).coerceIn(20f, 110f)
                drawCircle(color = ElectricBlue.copy(alpha = 0.18f), radius = accRadiusPx, center = userPt)
                drawCircle(color = ElectricBlue.copy(alpha = 0.75f), radius = accRadiusPx, center = userPt, style = Stroke(width = 2.5f))
                drawCircle(color = Color.White, radius = 13f, center = userPt)
                drawCircle(color = ElectricBlue, radius = 8.5f, center = userPt)
            }

            // Top-left Scale Bar & Tile Source Pill
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberNavySurface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, CyberGlassBorder)
                ) {
                    val mpp = OsmTileCache.metersPerPixel(centerLat, zoom) / pinchScale
                    val scaleMeters = (mpp * 90.0)
                    Text(
                        text = "Scale ~${OsmTileCache.formatDistance(scaleMeters)} • Z$zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = SunlightInk,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberNavySurface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, CyberGlassBorder)
                ) {
                    Text(
                        text = if (loadedTileCount > 0) "${mapStyle.label} Map (Live/Cached)" else "Offline Vector Terrain",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (loadedTileCount > 0) SafeEmerald else SuppliesAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Top-right Controls (Compass, Zoom +, Zoom -, Center GPS)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = CyberNavySurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, CyberGlassBorder),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Navigation, "North", tint = SosCrimson, modifier = Modifier.size(18.dp))
                    }
                }
                MapControlButton(Icons.Rounded.Add, "Zoom in") {
                    zoom = (zoom + 1).coerceAtMost(18)
                    pinchScale = 1f
                }
                MapControlButton(Icons.Rounded.Remove, "Zoom out") {
                    zoom = (zoom - 1).coerceAtLeast(4)
                    pinchScale = 1f
                }
                MapControlButton(Icons.Rounded.MyLocation, "Center on GPS") {
                    onRefreshGps()
                    centerLat = state.gpsLat ?: userLat
                    centerLon = state.gpsLon ?: userLon
                    zoom = 16
                    pinchScale = 1f
                }
            }

            // Selected Marker Detail Sheet
            selectedMarker?.let { marker ->
                val distMeters = OsmTileCache.haversineMeters(userLat, userLon, marker.latitude, marker.longitude)
                val bearing = OsmTileCache.bearingCompass(userLat, userLon, marker.latitude, marker.longitude)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberNavySurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = marker.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SunlightInk,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { selectedMarker = null }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.Close, "Close", tint = SunlightMuted)
                            }
                        }
                        Text(text = marker.subtitle, style = MaterialTheme.typography.bodySmall, color = SunlightMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = "$bearing • ${OsmTileCache.formatDistance(distMeters)}",
                                containerColor = MeshSkyContainer,
                                contentColor = MeshSkyInk,
                                borderColor = NeonCyan.copy(alpha = 0.4f)
                            )
                            StatusPill(
                                text = if (marker.isLiveMeshData) "LIVE MESH" else marker.lastUpdatedText,
                                containerColor = if (marker.isVerified) SafeBadgeBg else SosBadgeBg,
                                contentColor = if (marker.isVerified) SafeBadgeText else SosBadgeText,
                                borderColor = if (marker.isVerified) SafeBadgeBorder else SosBadgeBorder
                            )
                        }
                        Button(
                            onClick = {
                                routeTarget = marker
                                onShowMessage("Bearing $bearing (${OsmTileCache.formatDistance(distMeters)}). Verify road safety visually.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Directions, null, tint = Color(0xFF031522), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Plot Evacuation Bearing", color = Color(0xFF031522), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapFilterChip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) accent.copy(alpha = 0.18f) else CyberNavySurface,
        border = BorderStroke(1.dp, if (active) accent else CyberGlassBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) accent else SunlightMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = CyberNavySurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CyberGlassBorder),
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDesc, tint = NeonCyan, modifier = Modifier.size(20.dp))
        }
    }
}

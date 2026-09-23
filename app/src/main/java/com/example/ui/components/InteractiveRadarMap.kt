package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Carrier
import com.example.model.CellTech
import com.example.model.CellTower
import com.example.model.DistanceUnit
import com.example.model.MapLayerType
import com.example.model.UserLocation
import com.example.ui.MapViewportState
import com.example.ui.theme.*
import kotlin.math.*

@OptIn(ExperimentalTextApi::class)
@Composable
fun InteractiveRadarMap(
  userLocation: UserLocation,
  connectedTower: CellTower?,
  nearbyTowers: List<CellTower>,
  allTowers: List<CellTower>,
  allProviders: List<Carrier>,
  selectedProviderIds: Set<String>,
  onToggleProvider: (String) -> Unit,
  onSelectAllProviders: () -> Unit,
  selectedTower: CellTower?,
  viewportState: MapViewportState,
  deviceHeading: Float,
  onTowerClick: (CellTower) -> Unit,
  onMapPan: (Float, Float) -> Unit,
  onMapZoom: (Float) -> Unit,
  onResetToUser: () -> Unit,
  onToggleHeadingUp: () -> Unit,
  onToggleRangeRings: () -> Unit,
  onZoomIn: () -> Unit,
  onZoomOut: () -> Unit,
  onOpenConnectedTowerDetails: () -> Unit = {},
  mapLayerType: MapLayerType = MapLayerType.TACTICAL_RADAR,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC,
  onOpenLayerSelector: () -> Unit = {},
  onSelectMapLayer: (MapLayerType) -> Unit = {},
  onToggleDistanceUnit: () -> Unit = {},
  onSelectDistanceUnit: (DistanceUnit) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val density = LocalDensity.current
  val textMeasurer = rememberTextMeasurer()
  var tileRefreshTrigger by remember { mutableStateOf(0) }
  var showLayerSheet by remember { mutableStateOf(false) }

  // Pulsing animation for connected tower and user beacon
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseRadiusFraction by infiniteTransition.animateFloat(
    initialValue = 0.7f,
    targetValue = 1.35f,
    animationSpec = infiniteRepeatable(
      animation = tween(1800, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "pulse_radius"
  )
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.8f,
    targetValue = 0.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1800, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "pulse_alpha"
  )

  // Radar sweep animation
  val radarSweepAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(6000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "radar_sweep"
  )

  // Map state to resolve tap targets on screen
  var currentTowerScreenPositions by remember {
    mutableStateOf<List<Pair<CellTower, Offset>>>(emptyList())
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(TechDarkBg)
      .testTag("interactive_radar_map")
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          detectTransformGestures { _, pan, zoom, _ ->
            if (pan != Offset.Zero) {
              onMapPan(pan.x, pan.y)
            }
            if (zoom != 1f) {
              onMapZoom(zoom)
            }
          }
        }
        .pointerInput(currentTowerScreenPositions) {
          detectTapGestures { tapOffset ->
            // Find if any tower was tapped within 40dp radius
            val hitRadiusPx = 36.dp.toPx()
            val tappedTower = currentTowerScreenPositions.firstOrNull { (_, screenPos) ->
              (tapOffset - screenPos).getDistance() <= hitRadiusPx
            }
            if (tappedTower != null) {
              onTowerClick(tappedTower.first)
            }
          }
        }
    ) {
      val center = Offset(size.width / 2f + viewportState.offsetX, size.height / 2f + viewportState.offsetY)
      // Pixels per meter: at zoom 1.0f, 1000 meters fits in approx 350px
      val basePixelsPerMeter = (size.minDimension / 1800f) * viewportState.zoomLevel

      val rotationAngle = if (viewportState.isHeadingUp) -deviceHeading else 0f

      rotate(degrees = rotationAngle, pivot = center) {
        // 0. Render Map Layer (OpenStreetMap / Satellite / Topographical / Hybrid)
        if (mapLayerType != MapLayerType.TACTICAL_RADAR) {
          drawMapLayerTiles(
            layer = mapLayerType,
            userLat = userLocation.latitude,
            userLng = userLocation.longitude,
            zoomLevel = viewportState.zoomLevel,
            mapCenter = center,
            pixelsPerMeter = basePixelsPerMeter,
            canvasSize = size,
            textMeasurer = textMeasurer,
            distanceUnit = distanceUnit,
            onTileLoaded = { tileRefreshTrigger++ }
          )
        }

        // 1. Draw Range Rings & Circular Radar Grid
        if (viewportState.showRangeRings) {
          drawRadarGrid(center, basePixelsPerMeter, textMeasurer, distanceUnit)
        }

        // 2. Draw Radar Sweep Line
        drawRadarSweep(center, basePixelsPerMeter * 2000f, radarSweepAngle)

        // 3. Compute and draw towers
        val allTowers = mutableListOf<CellTower>()
        connectedTower?.let { allTowers.add(it) }
        allTowers.addAll(nearbyTowers)

        val towerPositions = mutableListOf<Pair<CellTower, Offset>>()

        allTowers.forEach { tower ->
          val screenPos = calculateScreenPosition(
            userLat = userLocation.latitude,
            userLng = userLocation.longitude,
            towerLat = tower.latitude,
            towerLng = tower.longitude,
            mapCenter = center,
            pixelsPerMeter = basePixelsPerMeter
          )
          towerPositions.add(tower to screenPos)

          // Draw Sector Beams if enabled
          if (viewportState.showSectorBeams) {
            drawTowerSectorLobes(screenPos, tower, basePixelsPerMeter)
          }
        }

        // Keep track of screen positions for tap detection
        currentTowerScreenPositions = towerPositions

        // 4. Draw Connection Beam from User to Connected Tower
        connectedTower?.let { conn ->
          val connPos = towerPositions.firstOrNull { it.first.id == conn.id }?.second
          if (connPos != null) {
            drawConnectionBeam(center, connPos, conn, pulseAlpha, textMeasurer, distanceUnit)
          }
        }

        // 5. Draw Navigation Vector to Selected Tower (if different from connected)
        selectedTower?.let { sel ->
          if (!sel.isConnected) {
            val selPos = towerPositions.firstOrNull { it.first.id == sel.id }?.second
            if (selPos != null) {
              drawNavigationVector(center, selPos, sel, textMeasurer, distanceUnit)
            }
          }
        }

        // 6. Draw Tower Markers
        towerPositions.forEach { (tower, pos) ->
          val isSelected = tower.id == selectedTower?.id
          drawTowerMarker(
            pos = pos,
            tower = tower,
            isSelected = isSelected,
            pulseRadiusFraction = if (tower.isConnected) pulseRadiusFraction else 1.0f,
            pulseAlpha = if (tower.isConnected) pulseAlpha else 0.0f,
            textMeasurer = textMeasurer,
            distanceUnit = distanceUnit
          )
        }

        // 7. Draw User Marker at center
        drawUserMarker(center, userLocation, deviceHeading, viewportState.isHeadingUp, pulseRadiusFraction, pulseAlpha)
      }
    }

    // Overlay: Top Controls & Multi-Provider Filter Bar
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Cardinal Direction North Indicator
          Card(
            colors = CardDefaults.cardColors(containerColor = TechDarkSurface.copy(alpha = 0.9f)),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Navigation,
                contentDescription = "North",
                tint = if (viewportState.isHeadingUp) CyanNeon else AmberWarning,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (viewportState.isHeadingUp) "HDG ${deviceHeading.roundToInt()}°" else "NORTH UP",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = TextPrimaryDark
              )
            }
          }

          // Quick Unit Toggle Button (Meters/Km vs Feet/Miles)
          Card(
            onClick = onToggleDistanceUnit,
            colors = CardDefaults.cardColors(containerColor = TechDarkSurface.copy(alpha = 0.92f)),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f)),
            modifier = Modifier.testTag("map_unit_toggle_chip")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Straighten,
                contentDescription = "Toggle Units",
                tint = CyanNeon,
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = distanceUnit.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = CyanNeon
              )
            }
          }

          // Active Layer Chip (Opens Sheet)
          Card(
            onClick = {
              showLayerSheet = true
              onOpenLayerSelector()
            },
            colors = CardDefaults.cardColors(containerColor = TechDarkSurface.copy(alpha = 0.95f)),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, ElectricGreen),
            modifier = Modifier.testTag("map_layer_chip")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = null,
                tint = ElectricGreen,
                modifier = Modifier.size(15.dp)
              )
              Text(
                text = "Layers",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = ElectricGreen
              )
              Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = ElectricGreen,
                modifier = Modifier.size(14.dp)
              )
            }
          }
        }

        // Range Scale Badge with selected DistanceUnit
        Card(
          colors = CardDefaults.cardColors(containerColor = TechDarkSurface.copy(alpha = 0.9f)),
          shape = RoundedCornerShape(10.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder)
        ) {
          Text(
            text = "${String.format("%.1fx", viewportState.zoomLevel)} • ${distanceUnit.formatRadius(1000 / viewportState.zoomLevel.toDouble())}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
            color = CyanNeon,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
          )
        }
      }

      // Provider Multi-Select Filter Bar
      ProviderFilterBar(
        allProviders = allProviders,
        selectedProviderIds = selectedProviderIds,
        allTowers = allTowers,
        onToggleProvider = onToggleProvider,
        onSelectAllProviders = onSelectAllProviders,
        modifier = Modifier.fillMaxWidth()
      )

      // Connected Cell Tower Quick-Banner (Shows Cell ID, RSSI, Network Technology)
      if (connectedTower != null) {
        Surface(
          onClick = onOpenConnectedTowerDetails,
          color = TechDarkSurface.copy(alpha = 0.95f),
          shape = RoundedCornerShape(12.dp),
          border = androidx.compose.foundation.BorderStroke(1.2.dp, ElectricGreen.copy(alpha = 0.8f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("map_connected_tower_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(ElectricGreen)
              )
              Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = "CONNECTED",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                    color = ElectricGreen,
                    fontSize = 10.sp
                  )
                  Text(
                    text = "Cell ID: ${connectedTower.cellId}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyanNeon,
                    fontSize = 11.sp
                  )
                }
                Text(
                  text = "Tech: ${connectedTower.networkTechnologyDisplay} • ${connectedTower.operatorName}",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondaryDark,
                  fontSize = 11.sp
                )
              }
            }

            // Compact Dynamic Signal readout (RSSI)
            CompactDynamicSignalBadge(
              rssiDbm = connectedTower.rssiDbm,
              networkTech = connectedTower.technology.displayName
            )
          }
        }
      }
    }

    // Floating Map Controls (Zoom, Re-center, Compass toggle)
    Column(
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      IconButton(
        onClick = onZoomIn,
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(TechDarkSurfaceVariant)
          .testTag("map_zoom_in")
      ) {
        Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = TextPrimaryDark)
      }

      IconButton(
        onClick = onZoomOut,
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(TechDarkSurfaceVariant)
          .testTag("map_zoom_out")
      ) {
        Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = TextPrimaryDark)
      }

      IconButton(
        onClick = onResetToUser,
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(TechDarkSurfaceVariant)
          .testTag("map_recenter")
      ) {
        Icon(Icons.Default.MyLocation, contentDescription = "Center on Location", tint = CyanNeon)
      }

      IconButton(
        onClick = onToggleHeadingUp,
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(if (viewportState.isHeadingUp) CyanNeon.copy(alpha = 0.2f) else TechDarkSurfaceVariant)
          .testTag("map_toggle_heading")
      ) {
        Icon(
          Icons.Default.Explore,
          contentDescription = "Toggle Heading Mode",
          tint = if (viewportState.isHeadingUp) CyanNeon else TextSecondaryDark
        )
      }

      IconButton(
        onClick = onToggleRangeRings,
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(if (viewportState.showRangeRings) BlueRadar.copy(alpha = 0.2f) else TechDarkSurfaceVariant)
          .testTag("map_toggle_rings")
      ) {
        Icon(
          Icons.Default.TrackChanges,
          contentDescription = "Toggle Range Rings",
          tint = if (viewportState.showRangeRings) CyanNeon else TextSecondaryDark
        )
      }

      // Map Layer & Topo Switcher Floating Button
      Surface(
        onClick = {
          showLayerSheet = true
          onOpenLayerSelector()
        },
        shape = RoundedCornerShape(12.dp),
        color = TechDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, ElectricGreen),
        shadowElevation = 6.dp,
        modifier = Modifier.testTag("map_layer_button")
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(
            Icons.Default.Layers,
            contentDescription = "Map Layers (Satellite, Topo, OSM)",
            tint = ElectricGreen,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            "LAYERS",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 8.sp),
            color = ElectricGreen
          )
        }
      }
    }

    // Mini Legend at bottom left of map with Provider Colors
    Row(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(14.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(TechDarkSurface.copy(alpha = 0.95f))
        .border(1.dp, TechDarkBorder, RoundedCornerShape(8.dp))
        .padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(ElectricGreen)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Serving", style = MaterialTheme.typography.labelSmall, color = TextPrimaryDark, fontSize = 10.sp)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(Color(0xFFEA0A8E))
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("T-Mo", style = MaterialTheme.typography.labelSmall, color = TextPrimaryDark, fontSize = 10.sp)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(Color(0xFFCD040B))
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("VZW", style = MaterialTheme.typography.labelSmall, color = TextPrimaryDark, fontSize = 10.sp)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(Color(0xFF00A8E0))
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("AT&T", style = MaterialTheme.typography.labelSmall, color = TextPrimaryDark, fontSize = 10.sp)
      }
    }

    // Modal Bottom Sheet for Layer Selection & Unit Preference
    if (showLayerSheet) {
      MapLayerSelectorSheet(
        currentLayer = mapLayerType,
        onSelectLayer = { layer ->
          onSelectMapLayer(layer)
          showLayerSheet = false
        },
        currentUnit = distanceUnit,
        onSelectUnit = { unit ->
          onSelectDistanceUnit(unit)
        },
        onDismiss = { showLayerSheet = false }
      )
    }
  }
}

private fun calculateScreenPosition(
  userLat: Double,
  userLng: Double,
  towerLat: Double,
  towerLng: Double,
  mapCenter: Offset,
  pixelsPerMeter: Float
): Offset {
  val latDiff = towerLat - userLat
  val lngDiff = towerLng - userLng

  // Conversion: 1 degree latitude ~ 111,139 meters
  val metersNorth = latDiff * 111139.0
  // 1 degree longitude ~ 111,139 * cos(lat) meters
  val metersEast = lngDiff * (111139.0 * cos(Math.toRadians(userLat)))

  // On screen canvas: +X is East, -Y is North
  val screenX = mapCenter.x + (metersEast * pixelsPerMeter).toFloat()
  val screenY = mapCenter.y - (metersNorth * pixelsPerMeter).toFloat()

  return Offset(screenX, screenY)
}

private fun DrawScope.drawMapLayerTiles(
  layer: MapLayerType,
  userLat: Double,
  userLng: Double,
  zoomLevel: Float,
  mapCenter: Offset,
  pixelsPerMeter: Float,
  canvasSize: androidx.compose.ui.geometry.Size,
  textMeasurer: TextMeasurer,
  distanceUnit: DistanceUnit,
  onTileLoaded: () -> Unit
) {
  // Determine slippy map zoom (zoom level 1.0f is approx zoom 15)
  val tileZoom = (15 + round(ln(zoomLevel.toDouble().coerceAtLeast(0.1)) / ln(2.0))).toInt().coerceIn(13, 17)

  val centerTileX = MapTileManager.lonToTileX(userLng, tileZoom)
  val centerTileY = MapTileManager.latToTileY(userLat, tileZoom)

  // Draw 5x5 tile window around current view
  for (dx in -2..2) {
    for (dy in -2..2) {
      val tileX = centerTileX + dx
      val tileY = centerTileY + dy

      val tileWestLon = MapTileManager.tileXToLon(tileX, tileZoom)
      val tileNorthLat = MapTileManager.tileYToLat(tileY, tileZoom)
      val tileEastLon = MapTileManager.tileXToLon(tileX + 1, tileZoom)
      val tileSouthLat = MapTileManager.tileYToLat(tileY + 1, tileZoom)

      val topLeft = calculateScreenPosition(userLat, userLng, tileNorthLat, tileWestLon, mapCenter, pixelsPerMeter)
      val bottomRight = calculateScreenPosition(userLat, userLng, tileSouthLat, tileEastLon, mapCenter, pixelsPerMeter)

      val tileWidth = (bottomRight.x - topLeft.x)
      val tileHeight = (bottomRight.y - topLeft.y)

      if (tileWidth > 1f && tileHeight > 1f) {
        val tileBitmap = MapTileManager.getTile(layer, tileZoom, tileX, tileY, onTileLoaded)
        if (tileBitmap != null) {
          drawImage(
            image = tileBitmap,
            dstOffset = androidx.compose.ui.unit.IntOffset(topLeft.x.toInt(), topLeft.y.toInt()),
            dstSize = androidx.compose.ui.unit.IntSize(tileWidth.toInt(), tileHeight.toInt()),
            alpha = if (layer == MapLayerType.SATELLITE || layer == MapLayerType.HYBRID) 0.85f else 0.95f
          )
        } else {
          // Placeholder styled for the layer while fetching
          val placeholderColor = when (layer) {
            MapLayerType.SATELLITE, MapLayerType.HYBRID -> Color(0xFF14201E)
            MapLayerType.TOPOGRAPHICAL -> Color(0xFF172421)
            MapLayerType.OPEN_STREET_MAP -> Color(0xFF1B232E)
            else -> TechDarkBg
          }
          drawRect(
            color = placeholderColor,
            topLeft = topLeft,
            size = androidx.compose.ui.geometry.Size(tileWidth, tileHeight)
          )
        }
      }
    }
  }

  // If layer is Topographical, draw terrain elevation contour lines
  if (layer == MapLayerType.TOPOGRAPHICAL) {
    drawTopographicalContours(mapCenter, pixelsPerMeter, canvasSize, textMeasurer, distanceUnit)
  }

  // Subtle dark overlay to ensure cell tower markers, sectors, and beams remain ultra sharp & high contrast
  drawRect(
    color = TechDarkBg.copy(alpha = if (layer == MapLayerType.OPEN_STREET_MAP) 0.35f else 0.45f),
    topLeft = Offset.Zero,
    size = canvasSize
  )
}

private fun DrawScope.drawTopographicalContours(
  center: Offset,
  pixelsPerMeter: Float,
  canvasSize: androidx.compose.ui.geometry.Size,
  textMeasurer: TextMeasurer,
  distanceUnit: DistanceUnit
) {
  val contourColor = Color(0xFF386650).copy(alpha = 0.55f)
  val indexContourColor = Color(0xFF5CA37B).copy(alpha = 0.85f)

  // Draw organic elevation contour rings
  val baseElevations = listOf(160, 180, 200, 220, 240, 260, 280, 300)
  baseElevations.forEachIndexed { idx, elevMeters ->
    val isIndexContour = idx % 2 == 0
    val path = Path()
    val radius = (140f + idx * 150f) * (pixelsPerMeter / 0.5f).coerceIn(0.6f, 1.8f)
    val points = 36
    for (i in 0..points) {
      val angle = (i * 360f / points) * (PI / 180f)
      val perturbation = 1.0 + 0.12 * sin(3 * angle) + 0.08 * cos(5 * angle)
      val r = radius * perturbation.toFloat()
      val px = center.x + r * cos(angle).toFloat()
      val py = center.y + r * sin(angle).toFloat()
      if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(
      path = path,
      color = if (isIndexContour) indexContourColor else contourColor,
      style = Stroke(width = if (isIndexContour) 1.8.dp.toPx() else 1.0.dp.toPx())
    )

    if (isIndexContour) {
      val elevLabel = distanceUnit.formatHeight(elevMeters)
      val labelResult = textMeasurer.measure(
        AnnotatedString(elevLabel),
        style = TextStyle(color = indexContourColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
      )
      drawText(
        textLayoutResult = labelResult,
        topLeft = Offset(center.x + radius * 0.95f, center.y - 12f)
      )
    }
  }
}

private fun DrawScope.drawRadarGrid(
  center: Offset,
  pixelsPerMeter: Float,
  textMeasurer: TextMeasurer,
  distanceUnit: DistanceUnit
) {
  val ringsMeters = if (distanceUnit == DistanceUnit.IMPERIAL) {
    // 500 ft (152.4m), 1000 ft (304.8m), 2500 ft (762m), 1 mi (1609.34m), 2 mi (3218.69m)
    listOf(152.4, 304.8, 762.0, 1609.34, 3218.69)
  } else {
    listOf(250.0, 500.0, 1000.0, 1500.0, 2000.0)
  }
  val ringColor = TechDarkBorder.copy(alpha = 0.65f)

  ringsMeters.forEach { distMeters ->
    val radiusPx = (distMeters * pixelsPerMeter).toFloat()
    drawCircle(
      color = ringColor,
      radius = radiusPx,
      center = center,
      style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f))
    )

    // Label ring distance with chosen DistanceUnit
    val label = distanceUnit.formatRing(distMeters)
    val textResult = textMeasurer.measure(
      AnnotatedString(label),
      style = TextStyle(color = TextMutedDark, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    )
    drawText(
      textLayoutResult = textResult,
      topLeft = Offset(center.x + 8f, center.y - radiusPx - textResult.size.height - 2f)
    )
  }

  // Crosshairs
  val maxRadius = 2000f * pixelsPerMeter
  drawLine(
    color = TechDarkBorder.copy(alpha = 0.5f),
    start = Offset(center.x - maxRadius, center.y),
    end = Offset(center.x + maxRadius, center.y),
    strokeWidth = 1.dp.toPx()
  )
  drawLine(
    color = TechDarkBorder.copy(alpha = 0.5f),
    start = Offset(center.x, center.y - maxRadius),
    end = Offset(center.x, center.y + maxRadius),
    strokeWidth = 1.dp.toPx()
  )
}

private fun DrawScope.drawRadarSweep(center: Offset, radius: Float, angle: Float) {
  val rad = Math.toRadians(angle.toDouble())
  val endX = center.x + (radius * cos(rad)).toFloat()
  val endY = center.y + (radius * sin(rad)).toFloat()

  drawLine(
    brush = Brush.linearGradient(
      colors = listOf(CyanNeon.copy(alpha = 0.45f), Color.Transparent),
      start = center,
      end = Offset(endX, endY)
    ),
    start = center,
    end = Offset(endX, endY),
    strokeWidth = 1.5.dp.toPx()
  )
}

private fun DrawScope.drawTowerSectorLobes(
  pos: Offset,
  tower: CellTower,
  pixelsPerMeter: Float
) {
  val lobeRadius = (tower.coverageRadiusMeters.coerceAtMost(900.0) * pixelsPerMeter * 0.55f).toFloat()
  val lobeColor = if (tower.isConnected) ElectricGreen.copy(alpha = 0.12f) else CyanNeon.copy(alpha = 0.08f)

  tower.azimuthSectors.forEach { azimuth ->
    val startAngle = (azimuth - 35f - 90f + 360f) % 360f // -90 because 0 deg is North (-Y)
    drawArc(
      color = lobeColor,
      startAngle = startAngle,
      sweepAngle = 70f,
      useCenter = true,
      topLeft = Offset(pos.x - lobeRadius, pos.y - lobeRadius),
      size = androidx.compose.ui.geometry.Size(lobeRadius * 2f, lobeRadius * 2f)
    )
  }
}

private fun DrawScope.drawConnectionBeam(
  userPos: Offset,
  towerPos: Offset,
  tower: CellTower,
  pulseAlpha: Float,
  textMeasurer: TextMeasurer,
  distanceUnit: DistanceUnit
) {
  // Glowing line connecting user to serving tower
  drawLine(
    brush = Brush.linearGradient(
      colors = listOf(BlueRadar, ElectricGreen)
    ),
    start = userPos,
    end = towerPos,
    strokeWidth = 2.5.dp.toPx(),
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
  )

  // Distance badge on the ray
  val midPoint = Offset((userPos.x + towerPos.x) / 2f, (userPos.y + towerPos.y) / 2f)
  val badgeText = "${distanceUnit.formatDistance(tower.distanceMeters)} • ${tower.rsrpDbm} dBm"
  val textResult = textMeasurer.measure(
    AnnotatedString(badgeText),
    style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
  )

  val padding = 6.dp.toPx()
  drawRoundRect(
    color = TechDarkBg.copy(alpha = 0.9f),
    topLeft = Offset(midPoint.x - textResult.size.width / 2f - padding, midPoint.y - textResult.size.height / 2f - padding / 2f),
    size = androidx.compose.ui.geometry.Size(textResult.size.width + padding * 2f, textResult.size.height + padding),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
  )
  drawRoundRect(
    color = ElectricGreen,
    topLeft = Offset(midPoint.x - textResult.size.width / 2f - padding, midPoint.y - textResult.size.height / 2f - padding / 2f),
    size = androidx.compose.ui.geometry.Size(textResult.size.width + padding * 2f, textResult.size.height + padding),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
    style = Stroke(width = 1.dp.toPx())
  )
  drawText(
    textLayoutResult = textResult,
    topLeft = Offset(midPoint.x - textResult.size.width / 2f, midPoint.y - textResult.size.height / 2f)
  )
}

private fun DrawScope.drawNavigationVector(
  userPos: Offset,
  towerPos: Offset,
  targetTower: CellTower,
  textMeasurer: TextMeasurer,
  distanceUnit: DistanceUnit
) {
  // High visibility guiding arrow to the selected tower to move closer to
  drawLine(
    brush = Brush.linearGradient(
      colors = listOf(CyanNeon, AmberWarning)
    ),
    start = userPos,
    end = towerPos,
    strokeWidth = 3.dp.toPx(),
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f), 0f)
  )

  // Floating guidance label
  val badgePoint = Offset(userPos.x + (towerPos.x - userPos.x) * 0.6f, userPos.y + (towerPos.y - userPos.y) * 0.6f)
  val badgeText = "Target: ${distanceUnit.formatDistance(targetTower.distanceMeters)} (${targetTower.cardinalDirection})"
  val textResult = textMeasurer.measure(
    AnnotatedString(badgeText),
    style = TextStyle(color = AmberWarning, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
  )

  val padding = 6.dp.toPx()
  drawRoundRect(
    color = TechDarkBg.copy(alpha = 0.95f),
    topLeft = Offset(badgePoint.x - textResult.size.width / 2f - padding, badgePoint.y - textResult.size.height / 2f - padding / 2f),
    size = androidx.compose.ui.geometry.Size(textResult.size.width + padding * 2f, textResult.size.height + padding),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
  )
  drawRoundRect(
    color = AmberWarning,
    topLeft = Offset(badgePoint.x - textResult.size.width / 2f - padding, badgePoint.y - textResult.size.height / 2f - padding / 2f),
    size = androidx.compose.ui.geometry.Size(textResult.size.width + padding * 2f, textResult.size.height + padding),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
    style = Stroke(width = 1.2.dp.toPx())
  )
  drawText(
    textLayoutResult = textResult,
    topLeft = Offset(badgePoint.x - textResult.size.width / 2f, badgePoint.y - textResult.size.height / 2f)
  )
}

private fun DrawScope.drawTowerMarker(
  pos: Offset,
  tower: CellTower,
  isSelected: Boolean,
  pulseRadiusFraction: Float,
  pulseAlpha: Float,
  textMeasurer: TextMeasurer,
  distanceUnit: DistanceUnit
) {
  val carrierColor = when (tower.carrierId) {
    "tmobile" -> Color(0xFFEA0A8E)
    "verizon" -> Color(0xFFCD040B)
    "att" -> Color(0xFF00A8E0)
    else -> when (tower.technology) {
      CellTech.NR_5G -> CyanNeon
      CellTech.LTE_4G -> Color(0xFF64B5F6)
      else -> AmberWarning
    }
  }
  val baseColor = if (tower.isConnected) ElectricGreen else carrierColor

  // Pulse ring for connected or selected tower
  if (tower.isConnected || isSelected) {
    val ringColor = if (tower.isConnected) ElectricGreen else AmberWarning
    drawCircle(
      color = ringColor.copy(alpha = pulseAlpha),
      radius = 28.dp.toPx() * pulseRadiusFraction,
      center = pos,
      style = Stroke(width = 2.dp.toPx())
    )
  }

  // Outer ring
  val markerRadius = if (isSelected) 18.dp.toPx() else 14.dp.toPx()
  drawCircle(
    color = TechDarkSurface,
    radius = markerRadius,
    center = pos
  )
  drawCircle(
    color = if (isSelected) AmberWarning else baseColor,
    radius = markerRadius,
    center = pos,
    style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.8.dp.toPx())
  )

  // Center core
  drawCircle(
    color = baseColor,
    radius = if (isSelected) 8.dp.toPx() else 6.dp.toPx(),
    center = pos
  )

  // Label under tower marker
  val nameText = if (tower.isConnected) "SERVING" else "${tower.operatorName.take(4).uppercase()} ${tower.technology.generation}"
  val labelResult = textMeasurer.measure(
    AnnotatedString(nameText),
    style = TextStyle(
      color = if (tower.isConnected) ElectricGreen else (if (isSelected) AmberWarning else TextSecondaryDark),
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold
    )
  )
  drawText(
    textLayoutResult = labelResult,
    topLeft = Offset(pos.x - labelResult.size.width / 2f, pos.y + markerRadius + 3.dp.toPx())
  )
}

private fun DrawScope.drawUserMarker(
  center: Offset,
  userLocation: UserLocation,
  heading: Float,
  isHeadingUp: Boolean,
  pulseRadiusFraction: Float,
  pulseAlpha: Float
) {
  // Animated radar beacon ripple
  drawCircle(
    color = BlueRadar.copy(alpha = pulseAlpha * 0.6f),
    radius = 32.dp.toPx() * pulseRadiusFraction,
    center = center,
    style = Stroke(width = 2.dp.toPx())
  )

  // Heading pointer cone (if not in heading-up mode)
  if (!isHeadingUp) {
    val coneAngle = 50f
    val startAngle = (heading - coneAngle / 2f - 90f + 360f) % 360f
    val coneRadius = 38.dp.toPx()
    drawArc(
      brush = Brush.radialGradient(
        colors = listOf(CyanNeon.copy(alpha = 0.4f), Color.Transparent),
        center = center,
        radius = coneRadius
      ),
      startAngle = startAngle,
      sweepAngle = coneAngle,
      useCenter = true,
      topLeft = Offset(center.x - coneRadius, center.y - coneRadius),
      size = androidx.compose.ui.geometry.Size(coneRadius * 2f, coneRadius * 2f)
    )
  }

  // Core user dot
  drawCircle(
    color = TechDarkBg,
    radius = 11.dp.toPx(),
    center = center
  )
  drawCircle(
    color = BlueRadar,
    radius = 9.dp.toPx(),
    center = center
  )
  drawCircle(
    color = Color.White,
    radius = 4.dp.toPx(),
    center = center
  )
}

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CellTower
import com.example.model.DistanceUnit
import com.example.ui.theme.*
import kotlin.math.*

@Composable
fun MoveCloserHUD(
  targetTower: CellTower?,
  connectedTower: CellTower?,
  nearbyTowers: List<CellTower>,
  deviceHeading: Float,
  isWalkingSimulationActive: Boolean,
  onSelectTower: (CellTower) -> Unit,
  onStepCloser: (Double) -> Unit,
  onToggleSimulation: () -> Unit,
  onOpenMap: () -> Unit,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC,
  modifier: Modifier = Modifier
) {
  val scrollState = rememberScrollState()

  // Target tower selection fallback if none selected
  val effectiveTarget = targetTower ?: nearbyTowers.filter { it.isLocationAvailable }.minByOrNull { it.distanceMeters }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(TechDarkBg)
      .verticalScroll(scrollState)
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    if (effectiveTarget == null) {
      // Empty state
      Card(
        colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp)
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(Icons.Default.CellTower, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(48.dp))
          Spacer(modifier = Modifier.height(16.dp))
          Text("No Nearby Towers Detected", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
          Spacer(modifier = Modifier.height(8.dp))
          Text("Scan for nearby cellular towers belonging to your provider to navigate closer.", style = MaterialTheme.typography.bodyMedium, color = TextSecondaryDark, textAlign = TextAlign.Center)
        }
      }
      return@Column
    }

    // Header: Target Tower Info Card
    Card(
      colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, if (effectiveTarget.isConnected) ElectricGreen else CyanNeon.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        .testTag("target_tower_header_card")
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (effectiveTarget.isConnected) ElectricGreen else AmberWarning)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (effectiveTarget.isConnected) "CURRENTLY CONNECTED" else "TARGET TOWER TO MOVE CLOSER",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
              color = if (effectiveTarget.isConnected) ElectricGreen else AmberWarning
            )
          }

          SuggestionChip(
            onClick = {},
            label = { Text(effectiveTarget.technology.displayName, style = MaterialTheme.typography.labelSmall) },
            colors = SuggestionChipDefaults.suggestionChipColors(
              containerColor = TechDarkSurfaceVariant,
              labelColor = CyanNeon
            ),
            border = null
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = effectiveTarget.name,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = TextPrimaryDark
        )

        Text(
          text = "${effectiveTarget.operatorName} • Band ${effectiveTarget.primaryBand} • Mast ${distanceUnit.formatHeight(effectiveTarget.mastHeightMeters)}",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondaryDark
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Selector for switching target among same provider towers
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Other Same Provider Towers:",
            style = MaterialTheme.typography.labelSmall,
            color = TextMutedDark
          )
          nearbyTowers.take(3).forEach { tower ->
            val isCurrent = tower.id == effectiveTarget.id
            FilterChip(
              selected = isCurrent,
              onClick = { onSelectTower(tower) },
              label = { Text("${distanceUnit.formatDistance(tower.distanceMeters)} (${tower.cardinalDirection})", fontSize = 11.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyanNeon.copy(alpha = 0.2f),
                selectedLabelColor = CyanNeon
              )
            )
          }
        }
      }
    }

    // Compass Directional Pointer HUD
    DirectionalCompassDial(
      deviceHeading = deviceHeading,
      towerBearing = effectiveTarget.bearingDegrees.toFloat(),
      distanceMeters = effectiveTarget.distanceMeters,
      cardinalDir = effectiveTarget.cardinalDirection,
      distanceUnit = distanceUnit
    )

    // Signal Advantage Comparison Card
    SignalAdvantageCard(
      connectedTower = connectedTower,
      targetTower = effectiveTarget
    )

    // Movement & Walking Simulation Actions
    MovementControlCard(
      targetTower = effectiveTarget,
      isWalkingSimulationActive = isWalkingSimulationActive,
      onStepCloser = onStepCloser,
      onToggleSimulation = onToggleSimulation,
      onOpenMap = onOpenMap,
      distanceUnit = distanceUnit
    )
  }
}

@Composable
private fun DirectionalCompassDial(
  deviceHeading: Float,
  towerBearing: Float,
  distanceMeters: Double,
  cardinalDir: String,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC
) {
  // Angle relative to device heading: 0 means user is pointing straight at tower
  val relativeAngle = (towerBearing - deviceHeading + 360f) % 360f
  val isPointingAtTower = relativeAngle <= 15f || relativeAngle >= 345f

  // Guidance instruction text
  val guidanceText = when {
    isPointingAtTower -> "FACING DIRECTLY AT TOWER"
    relativeAngle < 180f -> "Turn ${relativeAngle.roundToInt()}° Right"
    else -> "Turn ${(360f - relativeAngle).roundToInt()}° Left"
  }

  val textMeasurer = rememberTextMeasurer()

  Card(
    colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("directional_compass_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = "DIRECTIONAL RADAR BEARING",
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
        color = TextSecondaryDark
      )

      Spacer(modifier = Modifier.height(16.dp))

      // Custom Compass Canvas
      Box(
        modifier = Modifier.size(240.dp),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val radius = size.minDimension / 2f - 16.dp.toPx()

          // Outer compass ring
          drawCircle(
            color = TechDarkBorder,
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
          )

          // Tick marks around dial
          for (deg in 0 until 360 step 30) {
            val isMajor = deg % 90 == 0
            val tickLen = if (isMajor) 14.dp.toPx() else 8.dp.toPx()
            val tickRad = Math.toRadians((deg - deviceHeading).toDouble())
            val start = Offset(
              center.x + ((radius - tickLen) * sin(tickRad)).toFloat(),
              center.y - ((radius - tickLen) * cos(tickRad)).toFloat()
            )
            val end = Offset(
              center.x + (radius * sin(tickRad)).toFloat(),
              center.y - (radius * cos(tickRad)).toFloat()
            )
            drawLine(
              color = if (isMajor) CyanNeon else TechDarkBorder,
              start = start,
              end = end,
              strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
            )
          }

          // Rotating Cardinal Direction Letters (N, E, S, W)
          val cardinals = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
          cardinals.forEach { (deg, label) ->
            val rad = Math.toRadians((deg - deviceHeading).toDouble())
            val textDist = radius - 24.dp.toPx()
            val textX = center.x + (textDist * sin(rad)).toFloat()
            val textY = center.y - (textDist * cos(rad)).toFloat()
            val textResult = textMeasurer.measure(
              text = label,
              style = androidx.compose.ui.text.TextStyle(
                color = if (label == "N") ElectricGreen else CyanNeon,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
              )
            )
            drawText(
              textLayoutResult = textResult,
              topLeft = Offset(textX - textResult.size.width / 2f, textY - textResult.size.height / 2f)
            )
          }

          // Rotating Direction Arrow to target tower
          rotate(degrees = relativeAngle, pivot = center) {
            // Target guidance beam
            drawLine(
              brush = Brush.verticalGradient(
                colors = listOf(
                  if (isPointingAtTower) ElectricGreen else CyanNeon,
                  Color.Transparent
                )
              ),
              start = Offset(center.x, center.y - radius + 10.dp.toPx()),
              end = center,
              strokeWidth = 4.dp.toPx()
            )

            // Dynamic Arrowhead pointing toward tower
            val arrowPath = Path().apply {
              moveTo(center.x, center.y - radius + 14.dp.toPx())
              lineTo(center.x - 16.dp.toPx(), center.y - radius + 40.dp.toPx())
              lineTo(center.x, center.y - radius + 32.dp.toPx())
              lineTo(center.x + 16.dp.toPx(), center.y - radius + 40.dp.toPx())
              close()
            }
            drawPath(
              path = arrowPath,
              color = if (isPointingAtTower) ElectricGreen else CyanNeon
            )
          }

          // Center Hub
          drawCircle(
            color = TechDarkSurfaceVariant,
            radius = 24.dp.toPx(),
            center = center
          )
          drawCircle(
            color = if (isPointingAtTower) ElectricGreen else BlueRadar,
            radius = 16.dp.toPx(),
            center = center
          )
          drawCircle(
            color = Color.White,
            radius = 6.dp.toPx(),
            center = center
          )
        }

        // Distance text inside dial center
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(top = 90.dp)
        ) {
          Text(
            text = distanceUnit.formatDistance(distanceMeters),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = TextPrimaryDark
          )
          Text(
            text = "$cardinalDir (${towerBearing.roundToInt()}°)",
            style = MaterialTheme.typography.labelSmall,
            color = CyanNeon
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Status Badge
      Surface(
        color = if (isPointingAtTower) ElectricGreen.copy(alpha = 0.15f) else TechDarkSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
          1.dp,
          if (isPointingAtTower) ElectricGreen else TechDarkBorder
        )
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = if (isPointingAtTower) Icons.Default.CheckCircle else Icons.Default.Navigation,
            contentDescription = null,
            tint = if (isPointingAtTower) ElectricGreen else AmberWarning,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = guidanceText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isPointingAtTower) ElectricGreen else TextPrimaryDark
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "HEADING: ${deviceHeading.roundToInt()}°  •  BEARING: ${towerBearing.roundToInt()}°",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
        color = CyanNeon
      )
    }
  }
}

@Composable
private fun SignalAdvantageCard(
  connectedTower: CellTower?,
  targetTower: CellTower
) {
  val currentRsrp = connectedTower?.rsrpDbm ?: -100
  // Potential RSRP when reaching within 80m of the target tower
  val targetRsrpAtBase = -74
  val gain = (targetRsrpAtBase - currentRsrp).coerceAtLeast(0)

  Card(
    colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("signal_advantage_card")
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "SIGNAL GAIN PREDICTION",
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp, fontWeight = FontWeight.Bold),
          color = TextSecondaryDark
        )
        Text(
          text = "+$gain dBm BOOST",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = ElectricGreen
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        // Current Connected Cell
        Column(modifier = Modifier.weight(1f)) {
          Text("CURRENT TOWER", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
          Spacer(modifier = Modifier.height(4.dp))
          Text("$currentRsrp dBm", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimaryDark)
          Text("${connectedTower?.signalBars ?: 1} of 4 bars", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
        }

        Icon(
          Icons.Default.ArrowForward,
          contentDescription = "To",
          tint = CyanNeon,
          modifier = Modifier.align(Alignment.CenterVertically).padding(horizontal = 8.dp)
        )

        // Target Tower Potential
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
          Text("AT TARGET TOWER", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
          Spacer(modifier = Modifier.height(4.dp))
          Text("$targetRsrpAtBase dBm", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ElectricGreen)
          Text("4 of 4 bars (Max)", style = MaterialTheme.typography.bodySmall, color = ElectricGreen)
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      LinearProgressIndicator(
        progress = { (targetTower.rsrpDbm + 120f) / 60f },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = ElectricGreen,
        trackColor = TechDarkSurfaceVariant
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Approaching this tower increases signal from ${targetTower.signalQualityLabel} to Excellent. Cellular handoff will automatically occur when within 180m.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondaryDark
      )
    }
  }
}

@Composable
private fun MovementControlCard(
  targetTower: CellTower,
  isWalkingSimulationActive: Boolean,
  onStepCloser: (Double) -> Unit,
  onToggleSimulation: () -> Unit,
  onOpenMap: () -> Unit,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("movement_control_card")
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = "MOVE CLOSER CONTROLS",
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp, fontWeight = FontWeight.Bold),
        color = TextSecondaryDark
      )

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Step Closer button formatted with distanceUnit
        Button(
          onClick = { onStepCloser(50.0) },
          colors = ButtonDefaults.buttonColors(containerColor = TechDarkSurfaceVariant),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .testTag("step_closer_button")
        ) {
          Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(distanceUnit.formatStepButton(50.0), color = TextPrimaryDark, fontSize = 12.sp)
        }

        // Live Walk Simulation Toggle
        Button(
          onClick = onToggleSimulation,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isWalkingSimulationActive) RedWeak else CyanNeon
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1.3f)
            .height(52.dp)
            .testTag("walk_simulation_button")
        ) {
          Icon(
            imageVector = if (isWalkingSimulationActive) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            tint = if (isWalkingSimulationActive) Color.White else TechDarkBg,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isWalkingSimulationActive) "Stop Walk" else "Simulate Walk",
            color = if (isWalkingSimulationActive) Color.White else TechDarkBg,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = onOpenMap,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanNeon),
        border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("view_on_radar_map_button")
      ) {
        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("View on Radar Map")
      }
    }
  }
}

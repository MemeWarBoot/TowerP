package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CellTower
import com.example.model.DistanceUnit
import com.example.ui.theme.*

/**
 * Detailed information card for the currently connected cell tower.
 * Explicitly displays:
 * - Cell ID
 * - Signal Strength (RSSI)
 * - Network Technology (e.g. LTE, NR)
 * - Plus additional RF metrics and dynamic indicator
 */
@Composable
fun ConnectedTowerDetailedCard(
  tower: CellTower,
  modifier: Modifier = Modifier,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC,
  onInspectClick: (() -> Unit)? = null
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .border(1.5.dp, ElectricGreen, RoundedCornerShape(16.dp))
      .then(if (onInspectClick != null) Modifier.clickable(onClick = onInspectClick) else Modifier)
      .testTag("connected_tower_detailed_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header: Serving Status and Technology Badge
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
              .background(ElectricGreen)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "CURRENTLY CONNECTED CELL TOWER",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
            color = ElectricGreen
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = Color(tower.technology.badgeColorHex).copy(alpha = 0.2f),
            shape = RoundedCornerShape(6.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(tower.technology.badgeColorHex))
          ) {
            Text(
              text = tower.technology.displayName,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color(tower.technology.badgeColorHex),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }

          Surface(
            color = Color(tower.locationSource.badgeColorHex).copy(alpha = 0.2f),
            shape = RoundedCornerShape(6.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(tower.locationSource.badgeColorHex))
          ) {
            Text(
              text = tower.locationSource.shortLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
              color = Color(tower.locationSource.badgeColorHex),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
          }
        }
      }

      // Tower Name and Operator
      Column {
        Text(
          text = tower.name,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = TextPrimaryDark
        )
        Text(
          text = "${tower.operatorName} • Band ${tower.primaryBand} • ${tower.frequencyMhz} MHz",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondaryDark
        )
        Text(
          text = "Coordinates: ${tower.coordinatesFormatted} • ${tower.locationSource.label}",
          style = MaterialTheme.typography.bodySmall,
          color = Color(tower.locationSource.badgeColorHex),
          fontSize = 11.sp
        )
      }

      // Mandatory Specific Fields Highlight Grid
      // 1. Cell ID | 2. Signal Strength (RSSI) | 3. Network Technology
      Surface(
        color = TechDarkBg,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          // Field 1: Cell ID
          Column(
            modifier = Modifier
              .weight(1f)
              .testTag("connected_cell_id_field"),
            horizontalAlignment = Alignment.Start
          ) {
            Text(
              text = "Cell ID",
              style = MaterialTheme.typography.labelSmall,
              color = TextMutedDark,
              fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = tower.cellIdFormatted,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = CyanNeon
            )
            Text(
              text = "PCI: ${tower.pci}",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondaryDark,
              fontSize = 10.sp
            )
          }

          VerticalDivider(
            color = TechDarkBorder,
            modifier = Modifier
              .height(44.dp)
              .width(1.dp)
          )

          // Field 2: Signal Strength (RSSI)
          Column(
            modifier = Modifier
              .weight(1.2f)
              .padding(horizontal = 8.dp)
              .testTag("connected_rssi_field"),
            horizontalAlignment = Alignment.Start
          ) {
            Text(
              text = "Signal Strength (RSSI)",
              style = MaterialTheme.typography.labelSmall,
              color = TextMutedDark,
              fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = tower.rssiFormatted,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = ElectricGreen
            )
            Text(
              text = "RSRP: ${tower.rsrpDbm} dBm",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondaryDark,
              fontSize = 10.sp
            )
          }

          VerticalDivider(
            color = TechDarkBorder,
            modifier = Modifier
              .height(44.dp)
              .width(1.dp)
          )

          // Field 3: Network Technology
          Column(
            modifier = Modifier
              .weight(1.1f)
              .testTag("connected_network_tech_field"),
            horizontalAlignment = Alignment.Start
          ) {
            Text(
              text = "Network Technology",
              style = MaterialTheme.typography.labelSmall,
              color = TextMutedDark,
              fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = tower.networkTechnologyDisplay,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color(tower.technology.badgeColorHex)
            )
            Text(
              text = "${tower.bandwidthMhz} MHz BW",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondaryDark,
              fontSize = 10.sp
            )
          }
        }
      }

      // Dynamic Signal Strength Indicator with real-time visual bars
      DynamicSignalStrengthIndicator(
        rssiDbm = tower.rssiDbm,
        rsrpDbm = tower.rsrpDbm,
        signalBars = tower.signalBars,
        signalQualityLabel = tower.signalQualityLabel,
        modifier = Modifier.fillMaxWidth()
      )

      // Footer: Proximity and Quick Action
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.NearMe, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Base Distance: ${distanceUnit.formatDistance(tower.distanceMeters)} (${tower.cardinalDirection}) • TA ${tower.timingAdvance}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondaryDark
          )
        }

        if (onInspectClick != null) {
          TextButton(
            onClick = onInspectClick,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.testTag("inspect_connected_tower_btn")
          ) {
            Text("Full Telemetry", color = CyanNeon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}

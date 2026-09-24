package com.example.ui.components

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TowerDetailSheet(
  tower: CellTower,
  onDismiss: () -> Unit,
  onMoveCloser: (CellTower) -> Unit,
  onStepCloser: (Double) -> Unit,
  onLocateOnMap: ((CellTower) -> Unit)? = null,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC,
  modifier: Modifier = Modifier
) {
  val scrollState = rememberScrollState()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = TechDarkSurface,
    contentColor = TextPrimaryDark,
    dragHandle = {
      Surface(
        modifier = Modifier
          .padding(vertical = 12.dp)
          .size(width = 36.dp, height = 4.dp),
        shape = RoundedCornerShape(2.dp),
        color = TechDarkBorder
      ) {}
    },
    modifier = modifier.testTag("tower_detail_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 8.dp)
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (tower.isConnected) ElectricGreen else CyanNeon)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (tower.isConnected) "SERVING CELL TOWER" else "NEARBY CARRIER TOWER",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
              color = if (tower.isConnected) ElectricGreen else CyanNeon
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = tower.name,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark
          )

          Text(
            text = "${tower.operatorName} • MCC ${tower.mcc} MNC ${tower.mnc}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryDark
          )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            color = Color(tower.technology.badgeColorHex).copy(alpha = 0.15f),
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(tower.technology.badgeColorHex))
          ) {
            Text(
              text = tower.technology.displayName,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = Color(tower.technology.badgeColorHex),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
          }

          Surface(
            color = Color(tower.locationSource.badgeColorHex).copy(alpha = 0.15f),
            shape = RoundedCornerShape(6.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(tower.locationSource.badgeColorHex))
          ) {
            Text(
              text = tower.locationSource.shortLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
              color = Color(tower.locationSource.badgeColorHex),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
      }

      // Proximity & Direction Banner
      Surface(
        color = TechDarkSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.NearMe, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("Proximity", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
              if (tower.isLocationAvailable) {
                Text(
                  "${distanceUnit.formatDistance(tower.distanceMeters)} (${tower.cardinalDirection})",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TextPrimaryDark
                )
              } else {
                Text(
                  "Coordinates Unavailable",
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = AmberWarning
                )
              }
            }
          }

          Column(horizontalAlignment = Alignment.End) {
            Text("Walking Estimate", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            Text(
              if (tower.isLocationAvailable) "~${tower.estimatedWalkingTimeMinutes} min walk" else "N/A",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = TextSecondaryDark
            )
          }
        }
      }

      // Location Source & Provenance
      Surface(
        color = TechDarkBg,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(tower.locationSource.badgeColorHex).copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "LOCATION PROVENANCE",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
              color = Color(tower.locationSource.badgeColorHex)
            )
            Text(
              text = tower.locationSource.label,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color(tower.locationSource.badgeColorHex)
            )
          }

          Text(
            text = tower.locationSource.description,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondaryDark,
            fontSize = 11.sp
          )

          HorizontalDivider(color = TechDarkBorder, thickness = 0.8.dp)

          DetailRow("Geographic Coordinates", tower.coordinatesFormatted)
          DetailRow("Infrastructure Site", tower.addressOrSiteDesc)
          if (tower.arfcn > 0) {
            DetailRow("Carrier Channel (ARFCN)", tower.arfcn.toString())
          }
        }
      }

      // Mandatory Fields Highlight Grid:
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
            .padding(vertical = 12.dp, horizontal = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Cell ID", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            Text(
              text = tower.cellIdFormatted,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = CyanNeon
            )
          }
          Column(modifier = Modifier.weight(1.2f)) {
            Text("Signal Strength (RSSI)", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            Text(
              text = tower.rssiFormatted,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = ElectricGreen
            )
          }
          Column(modifier = Modifier.weight(1.1f)) {
            Text("Network Technology", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            Text(
              text = tower.networkTechnologyDisplay,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color(tower.technology.badgeColorHex)
            )
          }
        }
      }

      // Dynamic Real-time Signal Strength Indicator
      DynamicSignalStrengthIndicator(
        rssiDbm = tower.rssiDbm,
        rsrpDbm = tower.rsrpDbm,
        signalBars = tower.signalBars,
        signalQualityLabel = tower.signalQualityLabel,
        modifier = Modifier.fillMaxWidth()
      )

      // RF Signal & Quality Metrics Grid
      Text(
        text = "DETAILED RF TELEMETRY",
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp, fontWeight = FontWeight.Bold),
        color = TextSecondaryDark
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        MetricItem(title = "RSRP", value = "${tower.rsrpDbm} dBm", color = Color(tower.signalQualityColorHex), modifier = Modifier.weight(1f))
        MetricItem(title = "RSSI", value = tower.rssiFormatted, color = ElectricGreen, modifier = Modifier.weight(1f))
        MetricItem(title = "RSRQ", value = "${tower.rsrqDb} dB", color = TextPrimaryDark, modifier = Modifier.weight(1f))
        MetricItem(title = "SINR", value = "${tower.sinrDb} dB", color = TextPrimaryDark, modifier = Modifier.weight(1f))
      }

      // Network Parameters
      Surface(
        color = TechDarkBg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, TechDarkBorder, RoundedCornerShape(12.dp))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          DetailRow("Cell Identity (CI)", tower.cellId.toString())
          DetailRow("Physical Cell ID (PCI)", tower.pci.toString())
          DetailRow("Tracking Area Code (TAC)", tower.tac.toString())
          DetailRow("Frequency Band", tower.primaryBand)
          DetailRow("Carrier Frequency", "${tower.frequencyMhz} MHz (${tower.bandwidthMhz} MHz BW)")
          DetailRow("Antenna Sectors", tower.azimuthSectors.joinToString("°, ") + "°")
          DetailRow("Mast Height", distanceUnit.formatHeight(tower.mastHeightMeters))
        }
      }

      // Action Buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (!tower.isConnected) {
          if (tower.isLocationAvailable && onLocateOnMap != null) {
            OutlinedButton(
              onClick = {
                onLocateOnMap(tower)
                onDismiss()
              },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanNeon),
              border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder),
              modifier = Modifier.height(50.dp)
            ) {
              Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Locate", fontWeight = FontWeight.Bold)
            }
          }

          Button(
            onClick = {
              onMoveCloser(tower)
              onDismiss()
            },
            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("modal_move_closer_button")
          ) {
            Icon(Icons.Default.Navigation, contentDescription = null, tint = TechDarkBg, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Move Closer", color = TechDarkBg, fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = { onStepCloser(50.0) },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimaryDark),
            border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder),
            modifier = Modifier.height(50.dp)
          ) {
            Text(distanceUnit.formatStepButton(50.0))
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            if (tower.isLocationAvailable && onLocateOnMap != null) {
              OutlinedButton(
                onClick = {
                  onLocateOnMap(tower)
                  onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanNeon),
                border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder),
                modifier = Modifier.weight(1f).height(50.dp)
              ) {
                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Locate on Map", fontWeight = FontWeight.Bold)
              }
            }

            Button(
              onClick = onDismiss,
              colors = ButtonDefaults.buttonColors(containerColor = ElectricGreen),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(50.dp)
            ) {
              Icon(Icons.Default.Check, contentDescription = null, tint = TechDarkBg)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Serving Tower", color = TechDarkBg, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricItem(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
  Surface(
    color = TechDarkSurfaceVariant,
    shape = RoundedCornerShape(10.dp),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(title, style = MaterialTheme.typography.labelSmall, color = TextMutedDark, fontSize = 10.sp)
      Spacer(modifier = Modifier.height(4.dp))
      Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = color, fontSize = 12.sp)
    }
  }
}

@Composable
private fun DetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
    Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = TextPrimaryDark)
  }
}

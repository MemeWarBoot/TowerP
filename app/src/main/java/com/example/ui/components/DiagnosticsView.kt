package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import com.example.model.Carrier
import com.example.model.CellTower
import com.example.model.SignalLogEntry
import com.example.ui.theme.*

@Composable
fun DiagnosticsView(
  connectedTower: CellTower?,
  activeCarrier: Carrier,
  signalLogs: List<SignalLogEntry>,
  modifier: Modifier = Modifier
) {
  val scrollState = rememberScrollState()

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(TechDarkBg)
      .verticalScroll(scrollState)
      .padding(16.dp)
      .testTag("diagnostics_view"),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Text(
      text = "RF TELEPHONY DIAGNOSTICS",
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = TextPrimaryDark
    )

    if (connectedTower != null) {
      // 1. Mandatory Detailed Information Card: Cell ID, Signal Strength (RSSI), Network Technology
      ConnectedTowerDetailedCard(
        tower = connectedTower,
        modifier = Modifier.fillMaxWidth()
      )

      // 2. Dynamic Signal Strength Indicator with real-time jitter updates
      DynamicSignalStrengthIndicator(
        rssiDbm = connectedTower.rssiDbm,
        rsrpDbm = connectedTower.rsrpDbm,
        signalBars = connectedTower.signalBars,
        signalQualityLabel = connectedTower.signalQualityLabel,
        modifier = Modifier.fillMaxWidth()
      )

      // 3. Timing Advance & Distance Physics Card
      Card(
        colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("TIMING ADVANCE RADIUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondaryDark)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            "Timing Advance (TA) is ${connectedTower.timingAdvance} symbols. In LTE/5G networks, each TA step represents a radio propagation round-trip time corresponding to approximately 78.12 meters.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondaryDark
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            "Estimated physical distance to tower base: ~${(connectedTower.timingAdvance * 78.12).toInt()} meters (${connectedTower.formattedDistance}).",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = CyanNeon
          )
        }
      }

      // 3. Cell Identity Breakdown Table
      Card(
        colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("CELL TOWER IDENTIFIERS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondaryDark)

          DiagRow("Network Operator", "${activeCarrier.name} (${activeCarrier.operatorCode})")
          DiagRow("Mobile Country Code (MCC)", connectedTower.mcc)
          DiagRow("Mobile Network Code (MNC)", connectedTower.mnc)
          DiagRow("E-UTRAN Cell ID (ECI)", connectedTower.cellId.toString())
          DiagRow("Physical Cell ID (PCI)", connectedTower.pci.toString())
          DiagRow("Tracking Area Code (TAC)", connectedTower.tac.toString())
          DiagRow("Primary Frequency", "${connectedTower.frequencyMhz} MHz (${connectedTower.primaryBand})")
          DiagRow("Channel Bandwidth", "${connectedTower.bandwidthMhz} MHz")
          DiagRow("Radio Access Tech", connectedTower.technology.displayName)
          DiagRow("Antenna Mast Height", "${connectedTower.mastHeightMeters}m AGL")
        }
      }
    }

    // 4. Signal Measurement Log
    Card(
      colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("SIGNAL MEASUREMENT LOG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondaryDark)
          Text("${signalLogs.size} samples", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (signalLogs.isEmpty()) {
          Text("No log entries yet. Move closer or scan to log signal telemetry.", style = MaterialTheme.typography.bodySmall, color = TextMutedDark)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            signalLogs.takeLast(6).reversed().forEach { log ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(TechDarkSurfaceVariant)
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(log.towerName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimaryDark)
                  Text("${log.distanceMeters.toInt()}m away", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
                }
                Text("${log.rsrpDbm} dBm", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = if (log.rsrpDbm >= -85) ElectricGreen else CyanNeon)
              }
            }
          }
        }
      }
    }

    // 5. Privacy, Zero-Data Collection & Bare-Minimum Functionality Card
    Card(
      colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
      shape = RoundedCornerShape(16.dp),
      border = androidx.compose.foundation.BorderStroke(1.dp, ElectricGreen.copy(alpha = 0.5f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("privacy_guarantee_card")
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Security,
            contentDescription = "Privacy Shield",
            tint = ElectricGreen,
            modifier = Modifier.size(20.dp)
          )
          Text(
            text = "PRIVACY & LOCAL OPERATION GUARANTEE",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
            color = ElectricGreen
          )
        }

        Text(
          text = "This app strictly implements bare-minimum operation required for cellular tower proximity and signal detection:",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondaryDark
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          PrivacyBulletItem(
            icon = Icons.Default.CloudOff,
            title = "Zero Data Collection & Transmission",
            description = "No personal data, device IDs, or coordinates are ever uploaded or sent to Google, Play Services, or any remote server."
          )
          PrivacyBulletItem(
            icon = Icons.Default.Block,
            title = "100% Ad-Free & Tracker-Free",
            description = "No advertising SDKs, ad IDs, analytics frameworks, or tracking libraries are bundled or utilized."
          )
          PrivacyBulletItem(
            icon = Icons.Default.Memory,
            title = "On-Device Hardware Processing Only",
            description = "Radio calculations, tower proximity, and compass heading run strictly on-device using native Android OS APIs."
          )
          PrivacyBulletItem(
            icon = Icons.Default.Lock,
            title = "Zero Telemetry & Private Queries",
            description = "Network access is used strictly to retrieve public map tiles and infrastructure coordinates. No personal telemetry, device IDs, or user locations are ever uploaded."
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun PrivacyBulletItem(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  description: String
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.Top
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = CyanNeon,
      modifier = Modifier
        .size(16.dp)
        .padding(top = 2.dp)
    )
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = TextPrimaryDark
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
        color = TextMutedDark
      )
    }
  }
}

@Composable
private fun DiagRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
    Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = TextPrimaryDark)
  }
}

package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Carrier
import com.example.model.CellTech
import com.example.model.CellTower
import com.example.model.DistanceUnit
import com.example.ui.theme.*

@Composable
fun TowerListView(
  connectedTower: CellTower?,
  nearbyTowers: List<CellTower>,
  allTowers: List<CellTower> = emptyList(),
  allProviders: List<Carrier> = Carrier.PRESETS,
  selectedProviderIds: Set<String> = emptySet(),
  onToggleProvider: (String) -> Unit = {},
  onSelectAllProviders: () -> Unit = {},
  activeCarrier: Carrier,
  filterOnly5G: Boolean,
  onToggleFilter5G: () -> Unit,
  onSelectTower: (CellTower) -> Unit,
  onMoveCloser: (CellTower) -> Unit,
  onLocateOnMap: ((CellTower) -> Unit)? = null,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC,
  modifier: Modifier = Modifier
) {
  var sortByDistance by remember { mutableStateOf(true) }

  val filteredNearby = remember(nearbyTowers, filterOnly5G, sortByDistance) {
    var list = if (filterOnly5G) {
      nearbyTowers.filter { it.technology == CellTech.NR_5G }
    } else {
      nearbyTowers
    }
    if (sortByDistance) {
      list.sortedBy { it.distanceMeters }
    } else {
      list.sortedByDescending { it.rsrpDbm }
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(TechDarkBg)
      .padding(horizontal = 16.dp)
      .testTag("tower_list_view"),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    contentPadding = PaddingValues(vertical = 16.dp)
  ) {
    // Top Card: Connected Serving Tower with detailed information:
    // Cell ID, Signal Strength (RSSI), and Network Technology (LTE / NR)
    if (connectedTower != null) {
      item {
        ConnectedTowerDetailedCard(
          tower = connectedTower,
          distanceUnit = distanceUnit,
          onInspectClick = { onSelectTower(connectedTower) }
        )
      }
    }

    // Filter and sort chips
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "VISIBLE TOWERS (${filteredNearby.size})",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
          color = TextSecondaryDark
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = filterOnly5G,
            onClick = onToggleFilter5G,
            label = { Text("5G Only", fontSize = 11.sp) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = CyanNeon.copy(alpha = 0.2f),
              selectedLabelColor = CyanNeon
            ),
            modifier = Modifier.testTag("filter_5g_chip")
          )

          FilterChip(
            selected = sortByDistance,
            onClick = { sortByDistance = !sortByDistance },
            label = { Text(if (sortByDistance) "Nearest" else "Best Signal", fontSize = 11.sp) },
            leadingIcon = {
              Icon(
                if (sortByDistance) Icons.Default.NearMe else Icons.Default.SignalCellularAlt,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = BlueRadar.copy(alpha = 0.2f),
              selectedLabelColor = CyanNeon
            )
          )
        }
      }
    }

    // Nearby Cell Towers matching filters
    items(filteredNearby, key = { it.id }) { tower ->
      NearbyTowerCard(
        tower = tower,
        connectedRsrp = connectedTower?.rsrpDbm ?: -100,
        distanceUnit = distanceUnit,
        onCardClick = { onSelectTower(tower) },
        onMoveCloserClick = { onMoveCloser(tower) },
        onLocateOnMapClick = if (onLocateOnMap != null) { { onLocateOnMap(tower) } } else null
      )
    }

    item {
      Spacer(modifier = Modifier.height(30.dp))
    }
  }
}

@Composable
private fun NearbyTowerCard(
  tower: CellTower,
  connectedRsrp: Int,
  distanceUnit: DistanceUnit = DistanceUnit.METRIC,
  onCardClick: () -> Unit,
  onMoveCloserClick: () -> Unit,
  onLocateOnMapClick: (() -> Unit)? = null
) {
  val isCloserThanConnected = tower.rsrpDbm > connectedRsrp
  val carrierColor = when (tower.carrierId) {
    "tmobile" -> Color(0xFFEA0A8E)
    "verizon" -> Color(0xFFCD040B)
    "att" -> Color(0xFF00A8E0)
    else -> Color(tower.technology.badgeColorHex)
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = TechDarkSurface),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(
        width = 1.dp,
        color = if (isCloserThanConnected) CyanNeon.copy(alpha = 0.4f) else TechDarkBorder,
        shape = RoundedCornerShape(14.dp)
      )
      .clickable(onClick = onCardClick)
      .testTag("tower_item_${tower.id}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
              .background(carrierColor)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = tower.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = Color(tower.technology.badgeColorHex).copy(alpha = 0.15f),
            shape = RoundedCornerShape(6.dp)
          ) {
            Text(
              text = tower.technology.displayName,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color(tower.technology.badgeColorHex),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }

          Surface(
            color = Color(tower.locationSource.badgeColorHex).copy(alpha = 0.15f),
            shape = RoundedCornerShape(6.dp)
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

      Text(
        text = "${tower.operatorName} • Band ${tower.primaryBand} • Cell ID: ${tower.cellId}",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondaryDark
      )

      // Key Metrics Row: Proximity & Signal
      Surface(
        color = TechDarkBg,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text("Distance", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            if (tower.isLocationAvailable) {
              Text(
                "${distanceUnit.formatDistance(tower.distanceMeters)} (${tower.cardinalDirection})",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryDark
              )
            } else {
              Text(
                "Unresolved",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AmberWarning
              )
            }
          }

          Column {
            Text("RSSI", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            Text(
              tower.rssiFormatted,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              color = Color(tower.signalQualityColorHex)
            )
          }

          Column {
            Text("RSRP", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            Text(
              "${tower.rsrpDbm} dBm",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              color = TextSecondaryDark
            )
          }

          Column {
            Text("Walking", style = MaterialTheme.typography.labelSmall, color = TextMutedDark)
            Text(
              "~${tower.estimatedWalkingTimeMinutes}m",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              color = CyanNeon
            )
          }
        }
      }

      // Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (isCloserThanConnected) {
          Surface(
            color = ElectricGreen.copy(alpha = 0.12f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.padding(end = 8.dp)
          ) {
            Text(
              text = "+${tower.rsrpDbm - connectedRsrp} dBm Better",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = ElectricGreen,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (tower.isLocationAvailable && onLocateOnMapClick != null) {
            OutlinedButton(
              onClick = onLocateOnMapClick,
              shape = RoundedCornerShape(8.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanNeon),
              border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Locate", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
          }

          FilledTonalButton(
            onClick = onMoveCloserClick,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = BlueRadar.copy(alpha = 0.25f),
              contentColor = CyanNeon
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
          ) {
            Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Move Closer", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
          }
        }
      }
    }
  }
}

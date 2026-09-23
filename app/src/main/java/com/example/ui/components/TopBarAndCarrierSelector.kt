package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Carrier
import com.example.model.CellTower
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarAndCarrierSelector(
  activeCarrier: Carrier,
  connectedTower: CellTower?,
  onSelectCarrier: (Carrier) -> Unit,
  onScanClick: () -> Unit,
  onOpenMapLayers: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var showCarrierMenu by remember { mutableStateOf(false) }

  Surface(
    color = TechDarkSurface,
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // App Title & Connected Signal Dot
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(TechDarkSurfaceVariant),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              Icons.Default.CellTower,
              contentDescription = "TowerPulse",
              tint = CyanNeon,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "TowerPulse",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
              color = TextPrimaryDark
            )
            if (connectedTower != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                CompactDynamicSignalBadge(
                  rssiDbm = connectedTower.rssiDbm,
                  networkTech = connectedTower.technology.displayName
                )
                Text(
                  text = "Cell #${connectedTower.cellId % 10000}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondaryDark,
                  fontSize = 10.sp
                )
              }
            } else {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(AmberWarning)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "Scanning Network...",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondaryDark
                )
              }
            }
          }
        }

        // Carrier Dropdown and Scan button
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box {
            FilledTonalButton(
              onClick = { showCarrierMenu = true },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              colors = ButtonDefaults.filledTonalButtonColors(containerColor = TechDarkSurfaceVariant),
              modifier = Modifier.testTag("carrier_selector_button")
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(Color(activeCarrier.brandColorHex))
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = activeCarrier.name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryDark,
                maxLines = 1
              )
              Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextSecondaryDark, modifier = Modifier.size(16.dp))
            }

            DropdownMenu(
              expanded = showCarrierMenu,
              onDismissRequest = { showCarrierMenu = false },
              modifier = Modifier.background(TechDarkSurface)
            ) {
              Carrier.PRESETS.forEach { carrier ->
                DropdownMenuItem(
                  text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier = Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(Color(carrier.brandColorHex))
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Text(carrier.name, color = TextPrimaryDark)
                    }
                  },
                  onClick = {
                    onSelectCarrier(carrier)
                    showCarrierMenu = false
                  }
                )
              }
            }
          }

          IconButton(
            onClick = onScanClick,
            modifier = Modifier
              .size(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(TechDarkSurfaceVariant)
              .testTag("scan_network_button")
          ) {
            Icon(Icons.Default.Refresh, contentDescription = "Scan Network", tint = CyanNeon, modifier = Modifier.size(20.dp))
          }

          if (onOpenMapLayers != null) {
            IconButton(
              onClick = onOpenMapLayers,
              modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TechDarkSurfaceVariant)
                .testTag("topbar_map_layers_button")
            ) {
              Icon(Icons.Default.Layers, contentDescription = "Map Layers", tint = ElectricGreen, modifier = Modifier.size(20.dp))
            }
          }
        }
      }
    }
  }
}

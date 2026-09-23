package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DistanceUnit
import com.example.model.MapLayerType
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLayerSelectorSheet(
  currentLayer: MapLayerType,
  onSelectLayer: (MapLayerType) -> Unit,
  currentUnit: DistanceUnit,
  onSelectUnit: (DistanceUnit) -> Unit,
  onDismiss: () -> Unit
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = TechDarkSurface,
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 10.dp, bottom = 6.dp)
          .width(44.dp)
          .height(4.dp)
          .background(TechDarkBorder, RoundedCornerShape(2.dp))
      )
    }
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 12.dp)
        .testTag("map_layer_selector_sheet"),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(Icons.Default.Layers, contentDescription = null, tint = CyanNeon)
          Text(
            text = "MAP LAYERS & DISPLAY",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            color = TextPrimaryDark
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMutedDark)
        }
      }

      // Unit System Selector: Miles, Feet, or Meters, Kilometers
      Text(
        text = "DISTANCE & ELEVATION UNITS",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
        color = TextSecondaryDark
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        DistanceUnit.values().forEach { unit ->
          val isSelected = unit == currentUnit
          Surface(
            color = if (isSelected) CyanNeon.copy(alpha = 0.15f) else TechDarkBg,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) CyanNeon else TechDarkBorder
            ),
            modifier = Modifier
              .weight(1f)
              .clickable { onSelectUnit(unit) }
              .testTag("unit_selector_${unit.id}")
          ) {
            Column(
              modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(
                text = unit.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) CyanNeon else TextPrimaryDark
              )
              Text(
                text = unit.description,
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedDark,
                fontSize = 10.sp
              )
            }
          }
        }
      }

      HorizontalDivider(color = TechDarkBorder)

      // Map Layers
      Text(
        text = "SELECT MAP LAYER",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
        color = TextSecondaryDark
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MapLayerType.values().forEach { layer ->
          val isSelected = layer == currentLayer
          Surface(
            color = if (isSelected) ElectricGreen.copy(alpha = 0.12f) else TechDarkBg,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) ElectricGreen else TechDarkBorder
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onSelectLayer(layer)
              }
              .testTag("layer_item_${layer.id}")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(
                imageVector = when (layer) {
                  MapLayerType.TACTICAL_RADAR -> Icons.Default.Radar
                  MapLayerType.OPEN_STREET_MAP -> Icons.Default.Map
                  MapLayerType.SATELLITE -> Icons.Default.SatelliteAlt
                  MapLayerType.TOPOGRAPHICAL -> Icons.Default.Terrain
                  MapLayerType.HYBRID -> Icons.Default.Layers
                },
                contentDescription = null,
                tint = if (isSelected) ElectricGreen else CyanNeon,
                modifier = Modifier.size(24.dp)
              )

              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = layer.label,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) ElectricGreen else TextPrimaryDark
                  )
                  if (isSelected) {
                    Text(
                      text = "ACTIVE",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                      color = ElectricGreen,
                      modifier = Modifier
                        .background(ElectricGreen.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                  }
                }
                Text(
                  text = layer.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextMutedDark,
                  fontSize = 11.sp
                )
              }

              RadioButton(
                selected = isSelected,
                onClick = { onSelectLayer(layer) },
                colors = RadioButtonDefaults.colors(
                  selectedColor = ElectricGreen,
                  unselectedColor = TextMutedDark
                )
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

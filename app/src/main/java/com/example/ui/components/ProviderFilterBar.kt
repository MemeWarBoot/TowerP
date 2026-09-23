package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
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
import com.example.ui.theme.*

/**
 * Filter bar that allows users to select one or more mobile network providers
 * to display on the radar map and tower list.
 */
@Composable
fun ProviderFilterBar(
  allProviders: List<Carrier>,
  selectedProviderIds: Set<String>,
  allTowers: List<CellTower>,
  onToggleProvider: (String) -> Unit,
  onSelectAllProviders: () -> Unit,
  modifier: Modifier = Modifier
) {
  val scrollState = rememberScrollState()
  val areAllSelected = allProviders.all { selectedProviderIds.contains(it.id) }

  Surface(
    color = TechDarkSurface.copy(alpha = 0.95f),
    shape = RoundedCornerShape(12.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, TechDarkBorder),
    modifier = modifier.testTag("provider_filter_bar")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp)
        .horizontalScroll(scrollState),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Default.FilterList,
          contentDescription = "Filter by Provider",
          tint = CyanNeon,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "PROVIDERS:",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
          color = TextSecondaryDark,
          fontSize = 10.sp
        )
      }

      // "ALL" toggle chip
      FilterChip(
        selected = areAllSelected,
        onClick = onSelectAllProviders,
        label = {
          Text(
            text = "All Providers (${allTowers.size})",
            fontSize = 11.sp,
            fontWeight = if (areAllSelected) FontWeight.Bold else FontWeight.Normal
          )
        },
        leadingIcon = if (areAllSelected) {
          { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = CyanNeon) }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = CyanNeon.copy(alpha = 0.2f),
          selectedLabelColor = CyanNeon,
          containerColor = TechDarkSurfaceVariant,
          labelColor = TextPrimaryDark
        ),
        border = FilterChipDefaults.filterChipBorder(
          borderColor = if (areAllSelected) CyanNeon else TechDarkBorder,
          enabled = true,
          selected = areAllSelected
        ),
        modifier = Modifier.testTag("filter_chip_all_providers")
      )

      // Individual Provider Toggle Chips (Multi-Select)
      allProviders.forEach { carrier ->
        val isSelected = selectedProviderIds.contains(carrier.id)
        val towerCount = allTowers.count { it.carrierId == carrier.id || it.operatorName.contains(carrier.name, ignoreCase = true) }
        val brandColor = Color(carrier.brandColorHex)

        FilterChip(
          selected = isSelected,
          onClick = { onToggleProvider(carrier.id) },
          label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(brandColor)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${carrier.name.replace(" Wireless", "").replace(" Mobility", "")} ($towerCount)",
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
              )
            }
          },
          leadingIcon = if (isSelected) {
            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = brandColor) }
          } else null,
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = brandColor.copy(alpha = 0.2f),
            selectedLabelColor = TextPrimaryDark,
            containerColor = TechDarkSurfaceVariant,
            labelColor = TextSecondaryDark
          ),
          border = FilterChipDefaults.filterChipBorder(
            borderColor = if (isSelected) brandColor else TechDarkBorder,
            enabled = true,
            selected = isSelected
          ),
          modifier = Modifier.testTag("filter_chip_provider_${carrier.id}")
        )
      }
    }
  }
}

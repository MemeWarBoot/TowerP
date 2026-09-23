package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CellTower
import com.example.ui.theme.*

/**
 * Dynamic real-time signal strength indicator with visual bars, numerical values,
 * and live radio telemetry feedback.
 */
@Composable
fun DynamicSignalStrengthIndicator(
  rssiDbm: Int,
  rsrpDbm: Int,
  signalBars: Int,
  signalQualityLabel: String,
  modifier: Modifier = Modifier,
  isLiveUpdating: Boolean = true
) {
  val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.4f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_alpha"
  )

  val qualityColor = when {
    rssiDbm >= -70 -> ElectricGreen
    rssiDbm >= -85 -> CyanNeon
    rssiDbm >= -100 -> AmberWarning
    else -> Color(0xFFFF5252)
  }

  val animatedQualityColor by animateColorAsState(targetValue = qualityColor, label = "quality_color")

  Surface(
    color = TechDarkSurfaceVariant,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.testTag("dynamic_signal_indicator")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Top status row with live pulse indicator
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(if (isLiveUpdating) ElectricGreen.copy(alpha = pulseAlpha) else TextMutedDark)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "LIVE RF TELEMETRY",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            color = if (isLiveUpdating) ElectricGreen else TextMutedDark
          )
        }

        Surface(
          color = animatedQualityColor.copy(alpha = 0.15f),
          shape = RoundedCornerShape(6.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, animatedQualityColor.copy(alpha = 0.6f))
        ) {
          Text(
            text = signalQualityLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = animatedQualityColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
      }

      // Main signal representation: Visual Bars + Numerical Readings
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Dynamic Animated Signal Bars (5 levels)
        Row(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.Bottom,
          modifier = Modifier
            .height(44.dp)
            .testTag("signal_bars_container")
        ) {
          val activeBars = (signalBars.coerceIn(0, 4) + 1).coerceAtMost(5)
          for (bar in 1..5) {
            val isFilled = bar <= activeBars
            val barHeight = 8 + bar * 7
            val barColor = if (isFilled) {
              when (bar) {
                1, 2 -> if (activeBars <= 2) AmberWarning else CyanNeon
                3, 4 -> CyanNeon
                else -> ElectricGreen
              }
            } else {
              TechDarkBorder
            }

            Box(
              modifier = Modifier
                .width(10.dp)
                .height(barHeight.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(barColor)
            )
          }
        }

        // Numerical Values: RSSI and RSRP
        Column(horizontalAlignment = Alignment.End) {
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = "$rssiDbm",
              style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
              color = animatedQualityColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "dBm",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = TextSecondaryDark,
              modifier = Modifier.padding(bottom = 3.dp)
            )
          }
          Text(
            text = "Signal Strength (RSSI)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimaryDark
          )
        }
      }

      // Secondary details: RSRP & Relative Percentage Bar
      val percent = ((rssiDbm + 115) * 100 / 65).coerceIn(5, 100)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Reference Power (RSRP): $rsrpDbm dBm",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondaryDark
          )
          Text(
            text = "$percent% Quality",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = animatedQualityColor
          )
        }

        LinearProgressIndicator(
          progress = { percent / 100f },
          modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp)),
          color = animatedQualityColor,
          trackColor = TechDarkSurface
        )
      }
    }
  }
}

/**
 * Compact Dynamic Signal Badge for top bar or compact map overlays.
 */
@Composable
fun CompactDynamicSignalBadge(
  rssiDbm: Int,
  networkTech: String,
  modifier: Modifier = Modifier
) {
  val qualityColor = when {
    rssiDbm >= -70 -> ElectricGreen
    rssiDbm >= -85 -> CyanNeon
    rssiDbm >= -100 -> AmberWarning
    else -> Color(0xFFFF5252)
  }

  Surface(
    color = TechDarkSurfaceVariant,
    shape = RoundedCornerShape(8.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, qualityColor.copy(alpha = 0.4f)),
    modifier = modifier.testTag("compact_signal_badge")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      // 4 mini bars
      Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(14.dp)
      ) {
        val filled = when {
          rssiDbm >= -75 -> 4
          rssiDbm >= -88 -> 3
          rssiDbm >= -102 -> 2
          else -> 1
        }
        for (i in 1..4) {
          Box(
            modifier = Modifier
              .width(3.dp)
              .height((3 + i * 2.5).dp)
              .clip(RoundedCornerShape(1.dp))
              .background(if (i <= filled) qualityColor else TechDarkBorder)
          )
        }
      }

      Text(
        text = "$rssiDbm dBm",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = TextPrimaryDark,
        fontSize = 11.sp
      )

      Surface(
        color = qualityColor.copy(alpha = 0.2f),
        shape = RoundedCornerShape(4.dp)
      ) {
        Text(
          text = networkTech,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = qualityColor,
          fontSize = 9.sp,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
      }
    }
  }
}

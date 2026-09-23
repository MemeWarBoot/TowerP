package com.example.model

import java.util.Locale
import kotlin.math.roundToInt

enum class DistanceUnit(
  val id: String,
  val label: String,
  val shortLabel: String,
  val description: String
) {
  METRIC(
    id = "metric",
    label = "Meters / Kilometers",
    shortLabel = "m / km",
    description = "Metric system (Meters, Kilometers)"
  ),
  IMPERIAL(
    id = "imperial",
    label = "Feet / Miles",
    shortLabel = "ft / mi",
    description = "Imperial system (Feet, Miles)"
  );

  /**
   * Formats a distance in meters according to the selected unit system.
   */
  fun formatDistance(meters: Double): String {
    return when (this) {
      METRIC -> {
        if (meters < 1000.0) {
          "${meters.roundToInt()} m"
        } else {
          String.format(Locale.US, "%.2f km", meters / 1000.0)
        }
      }
      IMPERIAL -> {
        val feet = meters * 3.28084
        if (feet < 1500.0) {
          "${feet.roundToInt()} ft"
        } else {
          val miles = feet / 5280.0
          String.format(Locale.US, "%.2f mi", miles)
        }
      }
    }
  }

  /**
   * Formats mast height in meters into the selected unit system.
   */
  fun formatHeight(meters: Int): String {
    return when (this) {
      METRIC -> "$meters m"
      IMPERIAL -> "${(meters * 3.28084).roundToInt()} ft"
    }
  }

  /**
   * Formats coverage radius into the selected unit system.
   */
  fun formatRadius(meters: Double): String {
    return when (this) {
      METRIC -> {
        if (meters < 1000.0) "${meters.roundToInt()} m radius"
        else String.format(Locale.US, "%.1f km radius", meters / 1000.0)
      }
      IMPERIAL -> {
        val feet = meters * 3.28084
        if (feet < 2640.0) "${feet.roundToInt()} ft radius"
        else String.format(Locale.US, "%.2f mi radius", feet / 5280.0)
      }
    }
  }

  /**
   * Formats range ring distance label for radar/map overlays.
   */
  fun formatRing(meters: Double): String {
    return when (this) {
      METRIC -> {
        if (meters < 1000.0) "${meters.roundToInt()}m"
        else String.format(Locale.US, "%.1fkm", meters / 1000.0)
      }
      IMPERIAL -> {
        val feet = meters * 3.28084
        if (feet < 1500.0) "${feet.roundToInt()}ft"
        else String.format(Locale.US, "%.1fmi", feet / 5280.0)
      }
    }
  }

  /**
   * Formats step closer button label according to unit system.
   */
  fun formatStepButton(meters: Double): String {
    return when (this) {
      METRIC -> "Step +${meters.roundToInt()}m"
      IMPERIAL -> "Step +${(meters * 3.28084).roundToInt()}ft"
    }
  }
}

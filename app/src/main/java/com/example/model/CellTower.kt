package com.example.model

import kotlin.math.*

enum class TowerLocationSource(
  val label: String,
  val shortLabel: String,
  val badgeColorHex: Long,
  val description: String
) {
  DIRECT_DEVICE(
    "Direct Hardware",
    "HARDWARE",
    0xFF00E676,
    "Device hardware / base station coordinates"
  ),
  DATABASE_API(
    "Database / API",
    "DATABASE",
    0xFF00E5FF,
    "Resolved from telecom infrastructure database (OpenStreetMap Telecom / Overpass)"
  ),
  ESTIMATED(
    "RF Propagation Estimate",
    "ESTIMATED",
    0xFFFFB300,
    "Estimated from timing advance and RF signal propagation model"
  ),
  UNKNOWN_UNAVAILABLE(
    "Location Unavailable",
    "UNAVAILABLE",
    0xFF9E9E9E,
    "Cellular identifiers detected by modem, but geographic coordinates are unresolved"
  )
}

data class CellTower(
  val id: String,
  val name: String,
  val cellId: Long,
  val pci: Int,
  val tac: Int,
  val mcc: String,
  val mnc: String,
  val operatorName: String,
  val latitude: Double,
  val longitude: Double,
  val technology: CellTech,
  val primaryBand: String,
  val frequencyMhz: Int,
  val bandwidthMhz: Int,
  val azimuthSectors: List<Int>, // e.g. [0, 120, 240]
  val mastHeightMeters: Int,
  val isConnected: Boolean = false,
  val distanceMeters: Double = 0.0,
  val bearingDegrees: Double = 0.0,
  val rsrpDbm: Int = -95,
  val rsrqDb: Int = -12,
  val sinrDb: Int = 14,
  val timingAdvance: Int = 4,
  val signalBars: Int = 3,
  val rssiDbm: Int = -68, // Received Signal Strength Indicator in dBm
  val carrierId: String = "tmobile",
  val coverageRadiusMeters: Double = 1200.0,
  val estimatedSpeedMbps: Int = 180,
  val addressOrSiteDesc: String = "Macro Site #$cellId",
  val locationSource: TowerLocationSource = TowerLocationSource.UNKNOWN_UNAVAILABLE,
  val arfcn: Int = 0
) {

  val isLocationAvailable: Boolean
    get() = locationSource != TowerLocationSource.UNKNOWN_UNAVAILABLE &&
            !latitude.isNaN() && !longitude.isNaN() &&
            (abs(latitude) > 0.0001 || abs(longitude) > 0.0001)

  val locationSourceFormatted: String
    get() = locationSource.label

  val coordinatesFormatted: String
    get() = if (isLocationAvailable) {
      String.format(java.util.Locale.US, "%.5f°, %.5f°", latitude, longitude)
    } else {
      "Unavailable"
    }

  val networkTechnologyDisplay: String
    get() = when (technology) {
      CellTech.NR_5G -> "NR (5G)"
      CellTech.LTE_4G -> "LTE (4G)"
      CellTech.WCDMA_3G -> "WCDMA (3G)"
      CellTech.GSM_2G -> "GSM (2G)"
    }

  val rssiFormatted: String
    get() = "$rssiDbm dBm"

  val cellIdFormatted: String
    get() = cellId.toString()

  val signalPercentage: Int
    get() = ((rssiDbm + 115) * 100 / 65).coerceIn(5, 100)

  val signalQualityLabel: String
    get() = when {
      rsrpDbm >= -80 -> "Excellent"
      rsrpDbm >= -92 -> "Good"
      rsrpDbm >= -105 -> "Fair"
      rsrpDbm >= -115 -> "Poor"
      else -> "Very Weak"
    }

  val signalQualityColorHex: Long
    get() = when {
      rsrpDbm >= -80 -> 0xFF00E676 // Green
      rsrpDbm >= -92 -> 0xFF00E5FF // Cyan
      rsrpDbm >= -105 -> 0xFFFFB300 // Amber
      else -> 0xFFFF5252 // Red
    }

  val formattedDistance: String
    get() = if (distanceMeters < 1000) {
      "${distanceMeters.roundToInt()} m"
    } else {
      String.format("%.2f km", distanceMeters / 1000.0)
    }

  val estimatedWalkingTimeMinutes: Int
    get() = ceil(distanceMeters / 80.0).toInt().coerceAtLeast(1) // ~80m per minute walk

  val cardinalDirection: String
    get() {
      val normalized = (bearingDegrees % 360 + 360) % 360
      return when {
        normalized >= 337.5 || normalized < 22.5 -> "N"
        normalized < 67.5 -> "NE"
        normalized < 112.5 -> "E"
        normalized < 157.5 -> "SE"
        normalized < 202.5 -> "S"
        normalized < 247.5 -> "SW"
        normalized < 292.5 -> "W"
        else -> "NW"
      }
    }

  companion object {
    fun calculateDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
      val earthRadius = 6371000.0 // meters
      val dLat = Math.toRadians(lat2 - lat1)
      val dLon = Math.toRadians(lon2 - lon1)
      val a = sin(dLat / 2).pow(2) +
          cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
          sin(dLon / 2).pow(2)
      val c = 2 * atan2(sqrt(a), sqrt(1 - a))
      return earthRadius * c
    }

    fun calculateBearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
      val phi1 = Math.toRadians(lat1)
      val phi2 = Math.toRadians(lat2)
      val deltaLambda = Math.toRadians(lon2 - lon1)

      val y = sin(deltaLambda) * cos(phi2)
      val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
      val theta = atan2(y, x)
      return (Math.toDegrees(theta) + 360.0) % 360.0
    }
  }
}

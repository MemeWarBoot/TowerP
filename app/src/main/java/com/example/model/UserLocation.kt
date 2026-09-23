package com.example.model

data class UserLocation(
  val latitude: Double,
  val longitude: Double,
  val accuracyMeters: Float = 5.0f,
  val headingDegrees: Float = 0.0f,
  val isSimulated: Boolean = false,
  val locationName: String = "Current Location"
)

data class SignalLogEntry(
  val timestamp: Long = System.currentTimeMillis(),
  val towerId: String,
  val towerName: String,
  val rsrpDbm: Int,
  val distanceMeters: Double,
  val isConnected: Boolean
)

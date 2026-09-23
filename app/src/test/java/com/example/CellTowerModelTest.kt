package com.example

import com.example.model.Carrier
import com.example.model.CellTech
import com.example.model.CellTower
import org.junit.Assert.*
import org.junit.Test

class CellTowerModelTest {

  @Test
  fun testDistanceCalculation() {
    // Distance between SF downtown coordinates (~37.7749, -122.4194) and a point ~1km north
    val lat1 = 37.7749
    val lon1 = -122.4194
    val lat2 = 37.7839
    val lon2 = -122.4194

    val distance = CellTower.calculateDistanceMeters(lat1, lon1, lat2, lon2)
    assertTrue("Distance should be approximately 1000m", distance in 900.0..1100.0)
  }

  @Test
  fun testBearingCalculation() {
    val lat1 = 37.7749
    val lon1 = -122.4194
    val lat2 = 37.7849 // directly north
    val lon2 = -122.4194

    val bearing = CellTower.calculateBearingDegrees(lat1, lon1, lat2, lon2)
    assertEquals(0.0, bearing, 2.0)
  }

  @Test
  fun testCarrierPresets() {
    val tmobile = Carrier.findOrCustom("310", "260", "T-Mobile")
    assertEquals("T-Mobile US", tmobile.name)
    assertEquals("310", tmobile.mcc)
    assertEquals("260", tmobile.mnc)

    val verizon = Carrier.findOrCustom("311", "480", "Verizon")
    assertEquals("Verizon Wireless", verizon.name)
  }

  @Test
  fun testCellTowerSignalQuality() {
    val tower = CellTower(
      id = "TOW-1",
      name = "Tower 1",
      cellId = 12345L,
      pci = 100,
      tac = 200,
      mcc = "310",
      mnc = "260",
      operatorName = "T-Mobile",
      latitude = 37.77,
      longitude = -122.41,
      technology = CellTech.NR_5G,
      primaryBand = "n41",
      frequencyMhz = 2500,
      bandwidthMhz = 100,
      azimuthSectors = listOf(0, 120, 240),
      mastHeightMeters = 35,
      isConnected = true,
      distanceMeters = 320.0,
      bearingDegrees = 45.0,
      rsrpDbm = -78
    )

    assertEquals("Excellent", tower.signalQualityLabel)
    assertEquals("NE", tower.cardinalDirection)
    assertEquals("320 m", tower.formattedDistance)
  }
}

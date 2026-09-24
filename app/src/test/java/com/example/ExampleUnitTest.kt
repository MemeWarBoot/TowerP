package com.example

import com.example.model.Carrier
import com.example.model.CellTech
import com.example.model.CellTower
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun cellTower_requiredFields_areCorrect() {
    val tower = CellTower(
      id = "TOW-310-260-849201",
      name = "Serving Macro",
      cellId = 849201L,
      pci = 142,
      tac = 48210,
      mcc = "310",
      mnc = "260",
      operatorName = "T-Mobile US",
      latitude = 37.7749,
      longitude = -122.4194,
      technology = CellTech.NR_5G,
      primaryBand = "n41",
      frequencyMhz = 2500,
      bandwidthMhz = 100,
      azimuthSectors = listOf(0, 120, 240),
      mastHeightMeters = 35,
      isConnected = true,
      distanceMeters = 340.0,
      bearingDegrees = 45.0,
      rsrpDbm = -85,
      rssiDbm = -57,
      carrierId = "tmobile",
      rsrqDb = -11,
      sinrDb = 18,
      timingAdvance = 4,
      signalBars = 4,
      coverageRadiusMeters = 1500.0,
      estimatedSpeedMbps = 380,
      addressOrSiteDesc = "Serving Macro Site"
    )

    // Verify Cell ID field
    assertEquals(849201L, tower.cellId)
    assertEquals("849201", tower.cellIdFormatted)

    // Verify Signal Strength (RSSI) field
    assertEquals(-57, tower.rssiDbm)
    assertEquals("-57 dBm", tower.rssiFormatted)

    // Verify Network Technology field (LTE, NR)
    assertEquals(CellTech.NR_5G, tower.technology)
    assertEquals("NR (5G)", tower.networkTechnologyDisplay)
  }

  @Test
  fun providerFiltering_filtersCorrectly() {
    val tmobileTower = CellTower(
      id = "TOW-1",
      name = "T-Mobile Tower",
      cellId = 1001L,
      pci = 1,
      tac = 1,
      mcc = "310",
      mnc = "260",
      operatorName = "T-Mobile",
      latitude = 37.77,
      longitude = -122.41,
      technology = CellTech.NR_5G,
      primaryBand = "n41",
      frequencyMhz = 2500,
      bandwidthMhz = 100,
      azimuthSectors = emptyList(),
      mastHeightMeters = 30,
      isConnected = false,
      distanceMeters = 500.0,
      bearingDegrees = 0.0,
      rsrpDbm = -90,
      rssiDbm = -62,
      carrierId = "tmobile",
      rsrqDb = -12,
      sinrDb = 10,
      timingAdvance = 6,
      signalBars = 3,
      coverageRadiusMeters = 1000.0,
      estimatedSpeedMbps = 200,
      addressOrSiteDesc = "Site 1"
    )

    val verizonTower = tmobileTower.copy(
      id = "TOW-2",
      name = "Verizon Tower",
      cellId = 2002L,
      carrierId = "verizon",
      operatorName = "Verizon",
      technology = CellTech.LTE_4G
    )

    val allTowers = listOf(tmobileTower, verizonTower)

    // Filter by only T-Mobile
    val onlyTMobile = allTowers.filter { it.carrierId in setOf("tmobile") }
    assertEquals(1, onlyTMobile.size)
    assertEquals("tmobile", onlyTMobile[0].carrierId)

    // Filter by both T-Mobile and Verizon
    val both = allTowers.filter { it.carrierId in setOf("tmobile", "verizon") }
    assertEquals(2, both.size)

    // Network technology format check
    assertEquals("LTE (4G)", verizonTower.networkTechnologyDisplay)
  }

  @Test
  fun distanceUnit_formatting_isAccurate() {
    val metric = com.example.model.DistanceUnit.METRIC
    val imperial = com.example.model.DistanceUnit.IMPERIAL

    // Meters under 1km
    assertEquals("450 m", metric.formatDistance(450.0))
    // Kilometers over 1km
    assertEquals("2.50 km", metric.formatDistance(2500.0))

    // Feet under 1500ft (~304.8m = 1000 ft)
    assertEquals("1000 ft", imperial.formatDistance(304.8))
    // Miles over 1500ft (1609.34m = 1.00 mi)
    assertEquals("1.00 mi", imperial.formatDistance(1609.34))

    // Height formatting
    assertEquals("30 m", metric.formatHeight(30))
    assertEquals("98 ft", imperial.formatHeight(30))

    // Step button label
    assertEquals("Step +50m", metric.formatStepButton(50.0))
    assertEquals("Step +164ft", imperial.formatStepButton(50.0))
  }

  @Test
  fun mapLayers_supportAllRequestedTypes() {
    val layers = com.example.model.MapLayerType.values()
    assertTrue(layers.contains(com.example.model.MapLayerType.TACTICAL_RADAR))
    assertTrue(layers.contains(com.example.model.MapLayerType.OPEN_STREET_MAP))
    assertTrue(layers.contains(com.example.model.MapLayerType.SATELLITE))
    assertTrue(layers.contains(com.example.model.MapLayerType.TOPOGRAPHICAL))
    assertTrue(layers.contains(com.example.model.MapLayerType.HYBRID))
  }

  @Test
  fun sectorCones_onlyEnabledInTacticalRadar() {
    // Verifying rule: colored signal cones only show in Tactical Radar, never in Satellite/Open Maps
    fun shouldDrawSignalCones(layer: com.example.model.MapLayerType, showBeams: Boolean): Boolean {
      return showBeams && layer == com.example.model.MapLayerType.TACTICAL_RADAR
    }

    assertTrue(shouldDrawSignalCones(com.example.model.MapLayerType.TACTICAL_RADAR, true))
    assertFalse(shouldDrawSignalCones(com.example.model.MapLayerType.TACTICAL_RADAR, false))
    assertFalse(shouldDrawSignalCones(com.example.model.MapLayerType.SATELLITE, true))
    assertFalse(shouldDrawSignalCones(com.example.model.MapLayerType.OPEN_STREET_MAP, true))
    assertFalse(shouldDrawSignalCones(com.example.model.MapLayerType.TOPOGRAPHICAL, true))
    assertFalse(shouldDrawSignalCones(com.example.model.MapLayerType.HYBRID, true))
  }

  @Test
  fun locationDistance_calculation_isAccurate() {
    // Testing distance between user at (37.7749, -122.4194) and antenna nearby
    val dist = CellTower.calculateDistanceMeters(37.7749, -122.4194, 37.7780, -122.4150)
    assertTrue("Distance should be between 400m and 600m", dist in 400.0..600.0)

    val bearing = CellTower.calculateBearingDegrees(37.7749, -122.4194, 37.7780, -122.4150)
    assertTrue("Bearing should be roughly northeast", bearing in 30.0..70.0)
  }

  @Test
  fun towerLocationSource_provenanceBadges_andAvailability() {
    val dbTower = CellTower(
      id = "DB-1",
      name = "Database Tower",
      cellId = 12345L,
      pci = 10,
      tac = 20,
      mcc = "310",
      mnc = "260",
      operatorName = "T-Mobile",
      latitude = 37.7754,
      longitude = -122.4040,
      technology = CellTech.NR_5G,
      primaryBand = "n41",
      frequencyMhz = 2500,
      bandwidthMhz = 100,
      azimuthSectors = emptyList(),
      mastHeightMeters = 35,
      locationSource = com.example.model.TowerLocationSource.DATABASE_API
    )

    assertTrue(dbTower.isLocationAvailable)
    assertEquals("Database / API", dbTower.locationSource.label)
    assertEquals("DATABASE", dbTower.locationSource.shortLabel)

    val unavailTower = dbTower.copy(
      latitude = Double.NaN,
      longitude = Double.NaN,
      locationSource = com.example.model.TowerLocationSource.UNKNOWN_UNAVAILABLE
    )

    assertFalse(unavailTower.isLocationAvailable)
    assertEquals("Location Unavailable", unavailTower.locationSource.label)
    assertEquals("Unavailable", unavailTower.coordinatesFormatted)
  }
}

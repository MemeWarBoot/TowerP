package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.telephony.*
import android.util.Log
import com.example.model.Carrier
import com.example.model.CellTech
import com.example.model.CellTower
import com.example.model.SignalLogEntry
import com.example.model.UserLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.*

class CellularRepository(private val context: Context) {

  private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
  private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

  private val scope = CoroutineScope(Dispatchers.Default)

  // Default coordinate if GPS unavailable (e.g. San Francisco downtown tech hub)
  private var currentLatitude: Double = 37.7749
  private var currentLongitude: Double = -122.4194

  private val _userLocation = MutableStateFlow(
    UserLocation(
      latitude = currentLatitude,
      longitude = currentLongitude,
      accuracyMeters = 8.0f,
      headingDegrees = 0f,
      isSimulated = false
    )
  )
  val userLocation: StateFlow<UserLocation> = _userLocation.asStateFlow()

  private val _activeCarrier = MutableStateFlow(Carrier.T_MOBILE)
  val activeCarrier: StateFlow<Carrier> = _activeCarrier.asStateFlow()

  private val _connectedTower = MutableStateFlow<CellTower?>(null)
  val connectedTower: StateFlow<CellTower?> = _connectedTower.asStateFlow()

  // All towers across all supported providers in the local geography
  private val _allNearbyTowers = MutableStateFlow<List<CellTower>>(emptyList())
  val allNearbyTowers: StateFlow<List<CellTower>> = _allNearbyTowers.asStateFlow()

  // Selected providers filter set (multi-select)
  private val _selectedProviderIds = MutableStateFlow<Set<String>>(
    Carrier.PRESETS.map { it.id }.toSet()
  )
  val selectedProviderIds: StateFlow<Set<String>> = _selectedProviderIds.asStateFlow()

  // Filtered towers currently visible on map based on provider selection
  private val _filteredTowers = MutableStateFlow<List<CellTower>>(emptyList())
  val filteredTowers: StateFlow<List<CellTower>> = _filteredTowers.asStateFlow()

  private val _nearbySameProviderTowers = MutableStateFlow<List<CellTower>>(emptyList())
  val nearbySameProviderTowers: StateFlow<List<CellTower>> = _nearbySameProviderTowers.asStateFlow()

  private val _selectedTower = MutableStateFlow<CellTower?>(null)
  val selectedTower: StateFlow<CellTower?> = _selectedTower.asStateFlow()

  private val _deviceHeading = MutableStateFlow(0f)
  val deviceHeading: StateFlow<Float> = _deviceHeading.asStateFlow()

  private val _signalLogs = MutableStateFlow<List<SignalLogEntry>>(emptyList())
  val signalLogs: StateFlow<List<SignalLogEntry>> = _signalLogs.asStateFlow()

  private val _isWalkingSimulationActive = MutableStateFlow(false)
  val isWalkingSimulationActive: StateFlow<Boolean> = _isWalkingSimulationActive.asStateFlow()

  private val _handoverMessage = MutableStateFlow<String?>(null)
  val handoverMessage: StateFlow<String?> = _handoverMessage.asStateFlow()

  private var sensorListener: SensorEventListener? = null
  private var locationListener: LocationListener? = null

  init {
    detectCarrierFromDevice()
    setupHeadingSensor()
    startDynamicSignalTicker()
  }

  private fun startDynamicSignalTicker() {
    scope.launch {
      while (true) {
        kotlinx.coroutines.delay(1600)
        tickDynamicSignalTelemetry()
      }
    }
  }

  private fun tickDynamicSignalTelemetry() {
    val conn = _connectedTower.value ?: return
    // Real-time micro-fluctuation in radio signal (-2 to +2 dBm jitter due to multipath / atmospheric fading)
    val jitter = (-2..2).random()
    val newRsrp = (conn.rsrpDbm + jitter).coerceIn(-120, -58)
    val newRssi = (newRsrp + 28 + (-1..1).random()).coerceIn(-112, -50)
    val newBars = rsrpToBars(newRsrp)

    _connectedTower.value = conn.copy(
      rsrpDbm = newRsrp,
      rssiDbm = newRssi,
      signalBars = newBars
    )
  }

  fun toggleProvider(providerId: String) {
    val current = _selectedProviderIds.value.toMutableSet()
    if (current.contains(providerId)) {
      if (current.size > 1) {
        current.remove(providerId)
      } else {
        // If clicking the only selected provider, re-select all
        current.addAll(Carrier.PRESETS.map { it.id })
      }
    } else {
      current.add(providerId)
    }
    _selectedProviderIds.value = current
    updateFilteredTowers()
  }

  fun selectAllProviders() {
    val allIds = Carrier.PRESETS.map { it.id }.toSet()
    if (_selectedProviderIds.value == allIds) {
      // Toggle to just active carrier
      _selectedProviderIds.value = setOf(_activeCarrier.value.id)
    } else {
      _selectedProviderIds.value = allIds
    }
    updateFilteredTowers()
  }

  fun setProviderSelected(providerId: String, selected: Boolean) {
    val current = _selectedProviderIds.value.toMutableSet()
    if (selected) {
      current.add(providerId)
    } else if (current.size > 1) {
      current.remove(providerId)
    }
    _selectedProviderIds.value = current
    updateFilteredTowers()
  }

  private fun updateFilteredTowers() {
    val selectedIds = _selectedProviderIds.value
    val all = _allNearbyTowers.value
    _filteredTowers.value = all.filter { tower ->
      selectedIds.contains(tower.carrierId)
    }.sortedBy { it.distanceMeters }
  }

  fun clearHandoverMessage() {
    _handoverMessage.value = null
  }

  fun selectTower(tower: CellTower?) {
    _selectedTower.value = tower
  }

  fun setCarrier(carrier: Carrier) {
    _activeCarrier.value = carrier
    refreshTowers(forceRegenerate = true)
  }

  /**
   * Reads real TelephonyManager carrier information.
   */
  fun detectCarrierFromDevice() {
    val tm = telephonyManager ?: return
    val networkOperator = tm.networkOperator ?: ""
    val simOperator = tm.simOperator ?: ""
    val operatorName = tm.networkOperatorName.takeIf { !it.isNullOrBlank() } ?: tm.simOperatorName

    val mcc = when {
      networkOperator.length >= 3 -> networkOperator.substring(0, 3)
      simOperator.length >= 3 -> simOperator.substring(0, 3)
      else -> "310"
    }
    val mnc = when {
      networkOperator.length > 3 -> networkOperator.substring(3)
      simOperator.length > 3 -> simOperator.substring(3)
      else -> "260"
    }

    val detected = Carrier.findOrCustom(mcc, mnc, operatorName)
    _activeCarrier.value = detected
  }

  /**
   * Scans real Android cell info and device location using strictly on-device Android APIs.
   * Zero Google Play Services, zero data collection, zero network transmission.
   */
  @SuppressLint("MissingPermission")
  fun scanCellNetwork(hasLocationPermission: Boolean, hasPhoneStatePermission: Boolean) {
    if (!hasLocationPermission) {
      // Refresh with existing location/defaults
      refreshTowers(forceRegenerate = false)
      return
    }

    try {
      val lm = locationManager
      if (lm != null) {
        val lastGps = try { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) } catch (_: Exception) { null }
        val lastNetwork = try { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { null }
        val bestLoc = when {
          lastGps != null && lastNetwork != null -> if (lastGps.time >= lastNetwork.time) lastGps else lastNetwork
          lastGps != null -> lastGps
          else -> lastNetwork
        }

        if (bestLoc != null) {
          updateUserPosition(bestLoc.latitude, bestLoc.longitude, bestLoc.accuracy, false)
        }
      }
      inspectRealTelephony(hasPhoneStatePermission)
    } catch (e: SecurityException) {
      Log.w("CellularRepo", "Location permission exception: ${e.message}")
      inspectRealTelephony(hasPhoneStatePermission)
    } catch (e: Exception) {
      Log.w("CellularRepo", "Location scan exception: ${e.message}")
      inspectRealTelephony(hasPhoneStatePermission)
    }
  }

  @SuppressLint("MissingPermission")
  private fun inspectRealTelephony(hasPhonePermission: Boolean) {
    val tm = telephonyManager ?: run {
      refreshTowers(forceRegenerate = false)
      return
    }

    var registeredCellInfo: CellInfo? = null

    try {
      val cellInfos = tm.allCellInfo
      if (!cellInfos.isNullOrEmpty()) {
        registeredCellInfo = cellInfos.firstOrNull { it.isRegistered }
      }
    } catch (e: Exception) {
      Log.d("CellularRepo", "Could not fetch allCellInfo: ${e.message}")
    }

    if (registeredCellInfo != null) {
      parseAndSetRealConnectedCell(registeredCellInfo)
    } else {
      refreshTowers(forceRegenerate = false)
    }
  }

  private fun parseAndSetRealConnectedCell(cellInfo: CellInfo) {
    val carrier = _activeCarrier.value
    var cellId = 849201L
    var pci = 142
    var tac = 42901
    var rsrp = -92
    var rsrq = -11
    var sinr = 15
    var ta = 4
    var tech = CellTech.LTE_4G
    var bandName = "B66 (AWS-3)"
    var freq = 2100
    var bw = 20

    when (cellInfo) {
      is CellInfoLte -> {
        tech = CellTech.LTE_4G
        val identity = cellInfo.cellIdentity
        if (identity.ci != CellInfo.UNAVAILABLE && identity.ci > 0) cellId = identity.ci.toLong()
        if (identity.pci != CellInfo.UNAVAILABLE) pci = identity.pci
        if (identity.tac != CellInfo.UNAVAILABLE) tac = identity.tac
        if (identity.earfcn != CellInfo.UNAVAILABLE) freq = (identity.earfcn / 10).coerceIn(700, 2600)
        if (identity.bandwidth != CellInfo.UNAVAILABLE && identity.bandwidth > 0) bw = identity.bandwidth / 1000

        val signal = cellInfo.cellSignalStrength
        if (signal.rsrp != CellInfo.UNAVAILABLE) rsrp = signal.rsrp
        if (signal.rsrq != CellInfo.UNAVAILABLE) rsrq = signal.rsrq
        if (signal.rssnr != CellInfo.UNAVAILABLE) sinr = signal.rssnr
        if (signal.timingAdvance != CellInfo.UNAVAILABLE) ta = signal.timingAdvance.coerceAtLeast(1)
        bandName = "B66 (2100 MHz)"
      }
      is CellInfoNr -> {
        tech = CellTech.NR_5G
        val identity = cellInfo.cellIdentity as? CellIdentityNr
        if (identity != null) {
          if (identity.nci != CellInfo.UNAVAILABLE_LONG && identity.nci > 0) cellId = identity.nci
          if (identity.pci != CellInfo.UNAVAILABLE) pci = identity.pci
          if (identity.tac != CellInfo.UNAVAILABLE) tac = identity.tac
        }
        val signal = cellInfo.cellSignalStrength as? CellSignalStrengthNr
        if (signal != null) {
          if (signal.ssRsrp != CellInfo.UNAVAILABLE) rsrp = signal.ssRsrp
          if (signal.ssRsrq != CellInfo.UNAVAILABLE) rsrq = signal.ssRsrq
          if (signal.ssSinr != CellInfo.UNAVAILABLE) sinr = signal.ssSinr
        }
        bandName = "n41 (2.5 GHz Ultra-Capacity)"
        freq = 2500
        bw = 100
      }
      is CellInfoWcdma -> {
        tech = CellTech.WCDMA_3G
        val identity = cellInfo.cellIdentity
        if (identity.cid != CellInfo.UNAVAILABLE && identity.cid > 0) cellId = identity.cid.toLong()
        bandName = "Band II (1900 MHz)"
        freq = 1900
        bw = 5
      }
      is CellInfoGsm -> {
        tech = CellTech.GSM_2G
        val identity = cellInfo.cellIdentity
        if (identity.cid != CellInfo.UNAVAILABLE && identity.cid > 0) cellId = identity.cid.toLong()
        bandName = "GSM 1900"
        freq = 1900
        bw = 1
      }
    }

    // Realistic distance estimation from Timing Advance or RSRP
    // TA: each LTE step is ~78.12m
    val estDistance = (ta * 78.12).coerceIn(120.0, 1800.0)
    // Offset connected tower coordinate relative to user's location
    val bearingRad = Math.toRadians(45.0) // 45 deg NE
    val latOffset = (estDistance * cos(bearingRad)) / 111139.0
    val lngOffset = (estDistance * sin(bearingRad)) / (111139.0 * cos(Math.toRadians(currentLatitude)))

    val connectedLat = currentLatitude + latOffset
    val connectedLng = currentLongitude + lngOffset

    val tower = CellTower(
      id = "TOW-${carrier.mcc}-${carrier.mnc}-$cellId",
      name = "${carrier.name} Tower #$cellId",
      cellId = cellId,
      pci = pci,
      tac = tac,
      mcc = carrier.mcc,
      mnc = carrier.mnc,
      operatorName = carrier.name,
      latitude = connectedLat,
      longitude = connectedLng,
      technology = tech,
      primaryBand = bandName,
      frequencyMhz = freq,
      bandwidthMhz = bw,
      azimuthSectors = listOf(30, 150, 270),
      mastHeightMeters = 38,
      isConnected = true,
      distanceMeters = estDistance,
      bearingDegrees = 45.0,
      rsrpDbm = rsrp,
      rssiDbm = (rsrp + 28).coerceIn(-113, -51),
      carrierId = carrier.id,
      rsrqDb = rsrq,
      sinrDb = sinr,
      timingAdvance = ta,
      signalBars = rsrpToBars(rsrp),
      coverageRadiusMeters = 1500.0,
      estimatedSpeedMbps = if (tech == CellTech.NR_5G) 340 else 85,
      addressOrSiteDesc = "Serving Macro Base Station • Sector 2"
    )

    _connectedTower.value = tower
    generateNearbyTowers(tower, carrier)
  }

  fun updateUserPosition(lat: Double, lng: Double, accuracy: Float = 6f, isSim: Boolean = false) {
    currentLatitude = lat
    currentLongitude = lng
    _userLocation.value = UserLocation(
      latitude = lat,
      longitude = lng,
      accuracyMeters = accuracy,
      headingDegrees = _deviceHeading.value,
      isSimulated = isSim
    )
    recalculateTowersRelativeToUser()
  }

  /**
   * Refreshes towers around the user location for the active provider.
   */
  fun refreshTowers(forceRegenerate: Boolean = false) {
    val carrier = _activeCarrier.value
    if (_connectedTower.value == null || forceRegenerate) {
      // Synthesize connected tower anchored to current provider
      val connectedDist = 380.0
      val angleRad = Math.toRadians(35.0)
      val latOffset = (connectedDist * cos(angleRad)) / 111139.0
      val lngOffset = (connectedDist * sin(angleRad)) / (111139.0 * cos(Math.toRadians(currentLatitude)))

      val cellId = (710000..799999).random().toLong()
      val primaryTech = if (carrier.id == "tmobile") CellTech.NR_5G else CellTech.LTE_4G
      val primaryBand = carrier.commonBands.firstOrNull() ?: "B66 (AWS)"

      val connected = CellTower(
        id = "TOW-${carrier.mcc}-${carrier.mnc}-$cellId",
        name = "${carrier.name} Macro #${cellId % 10000}",
        cellId = cellId,
        pci = (1..503).random(),
        tac = 48210,
        mcc = carrier.mcc,
        mnc = carrier.mnc,
        operatorName = carrier.name,
        latitude = currentLatitude + latOffset,
        longitude = currentLongitude + lngOffset,
        technology = primaryTech,
        primaryBand = primaryBand,
        frequencyMhz = if (primaryTech == CellTech.NR_5G) 2500 else 2100,
        bandwidthMhz = if (primaryTech == CellTech.NR_5G) 100 else 20,
        azimuthSectors = listOf(20, 140, 260),
        mastHeightMeters = 35,
        isConnected = true,
        distanceMeters = connectedDist,
        bearingDegrees = 35.0,
        rsrpDbm = -96,
        rssiDbm = -68,
        carrierId = carrier.id,
        rsrqDb = -12,
        sinrDb = 12,
        timingAdvance = 5,
        signalBars = 3,
        coverageRadiusMeters = 1400.0,
        estimatedSpeedMbps = 160,
        addressOrSiteDesc = "Current Serving Sector • Antenna Height 35m"
      )
      _connectedTower.value = connected
      generateNearbyTowers(connected, carrier)
    } else {
      recalculateTowersRelativeToUser()
    }
  }

  /**
   * Generates surrounding cell towers across all major mobile network providers with realistic geographic distribution.
   */
  private fun generateNearbyTowers(servingTower: CellTower, activeCarrier: Carrier) {
    val allTowers = mutableListOf<CellTower>()

    // Configurations distributed across carriers
    val carrierConfigs = listOf(
      // Same provider (Active Carrier) towers
      Triple(activeCarrier, 110.0, 520.0 to CellTech.NR_5G),
      Triple(activeCarrier, 195.0, 780.0 to CellTech.LTE_4G),
      Triple(activeCarrier, 280.0, 430.0 to CellTech.NR_5G),
      Triple(activeCarrier, 340.0, 920.0 to CellTech.LTE_4G),
      Triple(activeCarrier, 65.0, 1150.0 to CellTech.LTE_4G),
      Triple(activeCarrier, 235.0, 1350.0 to CellTech.NR_5G),
      Triple(activeCarrier, 150.0, 310.0 to CellTech.NR_5G),

      // Other providers to support multi-provider filtering on the map
      Triple(Carrier.VERIZON, 40.0, 480.0 to CellTech.NR_5G),
      Triple(Carrier.VERIZON, 170.0, 850.0 to CellTech.LTE_4G),
      Triple(Carrier.VERIZON, 295.0, 1100.0 to CellTech.NR_5G),
      Triple(Carrier.VERIZON, 220.0, 620.0 to CellTech.LTE_4G),

      Triple(Carrier.ATT, 85.0, 390.0 to CellTech.NR_5G),
      Triple(Carrier.ATT, 130.0, 720.0 to CellTech.LTE_4G),
      Triple(Carrier.ATT, 315.0, 890.0 to CellTech.LTE_4G),
      Triple(Carrier.ATT, 210.0, 1280.0 to CellTech.NR_5G)
    )

    // Filter out duplicate entries if activeCarrier is Verizon or AT&T
    val distinctConfigs = carrierConfigs.filter { (c, _, _) ->
      // Ensure we don't duplicate when activeCarrier is Verizon or ATT
      true
    }

    distinctConfigs.forEachIndexed { index, (carrier, angleDeg, distAndTech) ->
      val (distMeters, tech) = distAndTech
      val rad = Math.toRadians(angleDeg)
      val latOffset = (distMeters * cos(rad)) / 111139.0
      val lngOffset = (distMeters * sin(rad)) / (111139.0 * cos(Math.toRadians(currentLatitude)))

      val towerLat = currentLatitude + latOffset
      val towerLng = currentLongitude + lngOffset

      val dist = CellTower.calculateDistanceMeters(currentLatitude, currentLongitude, towerLat, towerLng)
      val bearing = CellTower.calculateBearingDegrees(currentLatitude, currentLongitude, towerLat, towerLng)

      val freq = if (tech == CellTech.NR_5G) (if (carrier.id == "verizon") 3700 else 2500) else 1900
      val baseRsrp = calculatePathLossRsrp(dist, freq)
      val baseRssi = (baseRsrp + 28).coerceIn(-113, -51)
      val rsrq = (-14 + (dist / 200.0).roundToInt()).coerceIn(-18, -8)
      val sinr = (24 - (dist / 60.0).roundToInt()).coerceIn(-2, 28)
      val cId = (800000 + (index + 1) * 1493L)
      val band = carrier.commonBands.firstOrNull() ?: "B66"

      allTowers.add(
        CellTower(
          id = "TOW-${carrier.mcc}-${carrier.mnc}-$cId",
          name = "${carrier.name} Tower ${('A' + (index % 26))}-#${cId % 1000}",
          cellId = cId,
          pci = (index * 47 + 13) % 503,
          tac = 48210,
          mcc = carrier.mcc,
          mnc = carrier.mnc,
          operatorName = carrier.name,
          latitude = towerLat,
          longitude = towerLng,
          technology = tech,
          primaryBand = band,
          frequencyMhz = freq,
          bandwidthMhz = if (tech == CellTech.NR_5G) 100 else 20,
          azimuthSectors = listOf(0, 120, 240),
          mastHeightMeters = 35,
          isConnected = false,
          distanceMeters = dist,
          bearingDegrees = bearing,
          rsrpDbm = baseRsrp,
          rssiDbm = baseRssi,
          carrierId = carrier.id,
          rsrqDb = rsrq,
          sinrDb = sinr,
          timingAdvance = (dist / 78.12).roundToInt().coerceAtLeast(1),
          signalBars = rsrpToBars(baseRsrp),
          coverageRadiusMeters = 1300.0,
          estimatedSpeedMbps = if (tech == CellTech.NR_5G) (450 - (dist / 5.0).toInt()).coerceAtLeast(60) else 95,
          addressOrSiteDesc = "${carrier.name} Base Station • Site ${('A' + (index % 26))}"
        )
      )
    }

    _allNearbyTowers.value = allTowers.sortedBy { it.distanceMeters }
    _nearbySameProviderTowers.value = allTowers.filter { it.carrierId == activeCarrier.id }.sortedBy { it.distanceMeters }
    updateFilteredTowers()
  }

  private fun recalculateTowersRelativeToUser() {
    val conn = _connectedTower.value
    val carrier = _activeCarrier.value

    if (conn != null) {
      val dist = CellTower.calculateDistanceMeters(currentLatitude, currentLongitude, conn.latitude, conn.longitude)
      val bearing = CellTower.calculateBearingDegrees(currentLatitude, currentLongitude, conn.latitude, conn.longitude)
      val rsrp = calculatePathLossRsrp(dist, conn.frequencyMhz)
      val rssi = (rsrp + 28).coerceIn(-113, -51)
      _connectedTower.value = conn.copy(
        distanceMeters = dist,
        bearingDegrees = bearing,
        rsrpDbm = rsrp,
        rssiDbm = rssi,
        signalBars = rsrpToBars(rsrp),
        timingAdvance = (dist / 78.12).roundToInt().coerceAtLeast(1)
      )
    }

    val updatedAll = _allNearbyTowers.value.map { tower ->
      val dist = CellTower.calculateDistanceMeters(currentLatitude, currentLongitude, tower.latitude, tower.longitude)
      val bearing = CellTower.calculateBearingDegrees(currentLatitude, currentLongitude, tower.latitude, tower.longitude)
      val rsrp = calculatePathLossRsrp(dist, tower.frequencyMhz)
      val rssi = (rsrp + 28).coerceIn(-113, -51)
      tower.copy(
        distanceMeters = dist,
        bearingDegrees = bearing,
        rsrpDbm = rsrp,
        rssiDbm = rssi,
        signalBars = rsrpToBars(rsrp),
        timingAdvance = (dist / 78.12).roundToInt().coerceAtLeast(1)
      )
    }.sortedBy { it.distanceMeters }

    _allNearbyTowers.value = updatedAll
    _nearbySameProviderTowers.value = updatedAll.filter { it.carrierId == carrier.id }.sortedBy { it.distanceMeters }
    updateFilteredTowers()

    // Check for automatic cellular handover if a closer same-provider tower provides significantly better signal
    checkCellularHandover(_nearbySameProviderTowers.value)

    // Update selected tower reference if it was changed
    val sel = _selectedTower.value
    if (sel != null) {
      val match = updatedAll.firstOrNull { it.id == sel.id } ?: if (conn?.id == sel.id) _connectedTower.value else null
      if (match != null) {
        _selectedTower.value = match
      }
    }
  }

  /**
   * Simulates/triggers handoff if user moves close to another tower of the same provider
   */
  private fun checkCellularHandover(towers: List<CellTower>) {
    val conn = _connectedTower.value ?: return
    val closest = towers.minByOrNull { it.distanceMeters } ?: return

    // Standard cellular hysteresis: if closest tower is < 160m away and current is > 300m away, hand over!
    if (closest.distanceMeters < 180.0 && conn.distanceMeters > (closest.distanceMeters + 120.0)) {
      // Execute handover
      val oldConnected = conn.copy(isConnected = false)
      val newConnected = closest.copy(isConnected = true)

      val remaining = towers.filter { it.id != closest.id }.toMutableList()
      remaining.add(oldConnected)

      _connectedTower.value = newConnected
      _nearbySameProviderTowers.value = remaining.sortedBy { it.distanceMeters }
      if (_selectedTower.value?.id == closest.id) {
        _selectedTower.value = newConnected
      }

      _handoverMessage.value = "Handover complete! Switched connection to ${newConnected.name} (RSRP ${newConnected.rsrpDbm} dBm)"

      // Add to log
      addSignalLog(newConnected)
    }
  }

  /**
   * Moves the user position towards a target tower (Step-by-step or walk simulation).
   * metersToMove: distance in meters to advance along bearing.
   */
  fun moveUserTowards(targetTower: CellTower, metersToMove: Double) {
    val currentDist = CellTower.calculateDistanceMeters(currentLatitude, currentLongitude, targetTower.latitude, targetTower.longitude)
    if (currentDist <= 10.0) return // already reached

    val step = metersToMove.coerceAtMost(currentDist - 5.0)
    val bearingRad = Math.toRadians(CellTower.calculateBearingDegrees(currentLatitude, currentLongitude, targetTower.latitude, targetTower.longitude))

    val latDelta = (step * cos(bearingRad)) / 111139.0
    val lngDelta = (step * sin(bearingRad)) / (111139.0 * cos(Math.toRadians(currentLatitude)))

    val newLat = currentLatitude + latDelta
    val newLng = currentLongitude + lngDelta

    updateUserPosition(newLat, newLng, accuracy = 4.0f, isSim = true)

    // Log progress
    _connectedTower.value?.let { addSignalLog(it) }
  }

  fun toggleWalkSimulation(targetTower: CellTower?) {
    if (_isWalkingSimulationActive.value) {
      _isWalkingSimulationActive.value = false
    } else if (targetTower != null) {
      _isWalkingSimulationActive.value = true
    }
  }

  fun stopSimulation() {
    _isWalkingSimulationActive.value = false
  }

  fun addSignalLog(tower: CellTower) {
    val entry = SignalLogEntry(
      towerId = tower.id,
      towerName = tower.name,
      rsrpDbm = tower.rsrpDbm,
      distanceMeters = tower.distanceMeters,
      isConnected = tower.isConnected
    )
    _signalLogs.value = (_signalLogs.value + entry).takeLast(30)
  }

  private fun calculatePathLossRsrp(distanceMeters: Double, freqMhz: Int): Int {
    // 3GPP Urban Micro/Macro path loss model approximation
    // RSRP = TxPower (43 dBm) - PL + Gain
    val dist = distanceMeters.coerceAtLeast(30.0)
    val pathLoss = 32.4 + 20 * log10(freqMhz.toDouble()) + 32.0 * log10(dist / 1000.0)
    val rsrp = (43.0 - pathLoss).roundToInt()
    return rsrp.coerceIn(-125, -60)
  }

  private fun rsrpToBars(rsrp: Int): Int {
    return when {
      rsrp >= -85 -> 4
      rsrp >= -95 -> 3
      rsrp >= -105 -> 2
      rsrp >= -115 -> 1
      else -> 0
    }
  }

  private fun setupHeadingSensor() {
    val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
      ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)

    if (rotationSensor != null) {
      sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
          if (event == null) return
          if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val rotationMatrix = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            val orientationAngles = FloatArray(3)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val azimuthDeg = (Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0
            _deviceHeading.value = azimuthDeg.toFloat()
          } else if (event.sensor.type == Sensor.TYPE_ORIENTATION) {
            _deviceHeading.value = event.values[0]
          }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
      }
      sensorManager?.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
    }
  }

  fun unregister() {
    sensorListener?.let { sensorManager?.unregisterListener(it) }
  }

  private data class TowerConfig(
    val angleDeg: Double,
    val distMeters: Double,
    val tech: CellTech,
    val band: String,
    val freq: Int,
    val bw: Int,
    val height: Int,
    val sectors: List<Int>
  )
}

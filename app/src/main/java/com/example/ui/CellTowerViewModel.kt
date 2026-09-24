package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CellularRepository
import com.example.model.Carrier
import com.example.model.CellTower
import com.example.model.DistanceUnit
import com.example.model.MapLayerType
import com.example.model.SignalLogEntry
import com.example.model.UserLocation
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppViewTab(val label: String) {
  MAP("Radar Map"),
  MOVE_CLOSER("Move Closer"),
  TOWER_LIST("Towers List"),
  DIAGNOSTICS("RF Diagnostics")
}

data class MapViewportState(
  val zoomLevel: Float = 1.0f, // 1.0f = default ~1.5km radius
  val offsetX: Float = 0f,
  val offsetY: Float = 0f,
  val isHeadingUp: Boolean = false,
  val showRangeRings: Boolean = true,
  val showSectorBeams: Boolean = true
)

class CellTowerViewModel(application: Application) : AndroidViewModel(application) {

  val repository = CellularRepository(application)
  private val appPreferences = com.example.data.AppPreferences(application)

  val userLocation: StateFlow<UserLocation> = repository.userLocation
  val activeCarrier: StateFlow<Carrier> = repository.activeCarrier
  val connectedTower: StateFlow<CellTower?> = repository.connectedTower
  val allNearbyTowers: StateFlow<List<CellTower>> = repository.allNearbyTowers
  val selectedProviderIds: StateFlow<Set<String>> = repository.selectedProviderIds
  val filteredTowers: StateFlow<List<CellTower>> = repository.filteredTowers
  val nearbySameProviderTowers: StateFlow<List<CellTower>> = repository.nearbySameProviderTowers
  val selectedTower: StateFlow<CellTower?> = repository.selectedTower
  val deviceHeading: StateFlow<Float> = repository.deviceHeading
  val signalLogs: StateFlow<List<SignalLogEntry>> = repository.signalLogs
  val isWalkingSimulationActive: StateFlow<Boolean> = repository.isWalkingSimulationActive
  val handoverMessage: StateFlow<String?> = repository.handoverMessage

  private val _activeTab = MutableStateFlow(AppViewTab.MAP)
  val activeTab: StateFlow<AppViewTab> = _activeTab.asStateFlow()

  private val _mapViewport = MutableStateFlow(
    MapViewportState(
      isHeadingUp = appPreferences.isHeadingUp(),
      showRangeRings = appPreferences.isShowRangeRings(),
      showSectorBeams = appPreferences.isShowSectorBeams()
    )
  )
  val mapViewport: StateFlow<MapViewportState> = _mapViewport.asStateFlow()

  private val _hasPermissions = MutableStateFlow(false)
  val hasPermissions: StateFlow<Boolean> = _hasPermissions.asStateFlow()

  private val _filterOnly5G = MutableStateFlow(appPreferences.getFilterOnly5G())
  val filterOnly5G: StateFlow<Boolean> = _filterOnly5G.asStateFlow()

  private val _filterMaxDistanceMeters = MutableStateFlow(appPreferences.getFilterMaxDistance())
  val filterMaxDistanceMeters: StateFlow<Int> = _filterMaxDistanceMeters.asStateFlow()

  private val _mapLayerType = MutableStateFlow(appPreferences.getMapLayerType())
  val mapLayerType: StateFlow<MapLayerType> = _mapLayerType.asStateFlow()

  private val _distanceUnit = MutableStateFlow(appPreferences.getDistanceUnit())
  val distanceUnit: StateFlow<DistanceUnit> = _distanceUnit.asStateFlow()

  private var simulationJob: Job? = null

  init {
    // Initial scan with fallback
    repository.scanCellNetwork(hasLocationPermission = false, hasPhoneStatePermission = false)

    // Observe simulation state
    viewModelScope.launch {
      isWalkingSimulationActive.collect { active ->
        if (active) {
          startSimulationLoop()
        } else {
          simulationJob?.cancel()
        }
      }
    }
  }

  fun setTab(tab: AppViewTab) {
    _activeTab.value = tab
  }

  fun onPermissionsGranted() {
    _hasPermissions.value = true
    repository.scanCellNetwork(hasLocationPermission = true, hasPhoneStatePermission = true)
  }

  fun scanNetwork() {
    repository.scanCellNetwork(
      hasLocationPermission = _hasPermissions.value,
      hasPhoneStatePermission = _hasPermissions.value
    )
  }

  fun selectTower(tower: CellTower?) {
    repository.selectTower(tower)
  }

  fun selectCarrier(carrier: Carrier) {
    repository.setCarrier(carrier)
  }

  fun toggleProvider(providerId: String) {
    repository.toggleProvider(providerId)
  }

  fun selectAllProviders() {
    repository.selectAllProviders()
  }

  fun setProviderSelected(providerId: String, selected: Boolean) {
    repository.setProviderSelected(providerId, selected)
  }

  fun toggleFilter5G() {
    val newFilter = !_filterOnly5G.value
    _filterOnly5G.value = newFilter
    appPreferences.setFilterOnly5G(newFilter)
  }

  fun setMaxDistanceFilter(distance: Int) {
    _filterMaxDistanceMeters.value = distance
    appPreferences.setFilterMaxDistance(distance)
  }

  fun setMapLayer(layer: MapLayerType) {
    _mapLayerType.value = layer
    appPreferences.setMapLayerType(layer)
  }

  fun setDistanceUnit(unit: DistanceUnit) {
    _distanceUnit.value = unit
    appPreferences.setDistanceUnit(unit)
  }

  fun toggleDistanceUnit() {
    val newUnit = if (_distanceUnit.value == DistanceUnit.METRIC) {
      DistanceUnit.IMPERIAL
    } else {
      DistanceUnit.METRIC
    }
    _distanceUnit.value = newUnit
    appPreferences.setDistanceUnit(newUnit)
  }

  fun clearHandoverMessage() {
    repository.clearHandoverMessage()
  }

  // --- Map Controls ---
  fun zoomIn() {
    _mapViewport.value = _mapViewport.value.copy(
      zoomLevel = (_mapViewport.value.zoomLevel * 1.35f).coerceAtMost(4.5f)
    )
  }

  fun zoomOut() {
    _mapViewport.value = _mapViewport.value.copy(
      zoomLevel = (_mapViewport.value.zoomLevel / 1.35f).coerceAtLeast(0.4f)
    )
  }

  fun onMapPan(deltaX: Float, deltaY: Float) {
    _mapViewport.value = _mapViewport.value.copy(
      offsetX = _mapViewport.value.offsetX + deltaX,
      offsetY = _mapViewport.value.offsetY + deltaY
    )
  }

  fun onMapZoom(scaleDelta: Float) {
    val newZoom = (_mapViewport.value.zoomLevel * scaleDelta).coerceIn(0.4f, 4.5f)
    _mapViewport.value = _mapViewport.value.copy(zoomLevel = newZoom)
  }

  fun resetMapToUser() {
    _mapViewport.value = _mapViewport.value.copy(
      offsetX = 0f,
      offsetY = 0f
    )
  }

  fun toggleHeadingUp() {
    val newHdg = !_mapViewport.value.isHeadingUp
    _mapViewport.value = _mapViewport.value.copy(
      isHeadingUp = newHdg
    )
    appPreferences.setHeadingUp(newHdg)
  }

  fun toggleRangeRings() {
    val newRings = !_mapViewport.value.showRangeRings
    _mapViewport.value = _mapViewport.value.copy(
      showRangeRings = newRings
    )
    appPreferences.setShowRangeRings(newRings)
  }

  fun toggleSectorBeams() {
    val newBeams = !_mapViewport.value.showSectorBeams
    _mapViewport.value = _mapViewport.value.copy(
      showSectorBeams = newBeams
    )
    appPreferences.setShowSectorBeams(newBeams)
  }

  fun setMapLayerType(layerType: MapLayerType) {
    setMapLayer(layerType)
  }

  // --- Navigation & Move Closer ---
  fun startMoveCloserTo(tower: CellTower) {
    repository.selectTower(tower)
    _activeTab.value = AppViewTab.MOVE_CLOSER
  }

  fun locateTowerOnMap(tower: CellTower) {
    repository.selectTower(tower)
    _mapViewport.value = _mapViewport.value.copy(
      isHeadingUp = true,
      offsetX = 0f,
      offsetY = 0f
    )
    appPreferences.setHeadingUp(true)
    _activeTab.value = AppViewTab.MAP
  }

  fun stepCloserToSelectedTower(stepMeters: Double = 50.0) {
    val target = selectedTower.value ?: return
    repository.moveUserTowards(target, stepMeters)
  }

  fun toggleWalkSimulation() {
    val target = selectedTower.value
    if (target != null) {
      repository.toggleWalkSimulation(target)
    }
  }

  private fun startSimulationLoop() {
    simulationJob?.cancel()
    simulationJob = viewModelScope.launch {
      while (isActive && isWalkingSimulationActive.value) {
        val target = selectedTower.value
        if (target != null && target.distanceMeters > 15.0) {
          // Walk speed ~15 meters every 700ms (fast walk/jog simulation)
          repository.moveUserTowards(target, 15.0)
          delay(700)
        } else {
          repository.stopSimulation()
          break
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    repository.unregister()
    simulationJob?.cancel()
  }
}

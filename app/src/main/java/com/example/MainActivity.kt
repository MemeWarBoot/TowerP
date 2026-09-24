package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Carrier
import com.example.ui.AppViewTab
import com.example.ui.CellTowerViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {

  private val viewModel: CellTowerViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        MainScreen(viewModel = viewModel)
      }
    }
  }
}

@Composable
fun MainScreen(viewModel: CellTowerViewModel) {
  val context = LocalContext.current

  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val activeCarrier by viewModel.activeCarrier.collectAsStateWithLifecycle()
  val connectedTower by viewModel.connectedTower.collectAsStateWithLifecycle()
  val allNearbyTowers by viewModel.allNearbyTowers.collectAsStateWithLifecycle()
  val filteredTowers by viewModel.filteredTowers.collectAsStateWithLifecycle()
  val selectedProviderIds by viewModel.selectedProviderIds.collectAsStateWithLifecycle()
  val nearbyTowers by viewModel.nearbySameProviderTowers.collectAsStateWithLifecycle()
  val selectedTower by viewModel.selectedTower.collectAsStateWithLifecycle()
  val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
  val deviceHeading by viewModel.deviceHeading.collectAsStateWithLifecycle()
  val mapViewport by viewModel.mapViewport.collectAsStateWithLifecycle()
  val signalLogs by viewModel.signalLogs.collectAsStateWithLifecycle()
  val isWalkingSimulationActive by viewModel.isWalkingSimulationActive.collectAsStateWithLifecycle()
  val handoverMessage by viewModel.handoverMessage.collectAsStateWithLifecycle()
  val filterOnly5G by viewModel.filterOnly5G.collectAsStateWithLifecycle()
  val mapLayerType by viewModel.mapLayerType.collectAsStateWithLifecycle()
  val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()

  var isDetailSheetOpen by remember { mutableStateOf(false) }
  var isMapLayerSheetOpen by remember { mutableStateOf(false) }

  // Runtime Permissions Request (Supports both Precise GPS and General/Coarse Location)
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
    val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    val phoneGranted = permissions[Manifest.permission.READ_PHONE_STATE] == true
    if (fineGranted || coarseGranted || phoneGranted) {
      viewModel.onPermissionsGranted()
    }
  }

  LaunchedEffect(Unit) {
    val fineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val phoneState = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

    if (fineLocation || coarseLocation) {
      viewModel.onPermissionsGranted()
    } else {
      permissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
          Manifest.permission.READ_PHONE_STATE
        )
      )
    }
  }

  Scaffold(
    modifier = Modifier
      .fillMaxSize()
      .background(TechDarkBg),
    containerColor = TechDarkBg,
    topBar = {
      TopBarAndCarrierSelector(
        activeCarrier = activeCarrier,
        selectedProviderIds = selectedProviderIds,
        allProviders = Carrier.PRESETS,
        onToggleProvider = { viewModel.toggleProvider(it) },
        onSelectAllProviders = { viewModel.selectAllProviders() },
        onSelectCarrier = { viewModel.selectCarrier(it) },
        connectedTower = connectedTower,
        allTowersCount = allNearbyTowers.size,
        onScanClick = { viewModel.scanNetwork() },
        onOpenMapLayers = { isMapLayerSheetOpen = true },
        modifier = Modifier.statusBarsPadding()
      )
    },
    bottomBar = {
      NavigationBar(
        containerColor = TechDarkSurface,
        tonalElevation = 8.dp,
        modifier = Modifier.testTag("main_bottom_nav")
      ) {
        NavigationBarItem(
          selected = activeTab == AppViewTab.MAP,
          onClick = { viewModel.setTab(AppViewTab.MAP) },
          icon = { Icon(Icons.Default.Map, contentDescription = "Radar Map") },
          label = { Text("Radar Map", fontSize = 11.sp) },
          colors = NavigationBarItemDefaults.colors(
            selectedIconColor = CyanNeon,
            selectedTextColor = CyanNeon,
            indicatorColor = CyanNeon.copy(alpha = 0.2f),
            unselectedIconColor = TextSecondaryDark,
            unselectedTextColor = TextSecondaryDark
          ),
          modifier = Modifier.testTag("nav_tab_map")
        )

        NavigationBarItem(
          selected = activeTab == AppViewTab.MOVE_CLOSER,
          onClick = { viewModel.setTab(AppViewTab.MOVE_CLOSER) },
          icon = {
            BadgedBox(
              badge = {
                if (isWalkingSimulationActive) {
                  Badge(containerColor = AmberWarning)
                }
              }
            ) {
              Icon(Icons.Default.Navigation, contentDescription = "Move Closer")
            }
          },
          label = { Text("Move Closer", fontSize = 11.sp) },
          colors = NavigationBarItemDefaults.colors(
            selectedIconColor = CyanNeon,
            selectedTextColor = CyanNeon,
            indicatorColor = CyanNeon.copy(alpha = 0.2f),
            unselectedIconColor = TextSecondaryDark,
            unselectedTextColor = TextSecondaryDark
          ),
          modifier = Modifier.testTag("nav_tab_move_closer")
        )

        NavigationBarItem(
          selected = activeTab == AppViewTab.TOWER_LIST,
          onClick = { viewModel.setTab(AppViewTab.TOWER_LIST) },
          icon = {
            BadgedBox(
              badge = {
                Badge(containerColor = TechDarkSurfaceVariant) {
                  Text(nearbyTowers.size.toString(), color = CyanNeon, fontSize = 9.sp)
                }
              }
            ) {
              Icon(Icons.Default.FormatListBulleted, contentDescription = "Towers List")
            }
          },
          label = { Text("Towers", fontSize = 11.sp) },
          colors = NavigationBarItemDefaults.colors(
            selectedIconColor = CyanNeon,
            selectedTextColor = CyanNeon,
            indicatorColor = CyanNeon.copy(alpha = 0.2f),
            unselectedIconColor = TextSecondaryDark,
            unselectedTextColor = TextSecondaryDark
          ),
          modifier = Modifier.testTag("nav_tab_tower_list")
        )

        NavigationBarItem(
          selected = activeTab == AppViewTab.DIAGNOSTICS,
          onClick = { viewModel.setTab(AppViewTab.DIAGNOSTICS) },
          icon = { Icon(Icons.Default.Equalizer, contentDescription = "RF Diagnostics") },
          label = { Text("Diagnostics", fontSize = 11.sp) },
          colors = NavigationBarItemDefaults.colors(
            selectedIconColor = CyanNeon,
            selectedTextColor = CyanNeon,
            indicatorColor = CyanNeon.copy(alpha = 0.2f),
            unselectedIconColor = TextSecondaryDark,
            unselectedTextColor = TextSecondaryDark
          ),
          modifier = Modifier.testTag("nav_tab_diagnostics")
        )
      }
    }
  ) { paddingValues ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
    ) {
      // Main Active Screen Tab Content
      when (activeTab) {
        AppViewTab.MAP -> {
          InteractiveRadarMap(
            userLocation = userLocation,
            connectedTower = connectedTower,
            nearbyTowers = filteredTowers,
            allTowers = allNearbyTowers,
            allProviders = Carrier.PRESETS,
            selectedProviderIds = selectedProviderIds,
            onToggleProvider = { viewModel.toggleProvider(it) },
            onSelectAllProviders = { viewModel.selectAllProviders() },
            selectedTower = selectedTower,
            viewportState = mapViewport,
            deviceHeading = deviceHeading,
            mapLayerType = mapLayerType,
            onSelectMapLayer = { viewModel.setMapLayerType(it) },
            distanceUnit = distanceUnit,
            onToggleDistanceUnit = { viewModel.toggleDistanceUnit() },
            onSelectDistanceUnit = { viewModel.setDistanceUnit(it) },
            onOpenLayerSelector = { isMapLayerSheetOpen = true },
            onTowerClick = { tower ->
              viewModel.selectTower(tower)
              isDetailSheetOpen = true
            },
            onMapPan = { dx, dy -> viewModel.onMapPan(dx, dy) },
            onMapZoom = { scale -> viewModel.onMapZoom(scale) },
            onResetToUser = { viewModel.resetMapToUser() },
            onToggleHeadingUp = { viewModel.toggleHeadingUp() },
            onToggleRangeRings = { viewModel.toggleRangeRings() },
            onZoomIn = { viewModel.zoomIn() },
            onZoomOut = { viewModel.zoomOut() },
            onOpenConnectedTowerDetails = {
              connectedTower?.let {
                viewModel.selectTower(it)
                isDetailSheetOpen = true
              }
            }
          )
        }

        AppViewTab.MOVE_CLOSER -> {
          MoveCloserHUD(
            targetTower = selectedTower,
            connectedTower = connectedTower,
            nearbyTowers = nearbyTowers,
            deviceHeading = deviceHeading,
            isWalkingSimulationActive = isWalkingSimulationActive,
            onSelectTower = { viewModel.selectTower(it) },
            onStepCloser = { stepMeters -> viewModel.stepCloserToSelectedTower(stepMeters) },
            onToggleSimulation = { viewModel.toggleWalkSimulation() },
            onOpenMap = {
              selectedTower?.let { viewModel.locateTowerOnMap(it) } ?: viewModel.setTab(AppViewTab.MAP)
            },
            distanceUnit = distanceUnit
          )
        }

        AppViewTab.TOWER_LIST -> {
          TowerListView(
            connectedTower = connectedTower,
            nearbyTowers = filteredTowers,
            allTowers = allNearbyTowers,
            allProviders = Carrier.PRESETS,
            selectedProviderIds = selectedProviderIds,
            onToggleProvider = { viewModel.toggleProvider(it) },
            onSelectAllProviders = { viewModel.selectAllProviders() },
            activeCarrier = activeCarrier,
            filterOnly5G = filterOnly5G,
            onToggleFilter5G = { viewModel.toggleFilter5G() },
            onSelectTower = { tower ->
              viewModel.selectTower(tower)
              isDetailSheetOpen = true
            },
            onMoveCloser = { tower ->
              viewModel.startMoveCloserTo(tower)
            },
            onLocateOnMap = { tower ->
              viewModel.locateTowerOnMap(tower)
            },
            distanceUnit = distanceUnit
          )
        }

        AppViewTab.DIAGNOSTICS -> {
          DiagnosticsView(
            connectedTower = connectedTower,
            activeCarrier = activeCarrier,
            signalLogs = signalLogs
          )
        }
      }

      // Handover Notification Banner (Auto-pops when user approaches tower and handoff occurs)
      AnimatedVisibility(
        visible = handoverMessage != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(16.dp)
      ) {
        handoverMessage?.let { msg ->
          Surface(
            color = ElectricGreen,
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.CellTower, contentDescription = null, tint = TechDarkBg)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = msg,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                  color = TechDarkBg
                )
              }
              IconButton(onClick = { viewModel.clearHandoverMessage() }) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TechDarkBg)
              }
            }
          }
        }
      }
    }
  }

  // Modal Bottom Sheet for Tower Details
  if (isDetailSheetOpen && selectedTower != null) {
    TowerDetailSheet(
      tower = selectedTower!!,
      onDismiss = { isDetailSheetOpen = false },
      onMoveCloser = { tower ->
        viewModel.startMoveCloserTo(tower)
        isDetailSheetOpen = false
      },
      onStepCloser = { stepMeters ->
        viewModel.stepCloserToSelectedTower(stepMeters)
      },
      onLocateOnMap = { tower ->
        viewModel.locateTowerOnMap(tower)
        isDetailSheetOpen = false
      },
      distanceUnit = distanceUnit
    )
  }

  // Modal Bottom Sheet for Map Layers & Topo / Units Selection
  if (isMapLayerSheetOpen) {
    MapLayerSelectorSheet(
      currentLayer = mapLayerType,
      onSelectLayer = { layer ->
        viewModel.setMapLayer(layer)
        isMapLayerSheetOpen = false
      },
      currentUnit = distanceUnit,
      onSelectUnit = { unit ->
        viewModel.setDistanceUnit(unit)
      },
      onDismiss = { isMapLayerSheetOpen = false }
    )
  }
}

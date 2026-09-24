package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.Carrier
import com.example.model.DistanceUnit
import com.example.model.MapLayerType

class AppPreferences(context: Context) {

  private val prefs: SharedPreferences = context.getSharedPreferences("tower_pulse_prefs", Context.MODE_PRIVATE)

  companion object {
    private const val KEY_MAP_LAYER = "key_map_layer"
    private const val KEY_DISTANCE_UNIT = "key_distance_unit"
    private const val KEY_ACTIVE_CARRIER = "key_active_carrier"
    private const val KEY_SELECTED_PROVIDERS = "key_selected_providers"
    private const val KEY_FILTER_5G = "key_filter_5g"
    private const val KEY_FILTER_MAX_DISTANCE = "key_filter_max_distance"
    private const val KEY_HEADING_UP = "key_heading_up"
    private const val KEY_SHOW_RANGE_RINGS = "key_show_range_rings"
    private const val KEY_SHOW_SECTOR_BEAMS = "key_show_sector_beams"
    private const val KEY_LAST_LATITUDE = "key_last_latitude"
    private const val KEY_LAST_LONGITUDE = "key_last_longitude"
    private const val KEY_HAS_SAVED_LOCATION = "key_has_saved_location"
  }

  fun hasSavedLocation(): Boolean {
    return prefs.getBoolean(KEY_HAS_SAVED_LOCATION, false)
  }

  fun getLastLatitude(): Double {
    return prefs.getString(KEY_LAST_LATITUDE, "0.0")?.toDoubleOrNull() ?: 0.0
  }

  fun getLastLongitude(): Double {
    return prefs.getString(KEY_LAST_LONGITUDE, "0.0")?.toDoubleOrNull() ?: 0.0
  }

  fun saveLastLocation(lat: Double, lng: Double) {
    prefs.edit()
      .putString(KEY_LAST_LATITUDE, lat.toString())
      .putString(KEY_LAST_LONGITUDE, lng.toString())
      .putBoolean(KEY_HAS_SAVED_LOCATION, true)
      .apply()
  }

  fun getMapLayerType(): MapLayerType {
    val id = prefs.getString(KEY_MAP_LAYER, MapLayerType.TACTICAL_RADAR.id)
    return MapLayerType.values().firstOrNull { it.id == id } ?: MapLayerType.TACTICAL_RADAR
  }

  fun setMapLayerType(layer: MapLayerType) {
    prefs.edit().putString(KEY_MAP_LAYER, layer.id).apply()
  }

  fun getDistanceUnit(): DistanceUnit {
    val name = prefs.getString(KEY_DISTANCE_UNIT, DistanceUnit.METRIC.name)
    return try {
      DistanceUnit.valueOf(name ?: DistanceUnit.METRIC.name)
    } catch (_: Exception) {
      DistanceUnit.METRIC
    }
  }

  fun setDistanceUnit(unit: DistanceUnit) {
    prefs.edit().putString(KEY_DISTANCE_UNIT, unit.name).apply()
  }

  fun getActiveCarrier(): Carrier? {
    val id = prefs.getString(KEY_ACTIVE_CARRIER, null) ?: return null
    return Carrier.PRESETS.firstOrNull { it.id == id }
  }

  fun setActiveCarrier(carrier: Carrier) {
    prefs.edit().putString(KEY_ACTIVE_CARRIER, carrier.id).apply()
  }

  fun getSelectedProviderIds(): Set<String>? {
    val set = prefs.getStringSet(KEY_SELECTED_PROVIDERS, null)
    return set?.toSet()
  }

  fun setSelectedProviderIds(ids: Set<String>) {
    prefs.edit().putStringSet(KEY_SELECTED_PROVIDERS, ids).apply()
  }

  fun getFilterOnly5G(): Boolean {
    return prefs.getBoolean(KEY_FILTER_5G, false)
  }

  fun setFilterOnly5G(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_FILTER_5G, enabled).apply()
  }

  fun getFilterMaxDistance(): Int {
    return prefs.getInt(KEY_FILTER_MAX_DISTANCE, 2500)
  }

  fun setFilterMaxDistance(distance: Int) {
    prefs.edit().putInt(KEY_FILTER_MAX_DISTANCE, distance).apply()
  }

  fun isHeadingUp(): Boolean {
    return prefs.getBoolean(KEY_HEADING_UP, true)
  }

  fun setHeadingUp(headingUp: Boolean) {
    prefs.edit().putBoolean(KEY_HEADING_UP, headingUp).apply()
  }

  fun isShowRangeRings(): Boolean {
    return prefs.getBoolean(KEY_SHOW_RANGE_RINGS, true)
  }

  fun setShowRangeRings(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_RANGE_RINGS, show).apply()
  }

  fun isShowSectorBeams(): Boolean {
    return prefs.getBoolean(KEY_SHOW_SECTOR_BEAMS, true)
  }

  fun setShowSectorBeams(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_SECTOR_BEAMS, show).apply()
  }
}

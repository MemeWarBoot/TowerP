package com.example.model

enum class MapLayerType(
  val id: String,
  val label: String,
  val subtitle: String,
  val tileUrlTemplate: String? = null
) {
  TACTICAL_RADAR(
    id = "tactical_radar",
    label = "Tactical Radar",
    subtitle = "Dark cyber RF radar grid with high-contrast azimuth sectors",
    tileUrlTemplate = null
  ),
  OPEN_STREET_MAP(
    id = "open_street_map",
    label = "Open Maps (OSM)",
    subtitle = "Standard open street network, buildings & geographic landmarks",
    tileUrlTemplate = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
  ),
  SATELLITE(
    id = "satellite",
    label = "Satellite Imagery",
    subtitle = "High-resolution aerial satellite photography",
    tileUrlTemplate = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
  ),
  TOPOGRAPHICAL(
    id = "topographical",
    label = "Topographical (Contours)",
    subtitle = "Terrain contours, elevation shading, mountain relief & peaks",
    tileUrlTemplate = "https://tile.opentopomap.org/{z}/{x}/{y}.png"
  ),
  HYBRID(
    id = "hybrid",
    label = "Hybrid Satellite",
    subtitle = "Satellite aerial imagery with topographical street overlay",
    tileUrlTemplate = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
  )
}

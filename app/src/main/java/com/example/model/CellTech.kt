package com.example.model

enum class CellTech(val displayName: String, val generation: String, val badgeColorHex: Long) {
  NR_5G("5G NR", "5G", 0xFF00E5FF),
  LTE_4G("4G LTE", "4G", 0xFF00E676),
  WCDMA_3G("3G UMTS", "3G", 0xFFFFB300),
  GSM_2G("2G GSM", "2G", 0xFFFF5252);

  companion object {
    fun fromNetworkType(networkType: String): CellTech {
      val lower = networkType.lowercase()
      return when {
        lower.contains("nr") || lower.contains("5g") -> NR_5G
        lower.contains("lte") || lower.contains("4g") -> LTE_4G
        lower.contains("wcdma") || lower.contains("umts") || lower.contains("hspa") -> WCDMA_3G
        else -> LTE_4G
      }
    }
  }
}

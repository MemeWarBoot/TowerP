package com.example.model

data class Carrier(
  val id: String,
  val name: String,
  val mcc: String,
  val mnc: String,
  val brandColorHex: Long,
  val commonBands: List<String>
) {
  val operatorCode: String get() = "$mcc$mnc"

  companion object {
    val T_MOBILE = Carrier(
      id = "tmobile",
      name = "T-Mobile US",
      mcc = "310",
      mnc = "260",
      brandColorHex = 0xFFEA0A8E,
      commonBands = listOf("n41 (2.5 GHz)", "n71 (600 MHz)", "B2 (1900)", "B66 (AWS)", "B12 (700)")
    )

    val VERIZON = Carrier(
      id = "verizon",
      name = "Verizon Wireless",
      mcc = "311",
      mnc = "480",
      brandColorHex = 0xFFCD040B,
      commonBands = listOf("n77 (C-Band)", "B13 (700)", "B2 (1900)", "B4 (AWS)", "n261 (mmWave)")
    )

    val ATT = Carrier(
      id = "att",
      name = "AT&T Mobility",
      mcc = "310",
      mnc = "410",
      brandColorHex = 0xFF00A8E0,
      commonBands = listOf("n77 (3.7 GHz)", "B12/17 (700)", "B2 (1900)", "B30 (WCS)", "B66 (AWS)")
    )

    val PRESETS = listOf(T_MOBILE, VERIZON, ATT)

    fun findOrCustom(mcc: String, mnc: String, name: String?): Carrier {
      val found = PRESETS.firstOrNull { it.mcc == mcc && it.mnc == mnc }
      if (found != null) return found

      val safeName = when {
        !name.isNullOrBlank() -> name
        mcc == "310" && (mnc == "260" || mnc == "240" || mnc == "490") -> "T-Mobile"
        (mcc == "311" || mcc == "310") && (mnc == "480" || mnc == "012") -> "Verizon"
        mcc == "310" && (mnc == "410" || mnc == "280" || mnc == "030") -> "AT&T"
        else -> if (mcc.isNotBlank() && mnc.isNotBlank()) "Network ($mcc-$mnc)" else "Cellular Provider"
      }

      val brandColor = when {
        safeName.contains("T-Mobile", ignoreCase = true) -> 0xFFEA0A8E
        safeName.contains("Verizon", ignoreCase = true) -> 0xFFCD040B
        safeName.contains("AT&T", ignoreCase = true) -> 0xFF00A8E0
        else -> 0xFF00E5FF
      }

      return Carrier(
        id = "custom_${mcc}_$mnc",
        name = safeName,
        mcc = if (mcc.isNotBlank()) mcc else "310",
        mnc = if (mnc.isNotBlank()) mnc else "260",
        brandColorHex = brandColor,
        commonBands = listOf("LTE B2/4/66", "5G Sub-6")
      )
    }
  }
}

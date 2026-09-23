package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = CyanNeon,
  onPrimary = Color(0xFF00363D),
  primaryContainer = Color(0xFF004F58),
  onPrimaryContainer = Color(0xFF88F3FF),
  secondary = BlueRadar,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFF1E3A5F),
  onSecondaryContainer = Color(0xFFD6E4FF),
  tertiary = ElectricGreen,
  onTertiary = Color(0xFF00391A),
  tertiaryContainer = Color(0xFF005328),
  onTertiaryContainer = Color(0xFF70FCA2),
  background = TechDarkBg,
  onBackground = TextPrimaryDark,
  surface = TechDarkSurface,
  onSurface = TextPrimaryDark,
  surfaceVariant = TechDarkSurfaceVariant,
  onSurfaceVariant = TextSecondaryDark,
  outline = TechDarkBorder,
  error = RedWeak,
  onError = Color.White
)

private val LightColorScheme = lightColorScheme(
  primary = Color(0xFF006877),
  onPrimary = Color.White,
  primaryContainer = Color(0xFFA1EFFF),
  onPrimaryContainer = Color(0xFF001F25),
  secondary = Color(0xFF005BAC),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFD4E3FF),
  onSecondaryContainer = Color(0xFF001C3B),
  tertiary = Color(0xFF006D37),
  onTertiary = Color.White,
  background = Color(0xFFF4F7FB),
  onBackground = Color(0xFF131D24),
  surface = Color(0xFFFFFFFF),
  onSurface = Color(0xFF131D24),
  surfaceVariant = Color(0xFFDFE9F2),
  onSurfaceVariant = Color(0xFF3F4E5A),
  outline = Color(0xFFB0BEC5)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Keep consistent cyber RF telecom theme
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else DarkColorScheme // RF radar maps look significantly superior and cohesive in dark theme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}

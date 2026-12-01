package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.AccentPreset
import com.example.data.local.ThemeMode

val MyStreamShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun MyStreamTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  accentPreset: AccentPreset = AccentPreset.CRIMSON,
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val accent = Color(accentPreset.hex)

  val colorScheme = if (useDark) {
    darkColorScheme(
      primary = accent,
      onPrimary = Color.White,
      primaryContainer = accent.copy(alpha = 0.22f),
      onPrimaryContainer = Color.White,
      secondary = Color(0xFF94A3B8),
      onSecondary = Color(0xFF0A0B0F),
      background = DarkBackground,
      onBackground = DarkOnBackground,
      surface = DarkSurface,
      onSurface = DarkOnBackground,
      surfaceVariant = DarkSurfaceVariant,
      onSurfaceVariant = DarkOnSurfaceVariant,
      surfaceContainerHigh = DarkSurfaceContainerHigh,
      outline = DarkOutline,
      error = StatusError,
      onError = Color.White,
    )
  } else {
    lightColorScheme(
      primary = accent,
      onPrimary = Color.White,
      primaryContainer = accent.copy(alpha = 0.14f),
      onPrimaryContainer = accent,
      secondary = Color(0xFF475569),
      onSecondary = Color.White,
      background = LightBackground,
      onBackground = LightOnBackground,
      surface = LightSurface,
      onSurface = LightOnBackground,
      surfaceVariant = LightSurfaceVariant,
      onSurfaceVariant = LightOnSurfaceVariant,
      surfaceContainerHigh = LightSurfaceContainerHigh,
      outline = LightOutline,
      error = StatusError,
      onError = Color.White,
    )
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = MyStreamShapes,
    content = content,
  )
}

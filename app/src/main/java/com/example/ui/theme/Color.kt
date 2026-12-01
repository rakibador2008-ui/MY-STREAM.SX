package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Easily customizable spacing tokens adhering to the 8dp Material grid.
 */
object AppSpacing {
  val xxs = 4.dp
  val xs = 8.dp
  val sm = 12.dp
  val md = 16.dp
  val lg = 24.dp
  val xl = 32.dp
}

// Dark cinematic palette (default)
val DarkBackground = Color(0xFF0A0B0F)
val DarkSurface = Color(0xFF12141C)
val DarkSurfaceVariant = Color(0xFF1C202B)
val DarkSurfaceContainerHigh = Color(0xFF252A38)
val DarkOnBackground = Color(0xFFF4F6FA)
val DarkOnSurfaceVariant = Color(0xFFA6AEBF)
val DarkOutline = Color(0xFF33394A)

// Light palette
val LightBackground = Color(0xFFF7F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECEFF6)
val LightSurfaceContainerHigh = Color(0xFFE1E5F0)
val LightOnBackground = Color(0xFF11131A)
val LightOnSurfaceVariant = Color(0xFF545B6E)
val LightOutline = Color(0xFFCBD2E1)

// Semantic status colors
val StatusSuccess = Color(0xFF22C55E)
val StatusWarning = Color(0xFFF59E0B)
val StatusError = Color(0xFFEF4444)

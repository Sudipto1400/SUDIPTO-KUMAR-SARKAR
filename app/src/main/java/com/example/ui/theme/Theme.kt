package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK;

  companion object {
    fun fromKey(value: String?): ThemeMode =
      when (value) {
        "light" -> LIGHT
        "dark" -> DARK
        else -> SYSTEM
      }
  }

  fun toKey(): String =
    when (this) {
      SYSTEM -> "system"
      LIGHT -> "light"
      DARK -> "dark"
    }
}

private val JadeLightColorScheme =
  lightColorScheme(
    primary = JadeLightAccent,
    onPrimary = JadeLightAccentInk,
    primaryContainer = JadeLightPrimaryContainer,
    onPrimaryContainer = JadeLightOnPrimaryContainer,
    secondary = JadeLightMuted,
    onSecondary = Color.White,
    secondaryContainer = JadeLightSurfaceVariant,
    onSecondaryContainer = JadeLightInk,
    tertiary = JadeLightStar,
    onTertiary = Color.White,
    background = JadeLightBg,
    onBackground = JadeLightInk,
    surface = JadeLightSurface,
    onSurface = JadeLightInk,
    surfaceVariant = JadeLightSurfaceVariant,
    onSurfaceVariant = JadeLightMuted,
    surfaceContainerLowest = JadeLightSurface,
    surfaceContainerLow = JadeLightSurface,
    surfaceContainer = JadeLightSurfaceVariant,
    surfaceContainerHigh = JadeLightSurfaceContainerHigh,
    surfaceContainerHighest = JadeLightSurfaceContainerHigh,
    outline = JadeLightOutline,
    outlineVariant = JadeLightOutline,
    error = JadeLightDanger,
    onError = Color.White,
  )

private val JadeDarkColorScheme =
  darkColorScheme(
    primary = JadeDarkAccent,
    onPrimary = JadeDarkAccentInk,
    primaryContainer = JadeDarkPrimaryContainer,
    onPrimaryContainer = JadeDarkOnPrimaryContainer,
    secondary = JadeDarkMuted,
    onSecondary = JadeDarkBg,
    secondaryContainer = JadeDarkSurfaceVariant,
    onSecondaryContainer = JadeDarkInk,
    tertiary = JadeDarkStar,
    onTertiary = JadeDarkBg,
    background = JadeDarkBg,
    onBackground = JadeDarkInk,
    surface = JadeDarkSurface,
    onSurface = JadeDarkInk,
    surfaceVariant = JadeDarkSurfaceVariant,
    onSurfaceVariant = JadeDarkMuted,
    surfaceContainerLowest = JadeDarkBg,
    surfaceContainerLow = JadeDarkSurface,
    surfaceContainer = JadeDarkSurfaceVariant,
    surfaceContainerHigh = JadeDarkSurfaceContainerHigh,
    surfaceContainerHighest = JadeDarkSurfaceContainerHigh,
    outline = JadeDarkOutline,
    outlineVariant = JadeDarkOutline,
    error = JadeDarkDanger,
    onError = JadeDarkBg,
  )

private val VaultShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun HtmlVaultTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val colorScheme = if (isDark) JadeDarkColorScheme else JadeLightColorScheme

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = VaultTypography,
    shapes = VaultShapes,
    content = content,
  )
}

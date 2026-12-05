package com.aistudio.hrhandbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

import com.aistudio.hrhandbook.data.ReaderThemeMode

@Immutable
data class ReaderThemePalette(
  val mode: ReaderThemeMode,
  val label: String,
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceVariant: Color,
  val onSurface: Color,
  val onSurfaceMuted: Color,
  val accent: Color,
  val accentContainer: Color,
  val onAccentContainer: Color,
  val divider: Color,
  val pillBackground: Color,
  val correctContainer: Color,
  val onCorrectContainer: Color,
  val wrongContainer: Color,
  val onWrongContainer: Color,
)

object ReaderThemeFilters {

  fun paletteFor(mode: ReaderThemeMode): ReaderThemePalette {
    return when (mode) {
      ReaderThemeMode.PAPER -> ReaderThemePalette(
        mode = mode,
        label = "Crisp Paper",
        isDark = false,
        background = Color(0xFFF8F9FA),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEEF1F5),
        onSurface = Color(0xFF14181F),
        onSurfaceMuted = Color(0xFF5A6475),
        accent = Color(0xFF1A56DB),
        accentContainer = Color(0xFFE0EAFF),
        onAccentContainer = Color(0xFF0B2B6B),
        divider = Color(0xFFDCE2EC),
        pillBackground = Color(0xEBFFFFFF),
        correctContainer = Color(0xFFD1FAE5),
        onCorrectContainer = Color(0xFF065F46),
        wrongContainer = Color(0xFFFEE2E2),
        onWrongContainer = Color(0xFF991B1B),
      )

      ReaderThemeMode.WARM_SEPIA -> ReaderThemePalette(
        mode = mode,
        label = "Warm Sepia",
        isDark = false,
        background = Color(0xFFF3E9D2),
        surface = Color(0xFFF8F0DD),
        surfaceVariant = Color(0xFFEADDC0),
        onSurface = Color(0xFF2D2216),
        onSurfaceMuted = Color(0xFF6B5842),
        accent = Color(0xFFB45309),
        accentContainer = Color(0xFFFDE6C4),
        onAccentContainer = Color(0xFF542504),
        divider = Color(0xFFDDCBA8),
        pillBackground = Color(0xEBF8F0DD),
        correctContainer = Color(0xFFD3F4DF),
        onCorrectContainer = Color(0xFF14532D),
        wrongContainer = Color(0xFFFADAD8),
        onWrongContainer = Color(0xFF881B1B),
      )

      ReaderThemeMode.SLATE_DARK -> ReaderThemePalette(
        mode = mode,
        label = "Slate Dark",
        isDark = true,
        background = Color(0xFF12161E),
        surface = Color(0xFF1A202C),
        surfaceVariant = Color(0xFF242C3A),
        onSurface = Color(0xFFE8EDF5),
        onSurfaceMuted = Color(0xFF9AA5B8),
        accent = Color(0xFF60A5FA),
        accentContainer = Color(0xFF1E3A5F),
        onAccentContainer = Color(0xFFDCEBFF),
        divider = Color(0xFF2D3748),
        pillBackground = Color(0xEB1A202C),
        correctContainer = Color(0xFF14532D),
        onCorrectContainer = Color(0xFFBBF7D0),
        wrongContainer = Color(0xFF7F1D1D),
        onWrongContainer = Color(0xFFFECACA),
      )

      ReaderThemeMode.AMOLED_BLACK -> ReaderThemePalette(
        mode = mode,
        label = "AMOLED Black",
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF080A0D),
        surfaceVariant = Color(0xFF12151B),
        onSurface = Color(0xFFF2F5F8),
        onSurfaceMuted = Color(0xFF8F9AA8),
        accent = Color(0xFF38BDF8),
        accentContainer = Color(0xFF0C2D42),
        onAccentContainer = Color(0xFFD4F1FF),
        divider = Color(0xFF1E242E),
        pillBackground = Color(0xEB080A0D),
        correctContainer = Color(0xFF14532D),
        onCorrectContainer = Color(0xFFBBF7D0),
        wrongContainer = Color(0xFF7F1D1D),
        onWrongContainer = Color(0xFFFECACA),
      )
    }
  }

  /**
   * Returns the 4x5 [ColorMatrix] values for the PDF page bitmap filter.
   * Because PdfRendererEngine fills every bitmap with Color.WHITE before rendering,
   * inversion matrices cleanly convert white paper to Slate Dark or #000000 AMOLED Black.
   */
  fun buildColorMatrixValues(mode: ReaderThemeMode): FloatArray {
    return when (mode) {
      ReaderThemeMode.PAPER -> floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
      )

      ReaderThemeMode.WARM_SEPIA -> floatArrayOf(
        0.96f, 0f, 0f, 0f, 6f,
        0f, 0.91f, 0f, 0f, 2f,
        0f, 0f, 0.78f, 0f, -4f,
        0f, 0f, 0f, 1f, 0f,
      )

      ReaderThemeMode.SLATE_DARK -> floatArrayOf(
        -0.88f, 0f, 0f, 0f, 242f,
        0f, -0.86f, 0f, 0f, 244f,
        0f, 0f, -0.82f, 0f, 248f,
        0f, 0f, 0f, 1f, 0f,
      )

      ReaderThemeMode.AMOLED_BLACK -> floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
      )
    }
  }

  fun colorFilterFor(mode: ReaderThemeMode): ColorFilter {
    return ColorFilter.colorMatrix(ColorMatrix(buildColorMatrixValues(mode)))
  }
}

@Composable
fun ReaderMaterialTheme(
  mode: ReaderThemeMode,
  content: @Composable () -> Unit,
) {
  val palette = ReaderThemeFilters.paletteFor(mode)
  val colorScheme = if (palette.isDark) {
    darkColorScheme(
      primary = palette.accent,
      primaryContainer = palette.accentContainer,
      onPrimaryContainer = palette.onAccentContainer,
      background = palette.background,
      surface = palette.surface,
      surfaceVariant = palette.surfaceVariant,
      onBackground = palette.onSurface,
      onSurface = palette.onSurface,
      onSurfaceVariant = palette.onSurfaceMuted,
      outline = palette.divider,
    )
  } else {
    lightColorScheme(
      primary = palette.accent,
      primaryContainer = palette.accentContainer,
      onPrimaryContainer = palette.onAccentContainer,
      background = palette.background,
      surface = palette.surface,
      surfaceVariant = palette.surfaceVariant,
      onBackground = palette.onSurface,
      onSurface = palette.onSurface,
      onSurfaceVariant = palette.onSurfaceMuted,
      outline = palette.divider,
    )
  }
  MaterialTheme(colorScheme = colorScheme, content = content)
}

@Composable
fun readerOutlinedTextFieldColors(palette: ReaderThemePalette): TextFieldColors {
  return OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.onSurface,
    unfocusedTextColor = palette.onSurface,
    cursorColor = palette.accent,
    focusedBorderColor = palette.accent,
    unfocusedBorderColor = palette.divider,
    focusedLabelColor = palette.accent,
    unfocusedLabelColor = palette.onSurfaceMuted,
    focusedPlaceholderColor = palette.onSurfaceMuted,
    unfocusedPlaceholderColor = palette.onSurfaceMuted,
    focusedContainerColor = palette.surface,
    unfocusedContainerColor = palette.surface,
  )
}

/**
 * Software Warm Dimmer overlay (0% to 45%) to reduce low-brightness AMOLED PWM strain
 * on the Curved-Edge AMOLED display without altering hardware backlight.
 */
@Composable
fun WarmDimmerOverlay(dimmerLevel: Float) {
  val clamped = dimmerLevel.coerceIn(0f, 0.45f)
  if (clamped > 0.005f) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFF1A0F04).copy(alpha = clamped)),
    )
  }
}

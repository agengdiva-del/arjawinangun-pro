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

private val LightColorScheme =
  lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SteelTeal,
    onSecondary = Color.White,
    secondaryContainer = SteelTealContainer,
    onSecondaryContainer = OnSteelTealContainer,
    tertiary = BlueprintNavy,
    onTertiary = Color.White,
    tertiaryContainer = SafetyAmberContainer,
    onTertiaryContainer = OnSafetyAmberContainer,
    background = WarmAlabaster,
    onBackground = SlateInk,
    surface = PureDraftWhite,
    onSurface = SlateInk,
    surfaceVariant = SandSurface,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = PureDraftWhite,
    surfaceContainer = SandSurface,
    surfaceContainerHigh = SandSurfaceHigh,
    outline = HairlineOutline,
    outlineVariant = HairlineOutline.copy(alpha = 0.6f),
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = HighVisOrange,
    onPrimary = Color(0xFF281002),
    primaryContainer = HighVisOrangeContainer,
    onPrimaryContainer = TerracottaContainer,
    secondary = TealBright,
    onSecondary = Color(0xFF04262A),
    secondaryContainer = TealDarkContainer,
    onSecondaryContainer = SteelTealContainer,
    tertiary = AmberBright,
    onTertiary = Color(0xFF2D1B00),
    tertiaryContainer = AsphaltContainer,
    onTertiaryContainer = SafetyAmberContainer,
    background = AsphaltDark,
    onBackground = OffWhiteInk,
    surface = AsphaltSurface,
    onSurface = OffWhiteInk,
    surfaceVariant = AsphaltSurfaceHigh,
    onSurfaceVariant = MutedSlateLight,
    surfaceContainerLow = AsphaltSurface,
    surfaceContainer = AsphaltSurfaceHigh,
    surfaceContainerHigh = AsphaltContainer,
    outline = AsphaltOutline,
    outlineVariant = AsphaltOutline.copy(alpha = 0.6f),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = AlertRedContainer,
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun ArjawinangunProTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = AppShapes,
    content = content,
  )
}

package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

private val SelahLightColorScheme = lightColorScheme(
    primary = SagePrimaryLight,
    onPrimary = OnSagePrimaryLight,
    primaryContainer = SagePrimaryContainerLight,
    onPrimaryContainer = OnSagePrimaryContainerLight,
    secondary = MossSecondaryLight,
    onSecondary = OnMossSecondaryLight,
    secondaryContainer = MossSecondaryContainerLight,
    onSecondaryContainer = OnMossSecondaryContainerLight,
    tertiary = ClayTertiaryLight,
    onTertiary = OnClayTertiaryLight,
    tertiaryContainer = ClayTertiaryContainerLight,
    onTertiaryContainer = OnClayTertiaryContainerLight,
    background = ParchmentBackgroundLight,
    onBackground = ParchmentOnBackgroundLight,
    surface = ParchmentSurfaceLight,
    onSurface = ParchmentOnSurfaceLight,
    surfaceVariant = ParchmentSurfaceVariantLight,
    onSurfaceVariant = ParchmentOnSurfaceVariantLight,
    outline = ParchmentOutlineLight,
    outlineVariant = ParchmentOutlineVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val SelahDarkColorScheme = darkColorScheme(
    primary = SagePrimaryDark,
    onPrimary = OnSagePrimaryDark,
    primaryContainer = SagePrimaryContainerDark,
    onPrimaryContainer = OnSagePrimaryContainerDark,
    secondary = MossSecondaryDark,
    onSecondary = OnMossSecondaryDark,
    secondaryContainer = MossSecondaryContainerDark,
    onSecondaryContainer = OnMossSecondaryContainerDark,
    tertiary = ClayTertiaryDark,
    onTertiary = OnClayTertiaryDark,
    tertiaryContainer = ClayTertiaryContainerDark,
    onTertiaryContainer = OnClayTertiaryContainerDark,
    background = CharcoalBackgroundDark,
    onBackground = CharcoalOnBackgroundDark,
    surface = CharcoalSurfaceDark,
    onSurface = CharcoalOnSurfaceDark,
    surfaceVariant = CharcoalSurfaceVariantDark,
    onSurfaceVariant = CharcoalOnSurfaceVariantDark,
    outline = CharcoalOutlineDark,
    outlineVariant = CharcoalOutlineVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

private val SelahShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SelahTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    amoledDark: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> SelahDarkColorScheme
        else -> SelahLightColorScheme
    }

    val colorScheme = if (darkTheme && amoledDark) {
        baseScheme.copy(
            background = androidx.compose.ui.graphics.Color.Black,
            surface = androidx.compose.ui.graphics.Color.Black,
            surfaceContainerLowest = androidx.compose.ui.graphics.Color.Black,
            surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF0E100E),
            surfaceContainer = androidx.compose.ui.graphics.Color(0xFF151815),
            surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF1D211D),
            surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF262A26),
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SelahTypography,
        shapes = SelahShapes,
        content = content,
    )
}

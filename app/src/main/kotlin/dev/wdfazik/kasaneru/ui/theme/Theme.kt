package dev.wdfazik.kasaneru.ui.theme

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.ReaderTheme
import dev.wdfazik.kasaneru.data.SepiaAccent

private val StandardMotionScheme = MotionScheme.standard()
private val ExpressiveMotionScheme = MotionScheme.expressive()

val LocalTitleEchoColor = staticCompositionLocalOf { Color(0xFFF27086) }

@Composable
fun resolveSystemColorScheme(route: IfRoute = IfRoute.GREED): ColorScheme {
  val systemDark = isSystemInDarkTheme()
  val context = LocalContext.current
  return remember(systemDark, route, context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
      staticColorSchemeFor(if (systemDark) ReaderTheme.NIGHT else ReaderTheme.PAPER, route)
    }
  }
}

@Composable
fun KasaneruTheme(
  readerTheme: ReaderTheme = ReaderTheme.NIGHT,
  route: IfRoute = IfRoute.GREED,
  sepiaAccent: SepiaAccent = SepiaAccent.ROUTE,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()

  val isDark = when (readerTheme) {
    ReaderTheme.SYSTEM -> systemDark
    ReaderTheme.NIGHT, ReaderTheme.OLED -> true
    ReaderTheme.PAPER, ReaderTheme.SEPIA -> false
  }

  val targetScheme = when (readerTheme) {
    ReaderTheme.SYSTEM -> resolveSystemColorScheme(route)
    else -> staticColorSchemeFor(readerTheme, route, sepiaAccent)
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    DisposableEffect(isDark) {
      val activity = view.context as? ComponentActivity
      val barStyle = if (isDark) {
        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
      } else {
        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
      }
      activity?.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      onDispose {}
    }
  }

  val reducedMotion = rememberReducedMotion()
  val motionScheme = if (reducedMotion) StandardMotionScheme else ExpressiveMotionScheme
  val titleEchoColor = remember(readerTheme, route, sepiaAccent, targetScheme) {
    titleEchoColorFor(readerTheme, route, sepiaAccent, targetScheme)
  }

  CompositionLocalProvider(
    LocalReducedMotion provides reducedMotion,
    LocalTitleEchoColor provides titleEchoColor,
  ) {
    MaterialExpressiveTheme(
      colorScheme = targetScheme,
      motionScheme = motionScheme,
      typography = KasaneruTypography,
      shapes = KasaneruShapes,
      content = content,
    )
  }
}

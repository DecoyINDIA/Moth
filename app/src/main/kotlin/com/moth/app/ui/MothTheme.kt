package com.moth.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF42561F), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEAB4), onPrimaryContainer = Color(0xFF1C2B0A),
    secondary = Color(0xFF5F597A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E2F4), onSecondaryContainer = Color(0xFF29243B),
    tertiary = Color(0xFF615C4A), onTertiary = Color.White,
    background = Color(0xFFF7F5EE), onBackground = Color(0xFF20231D),
    surface = Color(0xFFF7F5EE), onSurface = Color(0xFF20231D),
    surfaceVariant = Color(0xFFECEDE3), onSurfaceVariant = Color(0xFF555A4D),
    surfaceContainer = Color(0xFFF0EEE6),
    surfaceContainerLow = Color(0xFFF3F1E9),
    surfaceContainerHigh = Color(0xFFE8E7DD),
    outline = Color(0xFF757A6B), outlineVariant = Color(0xFFCED1C2),
    error = Color(0xFFA23432), onError = Color.White,
    errorContainer = Color(0xFFF8DEDA), onErrorContainer = Color(0xFF5B1717),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFCADF98), onPrimary = Color(0xFF26350F),
    primaryContainer = Color(0xFF35451D), onPrimaryContainer = Color(0xFFDFEDBF),
    secondary = Color(0xFFCEC4E9), onSecondary = Color(0xFF302945),
    secondaryContainer = Color(0xFF454055), onSecondaryContainer = Color(0xFFEAE3F7),
    tertiary = Color(0xFFD0C7AD), onTertiary = Color(0xFF332F22),
    background = Color(0xFF191C17), onBackground = Color(0xFFEDEEE4),
    surface = Color(0xFF191C17), onSurface = Color(0xFFEDEEE4),
    surfaceVariant = Color(0xFF2B3025), onSurfaceVariant = Color(0xFFBFC5B5),
    surfaceContainer = Color(0xFF22261F),
    surfaceContainerLow = Color(0xFF1D211B),
    surfaceContainerHigh = Color(0xFF2C3127),
    outline = Color(0xFF929B85), outlineVariant = Color(0xFF444C3C),
    error = Color(0xFFFFB4AA), onError = Color(0xFF5D1A17),
    errorContainer = Color(0xFF71302B), onErrorContainer = Color(0xFFFFDAD4),
)

private val MothTypography = Typography(
    displayLarge = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 64.sp, lineHeight = 72.sp, letterSpacing = (-2).sp, fontFeatureSettings = "tnum"),
    displayMedium = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 48.sp, lineHeight = 56.sp, letterSpacing = (-1.5).sp, fontFeatureSettings = "tnum"),
    displaySmall = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 38.sp, lineHeight = 46.sp, letterSpacing = (-1).sp),
    headlineLarge = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)

@Composable
fun MothTheme(theme: MothTheme, content: @Composable () -> Unit) {
    val dark = when (theme) {
        MothTheme.SYSTEM -> isSystemInDarkTheme()
        MothTheme.DARK -> true
        MothTheme.LIGHT -> false
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = MothTypography, content = content)
}

/** Original geometric mark. Decorative wherever the Moth wordmark is already present. */
@Composable
fun MothMark(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val ink = MaterialTheme.colorScheme.onSurface
    val wing = MaterialTheme.colorScheme.primaryContainer
    Canvas(modifier.size(size).clearAndSetSemantics { }) {
        val w = this.size.width
        val h = this.size.height
        val left = Path().apply {
            moveTo(w * .47f, h * .41f)
            cubicTo(w * .35f, h * .15f, w * .13f, h * .12f, w * .10f, h * .25f)
            cubicTo(w * .08f, h * .40f, w * .20f, h * .53f, w * .34f, h * .54f)
            cubicTo(w * .18f, h * .58f, w * .20f, h * .79f, w * .35f, h * .80f)
            cubicTo(w * .44f, h * .73f, w * .47f, h * .60f, w * .47f, h * .41f)
            close()
        }
        val right = Path().apply {
            moveTo(w * .53f, h * .41f)
            cubicTo(w * .65f, h * .15f, w * .87f, h * .12f, w * .90f, h * .25f)
            cubicTo(w * .92f, h * .40f, w * .80f, h * .53f, w * .66f, h * .54f)
            cubicTo(w * .82f, h * .58f, w * .80f, h * .79f, w * .65f, h * .80f)
            cubicTo(w * .56f, h * .73f, w * .53f, h * .60f, w * .53f, h * .41f)
            close()
        }
        drawPath(left, wing)
        drawPath(right, wing)
        val line = Stroke(width = w * .028f, cap = StrokeCap.Round)
        drawPath(left, ink, style = line)
        drawPath(right, ink, style = line)
        drawLine(ink, Offset(w * .50f, h * .35f), Offset(w * .50f, h * .72f), w * .06f, StrokeCap.Round)
        drawLine(ink, Offset(w * .49f, h * .34f), Offset(w * .42f, h * .22f), w * .026f, StrokeCap.Round)
        drawLine(ink, Offset(w * .51f, h * .34f), Offset(w * .58f, h * .22f), w * .026f, StrokeCap.Round)
        drawLine(ink, Offset(w * .20f, h * .31f), Offset(w * .39f, h * .44f), w * .022f, StrokeCap.Round)
        drawLine(ink, Offset(w * .80f, h * .31f), Offset(w * .61f, h * .44f), w * .022f, StrokeCap.Round)
    }
}

internal enum class Glyph { TODAY, HISTORY, ACTIVITIES, SETTINGS, BACK, NEXT, PRIVACY, FEEDS, OVERLAY, CITY, VOICE, ACCESSIBILITY, HELP, ABOUT, CHECK, CLOSE, PLAY, PAUSE, STOP, EXPORT }

@Composable
internal fun MothGlyph(glyph: Glyph, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface) {
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl && glyph in setOf(Glyph.BACK, Glyph.NEXT)
    Canvas(modifier.size(24.dp).scale(scaleX = if (mirrored) -1f else 1f, scaleY = 1f).clearAndSetSemantics { }) {
        val s = size.width / 24f
        val stroke = 1.65f * s
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, p(x1, y1), p(x2, y2), stroke, StrokeCap.Round)
        fun circle(x: Float, y: Float, r: Float) = drawCircle(tint, r * s, p(x, y), style = Stroke(stroke))
        fun box(x: Float, y: Float, w: Float, h: Float, radius: Float = 2f) = drawRoundRect(tint, p(x, y), Size(w * s, h * s), CornerRadius(radius * s), style = Stroke(stroke))
        when (glyph) {
            Glyph.TODAY -> { circle(12f, 12f, 7.5f); line(12f, 1f, 12f, 2f); line(12f, 22f, 12f, 23f); line(1f, 12f, 2f, 12f); line(22f, 12f, 23f, 12f); line(12f, 8f, 12f, 12f); line(12f, 12f, 15f, 14f) }
            Glyph.HISTORY -> { circle(12f, 12f, 8f); line(12f, 7f, 12f, 12f); line(12f, 12f, 16f, 14f); line(3f, 4f, 3f, 8f); line(3f, 8f, 7f, 8f) }
            Glyph.ACTIVITIES -> { box(3f, 3f, 7f, 7f); box(14f, 3f, 7f, 7f); box(3f, 14f, 7f, 7f); circle(17.5f, 17.5f, 3.5f) }
            Glyph.SETTINGS -> { line(4f, 5f, 20f, 5f); line(4f, 12f, 20f, 12f); line(4f, 19f, 20f, 19f); drawCircle(tint, 2.5f * s, p(9f, 5f)); drawCircle(tint, 2.5f * s, p(15f, 12f)); drawCircle(tint, 2.5f * s, p(9f, 19f)) }
            Glyph.BACK -> { line(15f, 5f, 8f, 12f); line(8f, 12f, 15f, 19f) }
            Glyph.NEXT -> { line(9f, 5f, 16f, 12f); line(16f, 12f, 9f, 19f) }
            Glyph.PRIVACY -> { box(5f, 10f, 14f, 11f); drawArc(tint, 180f, 180f, false, p(8f, 3f), Size(8f * s, 12f * s), style = Stroke(stroke)); line(12f, 14f, 12f, 17f) }
            Glyph.FEEDS -> { box(5f, 2f, 14f, 20f, 3f); line(9f, 6f, 15f, 6f); line(9f, 10f, 15f, 10f); line(10f, 18f, 14f, 18f) }
            Glyph.OVERLAY -> { box(2f, 7f, 20f, 10f, 5f); circle(7f, 12f, 1f); line(11f, 12f, 17f, 12f) }
            Glyph.CITY -> { box(3f, 10f, 6f, 11f, 0f); box(9f, 3f, 7f, 18f, 0f); box(16f, 8f, 5f, 13f, 0f); line(12f, 7f, 13f, 7f); line(12f, 11f, 13f, 11f); line(12f, 15f, 13f, 15f) }
            Glyph.VOICE -> { box(3f, 4f, 18f, 13f, 4f); line(6f, 17f, 6f, 21f); line(6f, 21f, 11f, 17f); line(7f, 9f, 17f, 9f); line(7f, 13f, 13f, 13f) }
            Glyph.ACCESSIBILITY -> { circle(12f, 4f, 2f); line(4f, 9f, 20f, 9f); line(12f, 8f, 12f, 15f); line(12f, 15f, 7f, 22f); line(12f, 15f, 17f, 22f) }
            Glyph.HELP, Glyph.ABOUT -> { circle(12f, 12f, 9f); drawCircle(tint, s, p(12f, 7f)); line(12f, 11f, 12f, 17f) }
            Glyph.CHECK -> { line(4f, 12f, 9f, 17f); line(9f, 17f, 20f, 6f) }
            Glyph.CLOSE -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
            Glyph.PLAY -> { val path = Path().apply { moveTo(8f*s,4f*s); lineTo(20f*s,12f*s); lineTo(8f*s,20f*s); close() }; drawPath(path, tint, style = Stroke(stroke)) }
            Glyph.PAUSE -> { line(8f, 5f, 8f, 19f); line(16f, 5f, 16f, 19f) }
            Glyph.STOP -> box(5f, 5f, 14f, 14f)
            Glyph.EXPORT -> { box(4f, 12f, 16f, 9f); line(12f, 2f, 12f, 16f); line(7f, 7f, 12f, 2f); line(12f, 2f, 17f, 7f) }
        }
    }
}

package dz.hse.tasks.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

object HseColors {
    val Navy = Color(0xFF0F2942)
    val NavyDark = Color(0xFF091B2C)
    val NavySoft = Color(0xFF1D4367)
    val NavyTint = Color(0xFFE8EFF6)

    val Emerald = Color(0xFF059669)
    val EmeraldSoft = Color(0xFFD1FAE5)
    val Amber = Color(0xFFD97706)
    val AmberSoft = Color(0xFFFEF3C7)
    val Crimson = Color(0xFFDC2626)
    val CrimsonSoft = Color(0xFFFEE2E2)
    val Blue = Color(0xFF2563EB)
    val BlueSoft = Color(0xFFDBEAFE)

    val Background = Color(0xFFF3F6FA)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFF8FAFC)
    val Border = Color(0xFFE2E8F0)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF94A3B8)
}

private val HseLightColorScheme = lightColorScheme(
    primary = HseColors.Navy,
    onPrimary = Color.White,
    primaryContainer = HseColors.NavyTint,
    onPrimaryContainer = HseColors.NavyDark,
    secondary = HseColors.Emerald,
    onSecondary = Color.White,
    secondaryContainer = HseColors.EmeraldSoft,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = HseColors.Amber,
    onTertiary = Color.White,
    error = HseColors.Crimson,
    onError = Color.White,
    background = HseColors.Background,
    onBackground = HseColors.TextPrimary,
    surface = HseColors.Surface,
    onSurface = HseColors.TextPrimary,
    surfaceVariant = HseColors.SurfaceMuted,
    onSurfaceVariant = HseColors.TextSecondary,
    outline = HseColors.Border
)

private val HseTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun HseTasksTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = HseLightColorScheme,
            typography = HseTypography,
            content = content
        )
    }
}

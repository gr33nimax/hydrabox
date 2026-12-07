package io.hydrabox.ui.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ComponentLevel { EXPRESSIVE, STANDARD }

enum class MotionScheme { SPRING, DURATION }

data class UiCapabilities(
    val components: ComponentLevel,
    val motion: MotionScheme,
    val reducedMotion: Boolean = false,
)

data class UiMotion(
    val largeTransitionMillis: Int,
    val enterMillis: Int,
    val exitMillis: Int,
    val standardMillis: Int,
    val enterEasing: Easing,
    val exitEasing: Easing,
)

object UiTokens {
    val spacing: Dp = 8.dp
    val innerCorner: Dp = 6.dp
    val groupGap: Dp = 3.dp
    val rowRadius: Dp = 12.dp
    val sectionRadius: Dp = 16.dp
    val objectRadius: Dp = 20.dp
    val selectedRadius: Dp = 24.dp
    val heroRadius: Dp = 28.dp

    /**
     * Numbers that do not dance. A speed or a quota redrawn every second changes width with
     * every digit unless the figures are tabular, and a jittering line reads as motion the
     * screen did not intend.
     */
    fun figures(style: TextStyle): TextStyle = style.copy(fontFeatureSettings = "tnum")

    val radii: List<Dp> = listOf(0.dp, 4.dp, 8.dp, 12.dp, 16.dp, 20.dp, 24.dp, 28.dp, 32.dp)

    /** Small controls, rows, grouped sections, standalone objects, and hero surfaces. */
    val shapes =
        Shapes(
            extraSmall = RoundedCornerShape(radii[2]),
            small = RoundedCornerShape(rowRadius),
            medium = RoundedCornerShape(sectionRadius),
            large = RoundedCornerShape(objectRadius),
            extraLarge = RoundedCornerShape(heroRadius),
        )
}

private val HydraLightScheme =
    lightColorScheme(
        primary = Color(0xFF006B58),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFA8F2DE),
        onPrimaryContainer = Color(0xFF002019),
        secondary = Color(0xFF4A635C),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD2EBE3),
        onSecondaryContainer = Color(0xFF0B201B),
        tertiary = Color(0xFF9A6700),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDEA6),
        onTertiaryContainer = Color(0xFF321E00),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFF4F9F7),
        onBackground = Color(0xFF131D1B),
        surface = Color(0xFFF4F9F7),
        onSurface = Color(0xFF131D1B),
        surfaceVariant = Color(0xFFD9E4E0),
        onSurfaceVariant = Color(0xFF4B5B57),
        outline = Color(0xFF707E7A),
        outlineVariant = Color(0xFFBFC9C5),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFECF3F0),
        surfaceContainerHigh = Color(0xFFE3ECE9),
        surfaceContainerHighest = Color(0xFFD9E4E0),
    )

private val HydraDarkScheme =
    darkColorScheme(
        primary = Color(0xFF67DBBE),
        onPrimary = Color(0xFF00382C),
        primaryContainer = Color(0xFF0E5142),
        onPrimaryContainer = Color(0xFF9EF5DD),
        secondary = Color(0xFFB0CCC3),
        onSecondary = Color(0xFF1C352E),
        secondaryContainer = Color(0xFF213B35),
        onSecondaryContainer = Color(0xFFC5EAE0),
        tertiary = Color(0xFFF5C451),
        onTertiary = Color(0xFF452B00),
        tertiaryContainer = Color(0xFF633F00),
        onTertiaryContainer = Color(0xFFFFDEA6),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF4A1817),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF0E1413),
        onBackground = Color(0xFFE1ECE9),
        surface = Color(0xFF0E1413),
        onSurface = Color(0xFFE1ECE9),
        surfaceVariant = Color(0xFF3D4B47),
        onSurfaceVariant = Color(0xFF95A6A1),
        outline = Color(0xFF6F7E7A),
        outlineVariant = Color(0xFF3D4B47),
        surfaceContainerLowest = Color(0xFF090F0E),
        surfaceContainerLow = Color(0xFF161E1C),
        surfaceContainer = Color(0xFF1A2421),
        surfaceContainerHigh = Color(0xFF212D2A),
        surfaceContainerHighest = Color(0xFF2B3A36),
    )

private val HydraPhoneTypography =
    Typography(
        headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
        titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
        titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = TextStyle(fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Normal),
        labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
        labelMedium = TextStyle(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium),
        labelSmall = TextStyle(fontSize = 10.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium),
    )

private val StandardCapabilities = UiCapabilities(ComponentLevel.STANDARD, MotionScheme.DURATION)

val LocalUiCapabilities = staticCompositionLocalOf { StandardCapabilities }
val LocalUiMotion = staticCompositionLocalOf { durationMotion(false) }

@Composable
fun HydraTheme(
    dark: Boolean = isSystemInDarkTheme(),
    capabilities: UiCapabilities = uiCapabilities(),
    /**
     * Whether the scheme comes from the phone's own palette. When disabled or unavailable,
     * HydraBox uses its own cohesive teal/emerald M3 Expressive scheme.
     */
    platformColours: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme =
        platformColours.takeIf { it }?.let { platformColorScheme(dark) }
            ?: if (dark) HydraDarkScheme else HydraLightScheme
    val typography = if (LocalTvMode.current) Typography() else HydraPhoneTypography
    CompositionLocalProvider(
        LocalUiCapabilities provides capabilities,
        LocalUiMotion provides
            if (capabilities.motion ==
                MotionScheme.SPRING
            ) {
                springMotion(capabilities.reducedMotion)
            } else {
                durationMotion(capabilities.reducedMotion)
            },
    ) {
        // `MaterialExpressiveTheme` is internal in Compose Multiplatform 1.8.2, so the
        // expressive language is carried by our own tokens: shape scale, tonal surfaces,
        // typography roles and the spring motion above. Recorded in the substitution table.
        MaterialTheme(colorScheme = scheme, shapes = UiTokens.shapes, typography = typography, content = content)
    }
}

private fun springMotion(reduced: Boolean) =
    if (reduced) {
        durationMotion(true)
    } else {
        UiMotion(
            largeTransitionMillis = 500,
            enterMillis = 400,
            exitMillis = 200,
            standardMillis = 300,
            enterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
            exitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f),
        )
    }

private fun durationMotion(reduced: Boolean) =
    UiMotion(
        largeTransitionMillis = if (reduced) 0 else 500,
        enterMillis = if (reduced) 0 else 400,
        exitMillis = if (reduced) 0 else 200,
        standardMillis = if (reduced) 0 else 300,
        enterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
        exitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f),
    )

internal fun isReducedMotion(animationScale: Float) = animationScale == 0f

@Composable
expect fun uiCapabilities(): UiCapabilities

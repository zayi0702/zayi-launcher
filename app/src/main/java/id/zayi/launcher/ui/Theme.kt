package id.zayi.launcher.ui

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * E-ink tokens, 1.0.2 premium pass. Pure black on pure white.
 * Inverted swaps them. Sharp square corners match the 2x2 grid
 * icon mark. Serif display type for the clock and titles,
 * because this is a reading device. Sans for controls.
 * No shadows. No gradients. No ripple. No animation.
 * Press feedback is a full invert, in one frame.
 * One red dot only: an update waits, with an ink border so
 * the shape survives e-ink grey rendering.
 */
object Eink {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Red = Color(0xFFFF0000)

    /** Notes on white. 9.74:1. */
    val MutedOnWhite = Color(0xFF444444)

    /** Notes on black. 10.94:1. */
    val MutedOnBlack = Color(0xFFBBBBBB)

    /** Disabled on white. 5.33:1, readable but weaker. */
    val DisabledOnWhite = Color(0xFF6B6B6B)

    /** Disabled on black. 7.46:1. */
    val DisabledOnBlack = Color(0xFF9A9A9A)

    val Radius = 0.dp
    val Hairline = 1.dp
    val Border = 2.dp
    val FocusBorder = 4.dp
    val MinTarget = 56.dp
    val Gap = 12.dp
    val PagePadding = 24.dp
}

private fun einkStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    family: FontFamily = FontFamily.SansSerif,
    letterSpacing: Float = 0f,
) = TextStyle(
    fontFamily = family,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    letterSpacing = letterSpacing.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

private val einkTypography = Typography(
    // Clock. Serif, normal weight, large. Print, not a widget.
    displayLarge = einkStyle(80, 84, FontWeight.Normal, FontFamily.Serif),
    displayMedium = einkStyle(56, 60, FontWeight.Normal, FontFamily.Serif),
    displaySmall = einkStyle(40, 46, FontWeight.Bold, FontFamily.Serif),
    // Screen titles. Serif bold, one clear level.
    headlineLarge = einkStyle(34, 40, FontWeight.Bold, FontFamily.Serif),
    headlineMedium = einkStyle(30, 36, FontWeight.Bold, FontFamily.Serif),
    headlineSmall = einkStyle(24, 30, FontWeight.Bold, FontFamily.Serif),
    titleLarge = einkStyle(20, 26, FontWeight.Bold),
    titleMedium = einkStyle(18, 24, FontWeight.Bold),
    titleSmall = einkStyle(16, 22, FontWeight.Bold),
    bodyLarge = einkStyle(17, 25),
    bodyMedium = einkStyle(16, 24),
    bodySmall = einkStyle(14, 20),
    labelLarge = einkStyle(17, 22, FontWeight.Bold, letterSpacing = 0.2f),
    labelMedium = einkStyle(15, 20, FontWeight.Bold, letterSpacing = 0.2f),
    // Section labels: group name plus count, e.g. FAVORITES · 6.
    labelSmall = einkStyle(13, 18, FontWeight.Bold, letterSpacing = 1.8f),
)

@Composable
fun ZayiLauncherTheme(inverted: Boolean, content: @Composable () -> Unit) {
    val bg = if (inverted) Eink.Black else Eink.White
    val fg = if (inverted) Eink.White else Eink.Black
    val muted = if (inverted) Eink.MutedOnBlack else Eink.MutedOnWhite
    val base = if (inverted) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = fg, onPrimary = bg,
        primaryContainer = fg, onPrimaryContainer = bg,
        inversePrimary = fg,
        secondary = fg, onSecondary = bg,
        secondaryContainer = bg, onSecondaryContainer = fg,
        tertiary = fg, onTertiary = bg,
        tertiaryContainer = bg, onTertiaryContainer = fg,
        background = bg, onBackground = fg,
        surface = bg, onSurface = fg,
        surfaceVariant = bg, onSurfaceVariant = muted,
        surfaceTint = bg,
        inverseSurface = fg, inverseOnSurface = bg,
        error = fg, onError = bg,
        errorContainer = bg, onErrorContainer = fg,
        outline = fg, outlineVariant = muted, scrim = bg,
        surfaceBright = bg, surfaceDim = bg,
        surfaceContainer = bg, surfaceContainerHigh = bg,
        surfaceContainerHighest = bg, surfaceContainerLow = bg,
        surfaceContainerLowest = bg,
    )
    // No ripple. Press feedback is the invert each control draws.
    CompositionLocalProvider(LocalIndication provides NoIndication) {
        MaterialTheme(
            colorScheme = scheme,
            typography = einkTypography,
            shapes = Shapes(
                extraSmall = RoundedCornerShape(Eink.Radius),
                small = RoundedCornerShape(Eink.Radius),
                medium = RoundedCornerShape(Eink.Radius),
                large = RoundedCornerShape(Eink.Radius),
                extraLarge = RoundedCornerShape(Eink.Radius),
            ),
            content = content,
        )
    }
}

/** Indication that draws nothing. E-ink has no ripple. */
private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        NoIndicationNode()

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = System.identityHashCode(this)
}

private class NoIndicationNode : Modifier.Node(), DrawModifierNode {
    override fun ContentDrawScope.draw() {
        drawContent()
    }
}

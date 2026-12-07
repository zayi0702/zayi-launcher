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
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * E-ink tokens. Pure black on pure white. Inverted is pure
 * white on pure black. No shadows. No gradients. No ripple.
 * No animation. Borders show what can be tapped.
 * One red dot only: an update waits. The brief asks for it.
 */
object Eink {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Red = Color(0xFFFF0000)
    val Radius = 4.dp
    val Border = 2.dp
    val MinTarget = 56.dp
    val Gap = 12.dp
}

private fun einkStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

private val einkTypography = Typography(
    displayLarge = einkStyle(64, 72, FontWeight.Bold),
    displayMedium = einkStyle(48, 56, FontWeight.Bold),
    displaySmall = einkStyle(36, 44, FontWeight.Bold),
    headlineLarge = einkStyle(32, 40, FontWeight.Bold),
    headlineMedium = einkStyle(28, 36, FontWeight.Bold),
    headlineSmall = einkStyle(24, 32, FontWeight.Bold),
    titleLarge = einkStyle(22, 28, FontWeight.Bold),
    titleMedium = einkStyle(18, 24, FontWeight.Bold),
    titleSmall = einkStyle(16, 22, FontWeight.Bold),
    bodyLarge = einkStyle(18, 26),
    bodyMedium = einkStyle(16, 24),
    bodySmall = einkStyle(14, 20),
    labelLarge = einkStyle(18, 24, FontWeight.Bold),
    labelMedium = einkStyle(16, 22, FontWeight.Bold),
    labelSmall = einkStyle(14, 20, FontWeight.Bold),
)

@Composable
fun ZayiLauncherTheme(inverted: Boolean, content: @Composable () -> Unit) {
    val bg = if (inverted) Eink.Black else Eink.White
    val fg = if (inverted) Eink.White else Eink.Black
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
        surfaceVariant = bg, onSurfaceVariant = fg,
        surfaceTint = bg,
        inverseSurface = fg, inverseOnSurface = bg,
        error = fg, onError = bg,
        errorContainer = bg, onErrorContainer = fg,
        outline = fg, outlineVariant = fg, scrim = bg,
        surfaceBright = bg, surfaceDim = bg,
        surfaceContainer = bg, surfaceContainerHigh = bg,
        surfaceContainerHighest = bg, surfaceContainerLow = bg,
        surfaceContainerLowest = bg,
    )
    // No ripple. Press feedback is the next screen, in one update.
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

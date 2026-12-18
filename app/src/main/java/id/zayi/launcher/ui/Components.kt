package id.zayi.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zayi.launcher.data.AppEntry
import id.zayi.launcher.data.IconSize
import id.zayi.launcher.data.clampPage
import id.zayi.launcher.data.pageCount

/** Ink, paper, muted, and disabled colours for this screen. */
private data class InkColors(
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val disabled: Color,
)

@Composable
private fun inkColors(): InkColors {
    val bg = MaterialTheme.colorScheme.background
    val fg = MaterialTheme.colorScheme.onBackground
    val inverted = bg == Eink.Black
    return InkColors(
        bg = bg,
        fg = fg,
        muted = if (inverted) Eink.MutedOnBlack else Eink.MutedOnWhite,
        disabled = if (inverted) {
            Eink.DisabledOnBlack
        } else {
            Eink.DisabledOnWhite
        },
    )
}

/**
 * A bordered button. The border shows it can be tapped.
 * At least 56dp high. Sharp corners, like the icon mark.
 * [filled] is the one main action on a screen.
 * Pressed inverts in one frame. Focus grows the border to 4dp.
 * Disabled is grey with a 1dp border. Loading shows static
 * blocks beside the label. No spinner, no animation.
 */
@Composable
fun EinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    showRedDot: Boolean = false,
    minHeightDp: Int = 56,
) {
    val c = inkColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val active = enabled && !loading
    val invert = active && (filled xor pressed)
    val boxBg = if (invert) c.fg else c.bg
    val boxFg = when {
        !enabled -> c.disabled
        invert -> c.bg
        else -> c.fg
    }
    val borderColor = if (enabled) c.fg else c.disabled
    val borderWidth = when {
        !enabled -> Eink.Hairline
        focused -> Eink.FocusBorder
        else -> Eink.Border
    }
    Box(
        modifier = modifier
            .heightIn(min = minHeightDp.dp)
            .clip(RoundedCornerShape(Eink.Radius))
            .background(boxBg)
            .border(borderWidth, borderColor, RoundedCornerShape(Eink.Radius))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription =
                    if (loading) "$text, working" else text
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = boxFg,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (loading) {
                Spacer(Modifier.width(12.dp))
                LoadingBlocks(color = boxFg)
            }
            if (showRedDot) {
                Spacer(Modifier.width(10.dp))
                UpdateDot()
            }
        }
    }
}

/** Five static blocks, two filled. Work in progress, no motion. */
@Composable
fun LoadingBlocks(color: Color, filledCount: Int = 2) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(5) { index ->
            Box(
                Modifier.size(10.dp)
                    .background(if (index < filledCount) color else Color.Transparent)
                    .border(Eink.Hairline, color),
            )
        }
    }
}

/** Update signal. Ink border keeps the shape on e-ink. */
@Composable
fun UpdateDot() {
    Box(
        Modifier.size(14.dp).clip(CircleShape)
            .background(Eink.Red)
            .border(Eink.Border, MaterialTheme.colorScheme.onBackground, CircleShape),
    )
}

/** Group name with count, e.g. FAVORITES · 6. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = inkColors().muted,
        modifier = modifier,
    )
}

/** Hairline rule. [thick] is the 3dp rule under a header. */
@Composable
fun Rule(thick: Boolean = false, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth()
            .height(if (thick) 3.dp else Eink.Hairline)
            .background(MaterialTheme.colorScheme.onBackground),
    )
}

/**
 * Screen title with a Back button and a thick rule under.
 * Title is serif. Back is a full 56dp button.
 */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
        ) {
            if (onBack != null) {
                EinkButton(text = "‹ Back", onClick = onBack)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Rule(thick = true)
    }
}

/**
 * App icon in black and white, inside a fixed bordered tile.
 * The tile gives every app the same frame, so the grid keeps
 * one rhythm. Inverted screens invert the icon too.
 * No icon from Android means the first letter in the tile.
 * [pressed] flips tile, border, and icon together.
 */
@Composable
fun AppIconTile(
    app: AppEntry,
    icon: ImageBitmap?,
    iconDp: Int,
    inverted: Boolean,
    pressed: Boolean = false,
) {
    val c = inkColors()
    val tileBg = if (pressed) c.fg else c.bg
    val tileFg = if (pressed) c.bg else c.fg
    val iconInverted = inverted xor pressed
    val filter = remember(iconInverted) {
        val matrix = ColorMatrix()
        matrix.setToSaturation(0f)
        if (iconInverted) {
            val invert = ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                ))
            matrix.timesAssign(invert)
        }
        ColorFilter.colorMatrix(matrix)
    }
    Box(
        Modifier.size((iconDp + 20).dp)
            .background(tileBg)
            .border(Eink.Border, tileFg),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                colorFilter = filter,
                modifier = Modifier.size(iconDp.dp),
            )
        } else {
            Text(
                text = app.label.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = tileFg,
            )
        }
    }
}

/** Fixed cell height for one icon size. Grid math uses this. */
fun appCellHeightDp(iconSize: IconSize): Int =
    iconSize.iconDp + 20 + 8 + 22 + 16

/**
 * One app in a grid: bordered icon tile, one-line name under.
 * Fixed height, so rows line up. Tap opens. Press and hold
 * shows options. Press inverts the whole cell in one frame.
 * Focus draws a 4dp border around the cell.
 */
@Composable
fun AppCell(
    app: AppEntry,
    icon: ImageBitmap?,
    iconSize: IconSize,
    inverted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = inkColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    Column(
        modifier = modifier
            .height(appCellHeightDp(iconSize).dp)
            .background(if (pressed) c.fg else c.bg)
            .border(
                if (focused) Eink.FocusBorder else 0.dp,
                if (focused) c.fg else Color.Transparent,
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics { contentDescription = app.label }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        AppIconTile(
            app = app,
            icon = icon,
            iconDp = iconSize.iconDp,
            inverted = inverted,
            pressed = pressed,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMedium
                .copy(fontSize = MaterialTheme.typography
                    .labelMedium.fontSize),
            color = if (pressed) c.bg else c.fg,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Page bar: Previous, "Page 2 of 5", Next. Paging only.
 * No swipe. No scroll. One press, one new page.
 * A dead direction is grey and clearly disabled.
 */
@Composable
fun PagerBar(
    page: Int,
    total: Int,
    perPage: Int,
    onPage: (Int) -> Unit,
) {
    val pages = pageCount(total, perPage)
    val safe = clampPage(page, total, perPage)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        EinkButton(
            text = "‹ Previous",
            onClick = { onPage(safe - 1) },
            enabled = safe > 0,
            modifier = Modifier.weight(1f),
            minHeightDp = 64,
        )
        Text(
            text = "Page ${safe + 1} of $pages",
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(96.dp),
        )
        EinkButton(
            text = "Next ›",
            onClick = { onPage(safe + 1) },
            enabled = safe < pages - 1,
            modifier = Modifier.weight(1f),
            minHeightDp = 64,
        )
    }
}

/**
 * A settings row with an On or Off box. Hairline under,
 * no outer box. Tap the row to change it. Press inverts.
 */
@Composable
fun ToggleRow(
    title: String,
    note: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = inkColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val rowBg = if (pressed) c.fg else c.bg
    val rowFg = if (pressed) c.bg else c.fg
    Column {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 72.dp)
                .background(rowBg)
                .border(
                    if (focused) Eink.FocusBorder else 0.dp,
                    if (focused) c.fg else Color.Transparent,
                )
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Switch,
                    onClick = { onCheckedChange(!checked) },
                )
                .semantics {
                    contentDescription =
                        "$title, ${if (checked) "on" else "off"}"
                }
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = rowFg,
                )
                if (note != null) {
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pressed) c.bg else c.muted,
                    )
                }
            }
            val boxFilled = checked xor pressed
            Box(
                Modifier.width(68.dp).heightIn(min = Eink.MinTarget)
                    .background(if (boxFilled) c.fg else c.bg)
                    .border(Eink.Border, rowFg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (checked) "On" else "Off",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (boxFilled) c.bg else c.fg,
                )
            }
        }
        Rule()
    }
}

/**
 * Joined choice control, for example Normal | Big.
 * One border, one divider. The chosen side is filled.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = inkColors()
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp)
            .border(Eink.Border, c.fg),
    ) {
        options.forEachIndexed { index, label ->
            if (index > 0) {
                Box(Modifier.width(Eink.Border).height(64.dp).background(c.fg))
            }
            val interaction = remember(label) { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val focused by interaction.collectIsFocusedAsState()
            val filled = (index == selectedIndex) xor pressed
            Box(
                Modifier.weight(1f).heightIn(min = 64.dp)
                    .background(if (filled) c.fg else c.bg)
                    .border(
                        if (focused) Eink.FocusBorder else 0.dp,
                        if (focused) c.fg else Color.Transparent,
                    )
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onSelect(index) },
                    )
                    .semantics {
                        contentDescription =
                            if (index == selectedIndex) {
                                "$label, chosen"
                            } else {
                                label
                            }
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (filled) c.bg else c.fg,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Empty or error state: bordered box, title, one note,
 * one action. Never loose lines on a blank screen.
 */
@Composable
fun StateBox(
    title: String,
    note: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = inkColors()
    Column(
        modifier.fillMaxWidth()
            .border(Eink.Border, c.fg)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            note,
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            EinkButton(
                text = actionText,
                onClick = onAction,
                filled = true,
                modifier = Modifier.fillMaxWidth(),
                minHeightDp = 64,
            )
        }
    }
}

/**
 * Static progress bar. Label left, percent right, bar under.
 * [fraction] null means checking: segmented track, no percent.
 * It moves only when new bytes land. No animation.
 */
@Composable
fun EinkProgress(label: String, fraction: Float?) {
    val c = inkColors()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            if (fraction != null) {
                Text(
                    "${(fraction.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        if (fraction == null) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(8) { index ->
                    Box(
                        Modifier.weight(1f).height(28.dp)
                            .background(if (index < 2) c.fg else c.bg)
                            .border(Eink.Border, c.fg),
                    )
                }
            }
        } else {
            Box(
                Modifier.fillMaxWidth().height(28.dp)
                    .border(Eink.Border, c.fg),
            ) {
                Box(
                    Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(28.dp)
                        .background(c.fg),
                )
            }
        }
    }
}

/** Plain note text. Muted, one idea per line. */
@Composable
fun NoteText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = inkColors().muted,
    )
}

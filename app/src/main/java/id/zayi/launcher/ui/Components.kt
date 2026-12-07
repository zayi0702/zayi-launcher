package id.zayi.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zayi.launcher.data.AppEntry
import id.zayi.launcher.data.IconSize
import id.zayi.launcher.data.clampPage
import id.zayi.launcher.data.pageCount

/**
 * A bordered button. The border shows it can be tapped.
 * At least 56dp high. Text only, no icon font, no emoji.
 * [filled] inverts it: the one main action on a screen.
 */
@Composable
fun EinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    showRedDot: Boolean = false,
) {
    val bg = MaterialTheme.colorScheme.background
    val fg = MaterialTheme.colorScheme.onBackground
    val boxBg = if (filled && enabled) fg else bg
    val boxFg = if (filled && enabled) bg else fg
    Box(
        modifier = modifier
            .heightIn(min = Eink.MinTarget)
            .clip(RoundedCornerShape(Eink.Radius))
            .background(boxBg)
            .border(Eink.Border, fg, RoundedCornerShape(Eink.Radius))
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = boxFg,
                textAlign = TextAlign.Center,
            )
            if (showRedDot) {
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(14.dp).clip(CircleShape)
                        .background(Eink.Red))
            }
        }
    }
}

/** Screen title with a Back button. Back is a full button. */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        if (onBack != null) {
            EinkButton(text = "Back", onClick = onBack)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * App icon in black and white. Inverted screens invert the
 * icon too, so it stays clear on black. No icon from Android
 * means a bordered square with the first letter.
 */
@Composable
fun AppIcon(
    app: AppEntry,
    icon: ImageBitmap?,
    sizeDp: Int,
    inverted: Boolean,
) {
    val filter = remember(inverted) {
        val matrix = ColorMatrix()
        matrix.setToSaturation(0f)
        if (inverted) {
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
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = app.label,
            colorFilter = filter,
            modifier = Modifier.size(sizeDp.dp),
        )
    } else {
        Box(
            Modifier.size(sizeDp.dp)
                .border(
                    Eink.Border,
                    MaterialTheme.colorScheme.onBackground,
                    RoundedCornerShape(Eink.Radius)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = app.label.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
    }
}

/**
 * One app in a grid: big icon, name under it.
 * Tap opens. Press and hold shows options.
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
    Column(
        modifier = modifier
            .heightIn(min = Eink.MinTarget)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(
            app = app,
            icon = icon,
            sizeDp = iconSize.iconDp,
            inverted = inverted,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Page bar: Previous, "2 / 5", Next. Paging only.
 * No swipe. No scroll. One press, one new page.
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
            text = "Previous",
            onClick = { onPage(safe - 1) },
            enabled = safe > 0,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${safe + 1} / $pages",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(72.dp),
        )
        EinkButton(
            text = "Next",
            onClick = { onPage(safe + 1) },
            enabled = safe < pages - 1,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A settings row with an On or Off box. Tap the row to change it. */
@Composable
fun ToggleRow(
    title: String,
    note: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    val fg = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(Eink.Radius))
            .border(Eink.Border, fg, RoundedCornerShape(Eink.Radius))
            .combinedClickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (note != null) {
                Text(note, style = MaterialTheme.typography.bodySmall)
            }
        }
        Box(
            Modifier.width(64.dp).heightIn(min = Eink.MinTarget)
                .clip(RoundedCornerShape(Eink.Radius))
                .background(if (checked) fg else bg)
                .border(Eink.Border, fg, RoundedCornerShape(Eink.Radius)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (checked) "On" else "Off",
                style = MaterialTheme.typography.labelLarge,
                color = if (checked) bg else fg,
            )
        }
    }
}

/** Plain note text. One idea per line. */
@Composable
fun NoteText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

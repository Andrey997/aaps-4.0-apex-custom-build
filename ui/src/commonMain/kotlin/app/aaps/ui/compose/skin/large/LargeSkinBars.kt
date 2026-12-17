package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aaps.core.ui.compose.StatusLevel
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.overview.statusLights.StatusItem
import app.aaps.ui.compose.quickLaunch.QuickLaunchAction
import app.aaps.ui.compose.quickLaunch.ResolvedQuickLaunchItem
import app.aaps.ui.compose.quickLaunch.resolveItemColor

/**
 * The buttons the user put in the quick launch toolbar, as icons in one card, as many as the user set. Each icon
 * has the colour of its action, as in the standard toolbar.
 * There are no names under the icons: the name is read out and shown in the "more" menu. What does not fit goes
 * into a "+N" button at the end.
 */
@Composable
internal fun LargeActionPanel(
    items: List<ResolvedQuickLaunchItem>,
    onActionClick: (QuickLaunchAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val palette = LocalLargeSkinPalette.current
    Surface(shape = RoundedCornerShape(18.dp), color = palette.card, modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.padding(4.dp)) {
            val fits = ((maxWidth + ACTION_GAP) / (ACTION_SIZE + ACTION_GAP)).toInt().coerceAtLeast(1)
            val shown = if (items.size <= fits) items else items.take(fits - 1)
            val rest = items.drop(shown.size)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ACTION_GAP, Alignment.CenterHorizontally)
            ) {
                shown.forEach { item ->
                    LargeActionButton(
                        label = item.label,
                        enabled = item.enabled,
                        background = Color.Transparent,
                        onClick = { onActionClick(item.action) }
                    ) {
                        Icon(
                            imageVector = largeSkinIconFor(item.action, item.icon),
                            contentDescription = null,
                            tint = resolveItemColor(item).copy(alpha = if (item.enabled) 1f else DISABLED_ALPHA),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (rest.isNotEmpty()) {
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        LargeActionButton(
                            label = stringResource(UiStrings.skin_more_actions),
                            enabled = true,
                            background = palette.field,
                            onClick = { menuOpen = true }
                        ) {
                            Text(
                                text = stringResource(UiStrings.skin_more_count, rest.size),
                                color = palette.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            // A window of its own: the skin's sizes are set again over the system font scale
                            LargeSkinTheme {
                                Column {
                                    LargeMoreItems(rest, onActionClick) { menuOpen = false }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LargeMoreItems(rest: List<ResolvedQuickLaunchItem>, onActionClick: (QuickLaunchAction) -> Unit, onClose: () -> Unit) {
    rest.forEach { item ->
        DropdownMenuItem(
            text = { Text(item.label, fontSize = 14.sp) },
            leadingIcon = {
                Icon(largeSkinIconFor(item.action, item.icon), contentDescription = null, tint = resolveItemColor(item))
            },
            enabled = item.enabled,
            onClick = {
                onClose()
                onActionClick(item.action)
            }
        )
    }
}

@Composable
private fun LargeActionButton(
    label: String,
    enabled: Boolean,
    background: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = ACTION_SIZE, height = 44.dp)
            .background(background, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
    ) {
        content()
    }
}

/**
 * The supplies (cannula, reservoir, sensor, pump battery) as separate cells in one low row: the supply's
 * icon in the colour of the worse of age and level (green, yellow, red) and the value, coloured too when
 * it needs attention. A tap on a cell opens the full status card with its buttons.
 */
@Composable
internal fun LargeSuppliesRow(
    items: List<StatusItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            LargeSupplyCell(item = item, onClick = onClick, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun LargeSupplyCell(item: StatusItem, onClick: () -> Unit, modifier: Modifier) {
    val palette = LocalLargeSkinPalette.current
    val showLevel = item.compactLevel && item.level != null
    val worst = when {
        item.ageStatus == StatusLevel.CRITICAL || (showLevel && item.levelStatus == StatusLevel.CRITICAL) -> StatusLevel.CRITICAL
        item.ageStatus == StatusLevel.WARNING || (showLevel && item.levelStatus == StatusLevel.WARNING)   -> StatusLevel.WARNING
        else                                                                                              -> StatusLevel.NORMAL
    }
    val iconTint = when (worst) {
        StatusLevel.CRITICAL -> palette.low
        StatusLevel.WARNING  -> palette.high
        else                 -> palette.inRange
    }
    val valueColor = when (worst) {
        StatusLevel.CRITICAL -> palette.low
        StatusLevel.WARNING  -> palette.highText
        else                 -> palette.text
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        // One line: the supply's own icon in the colour of its state (four names do not fit in a row), then the value
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 36.dp)
                .padding(horizontal = 6.dp)
                .semantics(mergeDescendants = true) {}
        ) {
            Icon(item.icon, contentDescription = item.label, tint = iconTint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (showLevel) item.level.orEmpty() else item.age,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private val ACTION_SIZE = 48.dp
private val ACTION_GAP = 4.dp
private const val DISABLED_ALPHA = 0.38f

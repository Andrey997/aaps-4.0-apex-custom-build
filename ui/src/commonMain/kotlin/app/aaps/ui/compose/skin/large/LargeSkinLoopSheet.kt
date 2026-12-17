package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aaps.core.data.model.GlucoseUnit
import app.aaps.core.interfaces.InterfacesStrings
import app.aaps.core.interfaces.overview.graph.BgRange
import app.aaps.core.interfaces.utils.DecimalFormatter
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.LocalDecimalFormatter
import app.aaps.core.ui.compose.LocalProfileUtil
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.skin.LoopDecision
import app.aaps.ui.compose.skin.SkinContext

/**
 * The loop decision at the picked reading. First a short line of one height: the time, the BG, the temp basal and
 * the SMB the loop asked for; a finger moving over the graph fills it again for each reading, and it stays after the
 * finger is lifted. A tap on it or its handle pulled up opens the whole decision, as in the design: the temp basal and
 * the SMB as two tiles, why in words, and on a tap the limits and the input numbers as a grid. It is not modal and
 * covers only the bottom bars, so the graph above stays free for the finger.
 */
@Composable
internal fun LoopDecisionSheet(
    context: SkinContext,
    selection: LargeChartSelection,
    modifier: Modifier = Modifier
) {
    val point = selection.reading ?: return
    var decision by remember { mutableStateOf<LoopDecision?>(null) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(point.timestamp) {
        loading = true
        decision = context.loopDecisionAt(point.timestamp)
        loading = false
    }
    var expanded by remember { mutableStateOf(false) }

    val palette = LocalLargeSkinPalette.current
    val dateUtil = LocalDateUtil.current
    val profileUtil = LocalProfileUtil.current
    val decimalFormatter = LocalDecimalFormatter.current
    val bgText = if (profileUtil.units == GlucoseUnit.MGDL) decimalFormatter.to0Decimal(point.value) else decimalFormatter.to1Decimal(point.value)
    val units = if (profileUtil.units == GlucoseUnit.MGDL) stringResource(CoreUiStrings.mgdl) else stringResource(CoreUiStrings.mmol)
    val bgColor = if (point.range == BgRange.HIGH) palette.highText else zoneColor(point.range, palette)
    // Short line of one height while the finger moves and after it is lifted; the whole decision on a tap on the
    // line or when its handle is pulled up, back to the line when the handle is pulled down
    var full by remember { mutableStateOf(false) }
    LaunchedEffect(selection.fingerDown) {
        if (selection.fingerDown) full = false
    }
    val pullLimit = with(LocalDensity.current) { PULL_DP.toPx() }
    val pull = Modifier.pointerInput(Unit) {
        var pulled = 0f
        detectVerticalDragGestures(
            onDragStart = { pulled = 0f },
            onDragEnd = {
                if (pulled < -pullLimit) full = true
                if (pulled > pullLimit) full = false
            }
        ) { change, amount ->
            pulled += amount
            change.consume()
        }
    }
    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = palette.card,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        if (!full) {
            Column(
                modifier = Modifier
                    .then(pull)
                    .clickable { full = true }
            ) {
                Handle()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .height(BRIEF_HEIGHT)
                        .padding(start = 18.dp, end = 6.dp)
                ) {
                    Text(dateUtil.timeString(point.timestamp), color = palette.textMuted, fontSize = 14.sp)
                    Text(bgText, color = bgColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = decision?.let { d -> stringResource(UiStrings.skin_loop_brief, d.briefTbr(decimalFormatter), decimalFormatter.to2Decimal(d.smb)) }.orEmpty(),
                        color = palette.text,
                        fontSize = 14.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { selection.reading = null }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(CoreUiStrings.close), tint = palette.textMuted)
                    }
                }
            }
            return@Surface
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .heightIn(max = SHEET_MAX_HEIGHT)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 6.dp, bottom = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(pull)
            ) {
                Handle()
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = bgText, color = bgColor, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Column(modifier = Modifier.weight(1f)) {
                    Text(units, color = palette.textMuted, fontSize = 12.sp, lineHeight = 15.sp)
                    Text(stringResource(UiStrings.skin_loop_title_at, dateUtil.timeString(point.timestamp)), color = palette.textMuted, fontSize = 12.sp, lineHeight = 15.sp)
                }
                IconButton(onClick = { selection.reading = null; expanded = false }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(CoreUiStrings.close), tint = palette.textMuted)
                }
            }
            val current = decision
            Column(modifier = Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    loading && current == null -> Unit
                    current == null            -> Text(stringResource(UiStrings.skin_loop_none), color = palette.textMuted, fontSize = 14.sp)
                    else                       -> LoopDecisionBody(current, expanded, onExpandedChange = { expanded = it })
                }
            }
        }
    }
}

/** The handle at the top of the sheet: pulled up it opens the whole decision, pulled down it closes it to the line. */
@Composable
private fun Handle() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 4.dp)
                .background(LocalLargeSkinPalette.current.tileBorder, RoundedCornerShape(2.dp))
        )
    }
}

@Composable
private fun LoopDecisionBody(decision: LoopDecision, expanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    val palette = LocalLargeSkinPalette.current
    val decimalFormatter = LocalDecimalFormatter.current
    val profileUtil = LocalProfileUtil.current
    // The temp basal and the SMB as two low tiles, like the tiles of the main screen
    Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
        val tbrValue = when {
            decision.tempRate != null    -> stringResource(CoreUiStrings.pump_base_basal_rate_dynamic, decimalFormatter.to2Decimal(decision.tempRate))
            decision.tempPercent != null -> stringResource(UiStrings.skin_loop_percent, decision.tempPercent)
            else                         -> stringResource(UiStrings.skin_loop_no_change)
        }
        val changed = decision.tempRate != null || decision.tempPercent != null
        LargeValueTile(
            label = stringResource(UiStrings.skin_tile_tbr),
            value = tbrValue,
            note = if (changed) stringResource(CoreUiStrings.format_mins, decision.tempDurationMinutes) else null,
            noteColor = palette.accent,
            onClick = null,
            modifier = Modifier.weight(1f)
        )
        LargeValueTile(
            label = stringResource(UiStrings.skin_loop_smb),
            value = stringResource(InterfacesStrings.format_insulin_units, decision.smb),
            valueColor = if (decision.smb > 0.0) palette.insulin else palette.text,
            onClick = null,
            modifier = Modifier.weight(1f)
        )
    }
    // Why, one item of the algorithm's text in each cell, two cells in a row; a long item takes the whole row
    val why = decision.why.whyItems()
    if (why.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Caption(stringResource(UiStrings.skin_loop_why))
            why.toRows().forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { WhyItem(it, Modifier.weight(1f)) }
                    if (row.size == 1 && row[0].length <= WHY_SHORT) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    val inputs = buildList {
        decision.iob?.let { add(stringResource(CoreUiStrings.iob) to decimalFormatter.to2Decimal(it)) }
        addAll(decision.reasonInputs)
        decision.deltaMgdl?.let { add(stringResource(UiStrings.skin_loop_delta) to profileUtil.fromMgdlToSignedStringInUnits(it)) }
        decision.sensitivityRatio?.let { add(stringResource(UiStrings.skin_loop_sensitivity) to stringResource(UiStrings.skin_loop_ratio, decimalFormatter.to2Decimal(it))) }
        decision.profileBasal?.let { add(stringResource(CoreUiStrings.basal) to decimalFormatter.to2Decimal(it)) }
    }
    if (inputs.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Caption(stringResource(UiStrings.skin_loop_inputs))
            inputs.chunked(INPUT_COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { (name, value) -> InputCell(name, value, Modifier.weight(1f)) }
                    repeat(INPUT_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    if (decision.constraints.isEmpty()) return
    // The limits stay folded: they are long and rarely needed
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpandedChange(!expanded) }
            .padding(vertical = 4.dp)
    ) {
        Text(stringResource(UiStrings.skin_loop_constraints), color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Icon(
            imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(18.dp)
        )
    }
    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            decision.constraints.forEach { Text(it, color = palette.text, fontSize = 13.sp, lineHeight = 18.sp) }
        }
    }
}

/** A grey name over a group, as the names of the tiles. */
@Composable
private fun Caption(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 9.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.Medium,
        color = LocalLargeSkinPalette.current.textMuted
    )
}

/** One item of why, with a thin bar at the left so the items read apart. */
@Composable
private fun WhyItem(text: String, modifier: Modifier) {
    val palette = LocalLargeSkinPalette.current
    Row(modifier = modifier.height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(palette.tileBorder, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(7.dp))
        Text(text, color = palette.text, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun InputCell(name: String, value: String, modifier: Modifier) {
    val palette = LocalLargeSkinPalette.current
    Column(
        modifier = modifier
            .background(palette.tile, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(name, color = palette.textMuted, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1)
        Text(value, color = palette.text, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * The algorithm writes why as one run of text: items split by a comma, a full stop or a semicolon and a space. Each
 * item is cut out on its own. A comma or a full stop inside a number has no space after it, so numbers stay whole.
 */
internal fun String.whyItems(): List<String> =
    split(WHY_SPLIT).map { it.trim().trimEnd('.', ',', ';').trim() }.filter { it.isNotEmpty() }

/** Short items go two in a row; a long one takes a row alone. */
internal fun List<String>.toRows(): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var open: String? = null
    forEach { item ->
        when {
            item.length > WHY_SHORT -> {
                open?.let { rows.add(listOf(it)) }
                open = null
                rows.add(listOf(item))
            }
            open == null            -> open = item
            else                    -> {
                rows.add(listOf(open!!, item))
                open = null
            }
        }
    }
    open?.let { rows.add(listOf(it)) }
    return rows
}

/** The temp basal in the short line: the rate or the percent, or a dash when the loop kept the basal. */
@Composable
private fun LoopDecision.briefTbr(decimalFormatter: DecimalFormatter): String = when {
    tempRate != null    -> decimalFormatter.to2Decimal(tempRate)
    tempPercent != null -> stringResource(UiStrings.skin_loop_percent, tempPercent)
    else                -> "–"
}

private const val INPUT_COLUMNS = 4
private const val WHY_SHORT = 24
private val WHY_SPLIT = Regex("""(?<=[.,;])\s+""")
private val BRIEF_HEIGHT = 52.dp
private val PULL_DP = 24.dp
private val SHEET_MAX_HEIGHT = 520.dp

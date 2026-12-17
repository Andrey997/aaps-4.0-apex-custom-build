package app.aaps.ui.compose.skin.large

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aaps.core.data.model.GlucoseUnit
import app.aaps.core.data.model.TrendArrow
import app.aaps.core.interfaces.overview.graph.BgInfoData
import app.aaps.core.interfaces.overview.graph.BgRange
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.LocalProfileUtil
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.components.bgSpokenDescription
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The BG dial: a ring with the three zones from the settings (low, in range, high) and a mark at the
 * value, the trend and delta, the big BG number in the colour of its zone and the units under it. The
 * zone of the value is bright, the other two are dim, so the colour tells the state before the number
 * is read.
 */
@Composable
internal fun LargeBgDial(
    bgInfo: BgInfoData?,
    lowMark: Double,
    highMark: Double,
    calcProgress: Int,
    timeAgoText: String,
    modifier: Modifier = Modifier,
    size: Dp = DIAL_SIZE
) {
    val palette = LocalLargeSkinPalette.current
    val units = if (LocalProfileUtil.current.units == GlucoseUnit.MGDL) stringResource(CoreUiStrings.mgdl) else stringResource(CoreUiStrings.mmol)
    val range = bgInfo?.bgRange
    val zoneColor = when (range) {
        BgRange.LOW      -> palette.low
        BgRange.HIGH     -> palette.high
        BgRange.IN_RANGE -> palette.inRange
        null             -> palette.textMuted
    }
    val zoneText = if (range == BgRange.HIGH) palette.highText else zoneColor
    // The ring runs from half the low mark to the high mark and a bit more than half of it again:
    // 2 to 16 for the usual 3.9 and 10 mmol/L, the same shares in mg/dL
    val scaleBottom = lowMark * SCALE_BOTTOM_SHARE
    val scaleTop = highMark * SCALE_TOP_SHARE
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .then(
                if (bgInfo != null) {
                    val spoken = bgSpokenDescription(
                        bgText = bgInfo.bgText,
                        range = bgInfo.bgRange,
                        trend = bgInfo.trendDescription,
                        deltaText = bgInfo.deltaText,
                        timeAgo = timeAgoText,
                        isOutdated = bgInfo.isOutdated
                    )
                    Modifier.clearAndSetSemantics { contentDescription = spoken }
                } else Modifier
            )
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidth = size.toPx() * RING_WIDTH_SHARE
            fun sweepOf(value: Double): Float =
                ((value.coerceIn(scaleBottom, scaleTop) - scaleBottom) / (scaleTop - scaleBottom) * RING_SWEEP).toFloat()
            val radius = (this.size.minDimension - strokeWidth) / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            // As the reservoir ring of the driver screen: a dark track, and the arc up to the value in its zone colour
            drawRingArc(RING_START, RING_SWEEP, palette.tileBorder, strokeWidth)
            if (bgInfo != null) drawRingArc(RING_START, sweepOf(bgInfo.bgValue), zoneColor, strokeWidth)
            if (calcProgress in 1..99) {
                val inset = strokeWidth * 1.8f
                drawArc(
                    color = palette.accent.copy(alpha = CALC_ALPHA),
                    startAngle = -90f,
                    sweepAngle = 360f * calcProgress / 100f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(this.size.width - 2 * inset, this.size.height - 2 * inset),
                    style = Stroke(width = strokeWidth / 4f)
                )
            }
            if (bgInfo != null) {
                val angle = (RING_START + sweepOf(bgInfo.bgValue)) * PI / 180.0
                val point = Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
                drawCircle(color = palette.card, radius = strokeWidth * 1.1f, center = point)
                drawCircle(color = palette.text, radius = strokeWidth * 0.75f, center = point)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val arrow = bgInfo?.trendArrow?.takeIf { it != TrendArrow.NONE && it.symbol != "X" }?.symbol
            val delta = listOfNotNull(arrow, bgInfo?.deltaText).joinToString(" ")
            if (delta.isNotEmpty()) {
                Text(text = delta, color = zoneText, fontSize = 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold)
            }
            val text = bgInfo?.bgText ?: "---"
            Text(
                text = text,
                color = palette.text,
                fontSize = if (text.length >= 4) 42.sp else 50.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-1).sp,
                textAlign = TextAlign.Center,
                textDecoration = if (bgInfo?.isOutdated == true) TextDecoration.LineThrough else null,
                lineHeight = 48.sp
            )
            Text(text = units, fontSize = 11.sp, lineHeight = 13.sp, color = palette.textMuted)
        }
        // How old the reading is, under the inner circle in the gap of the ring; "just now" in its first minute
        if (bgInfo != null && timeAgoText.isNotEmpty()) {
            val fresh = LocalDateUtil.current.now() - bgInfo.timestamp < JUST_NOW_MS
            Text(
                text = if (fresh) stringResource(UiStrings.skin_just_now) else timeAgoText,
                fontSize = 13.sp,
                lineHeight = 15.sp,
                color = palette.textSecondary,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private fun DrawScope.drawRingArc(start: Float, sweep: Float, color: Color, strokeWidth: Float) {
    if (sweep <= 0f) return
    val inset = strokeWidth / 2f
    drawArc(
        color = color,
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokeWidth, size.height - strokeWidth),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

/**
 * One tile of the top card. All tiles look the same: a grey name at the top and a large value on the right edge,
 * so the numbers on one side line up. No unit, to keep the tile low. Only what needs attention gets colour: the
 * [icon] of the running mode, a [note] like carbs still needed, a [marked] tile set by an active scene. A
 * [highlight] colour fills the tile softly and colours its border and name: a changed profile, a temp target.
 */
@Composable
internal fun LargeValueTile(
    label: String,
    value: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    valueColor: Color = LocalLargeSkinPalette.current.text,
    icon: ImageVector? = null,
    iconColor: Color = LocalLargeSkinPalette.current.text,
    note: String? = null,
    noteColor: Color = LocalLargeSkinPalette.current.low,
    marked: Boolean = false,
    highlight: Color? = null
) {
    val palette = LocalLargeSkinPalette.current
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = highlight?.copy(alpha = HIGHLIGHT_FILL_ALPHA)?.compositeOver(palette.tile) ?: palette.tile,
        modifier = modifier
            .fillMaxWidth()
            .height(TILE_HEIGHT)
            .border(1.dp, highlight?.copy(alpha = HIGHLIGHT_BORDER_ALPHA) ?: palette.tileBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 7.dp, vertical = 3.dp)
                .semantics(mergeDescendants = true) {}
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                // The note is measured first and keeps its whole width at the right; the name gets the rest
                Text(
                    text = label.uppercase(),
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Medium,
                    color = highlight?.copy(alpha = HIGHLIGHT_LABEL_ALPHA) ?: palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f)
                )
                if (marked) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(palette.accent, CircleShape)
                    )
                }
                if (note != null) {
                    Text(
                        text = note,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = noteColor,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = value.ifEmpty { "–" },
                    color = valueColor,
                    fontSize = if (value.length > LONG_VALUE_LENGTH) 14.sp else 19.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

internal val DIAL_SIZE: Dp = 132.dp
/** A reading younger than this is told as just now, not as 0 min ago. */
private const val JUST_NOW_MS = 60_000L
/** Three tiles and the gaps between them are as high as the dial. */
private val TILE_HEIGHT: Dp = 40.dp
internal val TILE_GAP: Dp = 5.dp

/** A highlighted tile: a soft fill of its colour, a stronger border and the name in it. */
private const val HIGHLIGHT_FILL_ALPHA = 0.15f
private const val HIGHLIGHT_BORDER_ALPHA = 0.6f
private const val HIGHLIGHT_LABEL_ALPHA = 0.8f

/** The ring is open at the bottom: it starts at the lower left and runs clockwise to the lower right. */
/** The calculation progress is a thin faint circle, so it does not look like a second ring. */
private const val CALC_ALPHA = 0.45f
private const val RING_START = 135f
private const val RING_SWEEP = 270f
private const val RING_WIDTH_SHARE = 12f / 166f
private const val SCALE_BOTTOM_SHARE = 0.5
private const val SCALE_TOP_SHARE = 1.6
private const val LONG_VALUE_LENGTH = 7

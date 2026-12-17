package app.aaps.ui.compose.skin

import androidx.compose.runtime.Immutable
import app.aaps.core.interfaces.aps.APSResult
import kotlin.math.abs

/**
 * What the loop decided at one time, split the way a person reads it: what it asked the pump for (a temp
 * basal, an SMB), why, which limits cut it, and the numbers it worked with.
 *
 * The algorithm writes its reason as "COB: 21, Dev: 5,6, ISF: 3,3, ...; Eventual BG 7,8 > 5,7, ...". The part
 * before the first ";" is its input, already formatted in the user's units: it goes to [reasonInputs] as name and
 * value pairs. The part after it is the decision in words: it goes to [why].
 */
@Immutable
data class LoopDecision(
    val timestamp: Long,
    /** The temp basal asked for, in U/h, or null when the loop asked for no change of the temp basal. */
    val tempRate: Double?,
    /** The same temp basal in percent, used instead of [tempRate] when the pump takes percents. */
    val tempPercent: Int?,
    val tempDurationMinutes: Int,
    val smb: Double,
    val why: String,
    val constraints: List<String>,
    val reasonInputs: List<Pair<String, String>>,
    val iob: Double?,
    /** The last change of BG in mg/dL, as the algorithm got it. */
    val deltaMgdl: Double?,
    val sensitivityRatio: Double?,
    val profileBasal: Double?
)

/** The stored loop result nearest to [timestamp]: the loop runs right after a reading, so it can be newer. */
internal fun List<APSResult>.nearestTo(timestamp: Long): APSResult? =
    minByOrNull { abs(it.date - timestamp) }

internal fun APSResult.toLoopDecision(): LoopDecision {
    val split = reason.indexOf(';')
    val inputPart = if (split >= 0) reason.substring(0, split) else ""
    val whyPart = if (split >= 0) reason.substring(split + 1) else reason
    return LoopDecision(
        timestamp = date,
        tempRate = rate.takeIf { isTempBasalRequested && !usePercent },
        tempPercent = percent.takeIf { isTempBasalRequested && usePercent },
        tempDurationMinutes = duration,
        smb = smb,
        why = whyPart.trim(),
        constraints = listOfNotNull(inputConstraints, rateConstraint, percentConstraint, smbConstraint)
            .flatMap { it.getReasons().lines() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct(),
        reasonInputs = parseReasonInputs(inputPart),
        iob = iob?.iob,
        deltaMgdl = glucoseStatus?.delta,
        sensitivityRatio = autosensResult?.ratio,
        profileBasal = oapsProfile?.current_basal
    )
}

/**
 * "COB: 21, Dev: 5,6, minPredBG 13,0" to (COB, 21), (Dev, 5,6), (minPredBG, 13,0). The values use a comma as the
 * decimal mark in some languages, so the items are split at ", " (a comma and a space) and not at every comma.
 */
internal fun parseReasonInputs(text: String): List<Pair<String, String>> =
    text.split(", ")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { item ->
            val colon = item.indexOf(':')
            val space = item.lastIndexOf(' ')
            when {
                colon > 0 -> item.substring(0, colon).trim() to item.substring(colon + 1).trim()
                space > 0 -> item.substring(0, space).trim() to item.substring(space + 1).trim()
                else      -> null
            }
        }
        .filter { (name, value) -> name.isNotEmpty() && value.isNotEmpty() }

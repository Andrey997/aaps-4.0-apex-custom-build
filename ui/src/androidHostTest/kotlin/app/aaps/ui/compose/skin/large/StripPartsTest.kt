package app.aaps.ui.compose.skin.large

import androidx.compose.ui.graphics.Color
import app.aaps.core.interfaces.overview.graph.DeviationDataPoint
import app.aaps.core.interfaces.overview.graph.DeviationType
import app.aaps.core.interfaces.overview.graph.ExtendedBolusGraphPoint
import app.aaps.core.interfaces.overview.graph.GraphDataPoint
import app.aaps.core.interfaces.overview.graph.SeriesType
import app.aaps.ui.compose.overview.graphs.SeriesColors
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class StripPartsTest {

    private val colors = StripColors(
        SeriesColors(
            iob = Color.Blue, absIob = Color.Blue, cob = Color.Yellow, bgi = Color.Cyan, deviations = Color.Cyan,
            sensitivity = Color.White, varSensitivity = Color.White, devSlope = Color.Yellow, heartRate = Color.Red,
            steps = Color.Green, activity = Color.Green
        ),
        extendedBolus = Color.Magenta
    )
    private val minute = 60_000L

    @Test
    fun `the sensitivity is drawn around 100 percent`() {
        val data = StripData(ratio = listOf(GraphDataPoint(0, -10.0), GraphDataPoint(minute, 20.0)))
        val parts = stripParts(SeriesType.SENSITIVITY, data, colors, 0, 10 * minute)
        assertThat(parts.single().points.map { it.second }).containsExactly(90.0, 120.0).inOrder()
    }

    @Test
    fun `the deviations get one column set per type, with zero where the type is another`() {
        val data = StripData(
            deviations = listOf(
                DeviationDataPoint(0, 2.0, DeviationType.POSITIVE),
                DeviationDataPoint(5 * minute, -1.0, DeviationType.NEGATIVE),
                DeviationDataPoint(10 * minute, 3.0, DeviationType.POSITIVE)
            )
        )
        val parts = stripParts(SeriesType.DEVIATIONS, data, colors, 0, 10 * minute)
        assertThat(parts).hasSize(2)
        assertThat(parts.all { it.style == StripStyle.COLUMNS }).isTrue()
        assertThat(parts.map { p -> p.points.map { it.second } }).containsExactly(listOf(2.0, 0.0, 3.0), listOf(0.0, -1.0, 0.0))
    }

    @Test
    fun `an extended bolus is cut to the range and drawn at its amount`() {
        val data = StripData(extended = listOf(ExtendedBolusGraphPoint(timestamp = 0, amount = 1.5, rate = 1.0, duration = 90 * minute, label = "")))
        val extended = stripParts(SeriesType.IOB, data, colors, 30 * minute, 60 * minute).single { it.style == StripStyle.EXTENDED }
        assertThat(extended.points).containsExactly(30 * minute to 1.5, 60 * minute to 1.5).inOrder()
        assertThat(extended.color).isEqualTo(Color.Magenta)
    }

    @Test
    fun `the columns come first on a side, and the axis counts only what the window shows`() {
        val data = StripData(
            iob = listOf(GraphDataPoint(0, 9.0), GraphDataPoint(40 * minute, 1.0), GraphDataPoint(50 * minute, 2.0)),
            deviations = listOf(DeviationDataPoint(45 * minute, 4.0, DeviationType.POSITIVE))
        )
        val side = StripSide.of(listOf(SeriesType.IOB, SeriesType.DEVIATIONS), data, colors, ChartWindow(start = 35 * minute, end = 60 * minute))
        assertThat(side.parts.first().style).isEqualTo(StripStyle.COLUMNS)
        // The 9 U at the start is out of the window: the axis goes to the 4 of the deviation, not to 9
        assertThat(side.range!!.max).isLessThan(9.0)
        assertThat(side.range!!.max).isAtLeast(4.0)
    }

    @Test
    fun `a graph keeps at most two series, the oldest goes`() {
        assertThat(withToggled(listOf(SeriesType.IOB, SeriesType.COB), SeriesType.BGI)).containsExactly(SeriesType.COB, SeriesType.BGI).inOrder()
        assertThat(withToggled(listOf(SeriesType.IOB, SeriesType.COB), SeriesType.IOB)).containsExactly(SeriesType.COB)
    }
}

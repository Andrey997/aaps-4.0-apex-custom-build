package app.aaps.ui.compose.skin.large

import app.aaps.core.interfaces.overview.graph.BasalGraphData
import app.aaps.core.interfaces.overview.graph.GraphDataPoint
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class BasalScaleTest {

    private val window = ChartWindow(start = 1_000, end = 2_000)

    @Test
    fun `the highest rate counts only while it is in the window`() {
        val actual = listOf(GraphDataPoint(0, 4.6), GraphDataPoint(900, 1.2), GraphDataPoint(1_500, 2.8))
        val basal = BasalGraphData(profileBasal = listOf(GraphDataPoint(0, 0.6)), actualBasal = actual, maxBasal = 4.6)
        assertThat(visibleBasalMax(basal, window, now = 1_800)).isEqualTo(2.8)
    }

    @Test
    fun `a rate that started before the window holds into it, a rate after now is not given`() {
        val steps = basalSteps(listOf(GraphDataPoint(500, 1.0), GraphDataPoint(1_900, 3.0)), window, until = 1_800)
        assertThat(steps).containsExactly(BasalStep(1_000, 1_800, 1.0))
    }

    @Test
    fun `the profile basal counts too`() {
        val basal = BasalGraphData(profileBasal = listOf(GraphDataPoint(0, 0.9)), actualBasal = listOf(GraphDataPoint(0, 0.0)), maxBasal = 1.0)
        assertThat(visibleBasalMax(basal, window, now = 1_800)).isEqualTo(0.9)
    }
}

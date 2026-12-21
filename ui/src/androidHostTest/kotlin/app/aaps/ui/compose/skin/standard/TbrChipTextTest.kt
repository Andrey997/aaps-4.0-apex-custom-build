package app.aaps.ui.compose.skin.standard

import app.aaps.core.interfaces.overview.graph.TbrState
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TbrChipTextTest {

    @Test
    fun `the percent is shown when the switch is off`() {
        assertThat(tbrChipText(inUnits = false, state = TbrState.HIGH, percentText = "140%", rateText = "1.20 U/h")).isEqualTo("140%")
    }

    @Test
    fun `the rate is shown while a temp basal runs and the switch is on`() {
        assertThat(tbrChipText(inUnits = true, state = TbrState.LOW, percentText = "50%", rateText = "0.40 U/h")).isEqualTo("0.40 U/h")
    }

    @Test
    fun `with no temp basal or no known rate the chip keeps the percent`() {
        assertThat(tbrChipText(inUnits = true, state = TbrState.NONE, percentText = "", rateText = "0.80 U/h")).isEmpty()
        assertThat(tbrChipText(inUnits = true, state = TbrState.HIGH, percentText = "140%", rateText = null)).isEqualTo("140%")
    }
}

package app.aaps.ui.compose.skin

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class LoopDecisionTest {

    @Test
    fun `reason input keeps decimal commas inside the values`() {
        val inputs = parseReasonInputs("COB: 21, Dev: 5,6, BGI: -0,4, ISF: 3,3, CR: 4, Target: 8,0, minPredBG 13,0, UAMpredBG 8,4")
        assertThat(inputs).containsExactly(
            "COB" to "21",
            "Dev" to "5,6",
            "BGI" to "-0,4",
            "ISF" to "3,3",
            "CR" to "4",
            "Target" to "8,0",
            "minPredBG" to "13,0",
            "UAMpredBG" to "8,4"
        ).inOrder()
    }

    @Test
    fun `reason input with decimal points`() {
        assertThat(parseReasonInputs("COB: 0, Dev: -1.2, minGuardBG 5.6"))
            .containsExactly("COB" to "0", "Dev" to "-1.2", "minGuardBG" to "5.6").inOrder()
    }

    @Test
    fun `empty input gives no cells`() {
        assertThat(parseReasonInputs("")).isEmpty()
        assertThat(parseReasonInputs("no numbers here")).containsExactly("no numbers" to "here")
    }
}

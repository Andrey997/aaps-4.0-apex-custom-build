package app.aaps.ui.compose.skin.large

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class LoopWhyTest {

    @Test
    fun `why is cut at a comma, a full stop and a semicolon but numbers stay whole`() {
        assertThat("Eventual BG 8.2 >= 5.7, insulinReq 0,71; setting 30m temp of 1.85U/h. minGuardBG 4.1 < 4.6, IOBpredBG 5,2".whyItems())
            .containsExactly("Eventual BG 8.2 >= 5.7", "insulinReq 0,71", "setting 30m temp of 1.85U/h", "minGuardBG 4.1 < 4.6", "IOBpredBG 5,2")
            .inOrder()
    }

    @Test
    fun `short items go two in a row and a long one alone`() {
        val long = "a very long item that does not fit in half"
        assertThat(listOf("a", "b", "c", long, "d").toRows())
            .containsExactly(listOf("a", "b"), listOf("c"), listOf(long), listOf("d"))
            .inOrder()
    }

    @Test
    fun `empty why gives no items`() {
        assertThat("".whyItems()).isEmpty()
    }
}

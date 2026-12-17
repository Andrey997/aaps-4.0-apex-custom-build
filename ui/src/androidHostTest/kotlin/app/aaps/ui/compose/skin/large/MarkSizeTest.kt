package app.aaps.ui.compose.skin.large

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class MarkSizeTest {

    private val insulin = listOf(0.5, 1.0, 2.0, 5.0)

    @Test
    fun `a dose gets one of five sizes, a step itself belongs to the size under it`() {
        val sizes = listOf(0.3, 0.5, 0.8, 1.0, 1.5, 2.0, 4.0, 5.0, 5.1, 12.0).map { markHalf(it, insulin) }
        assertThat(sizes).containsExactly(5f, 5f, 7f, 7f, 9f, 9f, 11f, 11f, 13f, 13f).inOrder()
    }

    @Test
    fun `carbs over the last step get the largest size`() {
        assertThat(markHalf(60.0, listOf(10.0, 20.0, 30.0, 40.0))).isEqualTo(13f)
    }
}

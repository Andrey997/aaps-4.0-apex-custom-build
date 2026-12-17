package app.aaps.ui.compose.skin.large

import app.aaps.core.data.model.RM
import app.aaps.core.interfaces.overview.graph.CalibrationGraphPoint
import app.aaps.core.interfaces.overview.graph.EpsGraphPoint
import app.aaps.core.interfaces.overview.graph.RunningModeSegment
import app.aaps.core.interfaces.overview.graph.TherapyEventGraphPoint
import app.aaps.core.interfaces.overview.graph.TherapyEventType
import app.aaps.core.interfaces.overview.graph.TreatmentGraphData
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class EventItemsTest {

    private val cannula = TherapyEventGraphPoint(10_000, TherapyEventType.GENERAL, "Cannula change", 0)
    private val exercise = TherapyEventGraphPoint(20_000, TherapyEventType.EXERCISE, "Exercise", 30_000)
    private val meter = TherapyEventGraphPoint(10_500, TherapyEventType.FINGER_STICK, "6.1 mmol/L", 0, glucoseUserUnits = 6.1)
    private val calibration = CalibrationGraphPoint(10_200, 5.9, isValid = true, label = "5.9 mmol/L")
    private val treatments = TreatmentGraphData(emptyList(), emptyList(), emptyList(), listOf(cannula, exercise, meter), listOf(calibration))
    private val profile = EpsGraphPoint(10_300, 120, 0, "Day", "120%")
    private val suspended = RunningModeSegment(RM.Mode.SUSPENDED_BY_USER, 5_000, 12_000)
    private val closed = RunningModeSegment(RM.Mode.CLOSED_LOOP, 12_000, 60_000)

    @Test
    fun `a tap on the belt finds the icon under the finger, the profile switch and the mode`() {
        val items = eventItemsAt(EventTap(10_100, 1_000, onBelt = true), treatments, listOf(profile), listOf(suspended, closed))
        assertThat(items).containsExactly(EventItem.Mode(suspended), EventItem.Event(cannula), EventItem.ProfileSwitch(profile)).inOrder()
    }

    @Test
    fun `an event with a duration is found all along its bar, closed loop is not listed`() {
        val items = eventItemsAt(EventTap(40_000, 1_000, onBelt = true), treatments, listOf(profile), listOf(suspended, closed))
        assertThat(items).containsExactly(EventItem.Event(exercise))
    }

    @Test
    fun `a tap on the BG graph finds only the measured values`() {
        val items = eventItemsAt(EventTap(10_300, 1_000, onBelt = false), treatments, listOf(profile), listOf(suspended))
        assertThat(items).containsExactly(EventItem.Measured(10_200, "5.9 mmol/L"), EventItem.Measured(10_500, "6.1 mmol/L")).inOrder()
    }
}

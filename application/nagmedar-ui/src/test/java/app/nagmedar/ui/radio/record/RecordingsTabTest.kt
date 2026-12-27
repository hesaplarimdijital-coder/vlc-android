package app.nagmedar.ui.radio.record

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.shell.LocalWidthClass
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** 1.6.0 (O12): the Recordings tab shows instead of explaining: one line for the empty tab and for the alarm permission, switches with no word beside them. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
class RecordingsTabTest {

    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Europe/Istanbul")
    private val now = ZonedDateTime.of(2026, 10, 14, 9, 20, 0, 0, zone).toInstant().toEpochMilli()
    private val environment = FakeEnvironment()
    private var allowed = 0

    private fun schedule(enabled: Boolean = true) =
        RecordingSchedule.of(RecordingSamples.sabah, LocalDate.of(2026, 10, 14), 7, 30, 90, Repeat.Weekdays, zone, now, id = 1, enabled = enabled)

    private fun show(schedules: List<RecordingSchedule> = emptyList()): FakeRecordingsData {
        val data = FakeRecordingsData(schedules = schedules)
        val controller = RecordingsController(
            data, FakeControl(), { RecordingSettings() }, environment, FakeTrackPlayer(), CoroutineScope(Dispatchers.Unconfined + SupervisorJob()), { now }, { zone }, Dispatchers.Unconfined,
        )
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                CompositionLocalProvider(LocalWidthClass provides WidthClass.Compact) {
                    RecordingsTab(controller, autoRefresh = false, zone = zone, onAllowExact = { allowed++ })
                }
            }
        }
        compose.waitForIdle()
        return data
    }

    @Test
    fun theEmptyTabSaysHowToBeginInOneSentence() {
        show()
        compose.onNodeWithText("Çalan radyonun menüsünden Kayda al'ı seçin.", substring = true).assertExists()
        compose.onNodeWithText("örnek hassasiyetinde", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Kayıt zamanla").assertExists()
    }

    @Test
    fun theAlarmPermissionIsOneLineWithItsButton() {
        environment.exact = false
        show(listOf(schedule()))
        compose.onNodeWithText("Kayıtlar geç başlayabilir").assertExists()
        // the line is as high as its button
        val line = compose.onNodeWithTag("recordings-exact").fetchSemanticsNode().size.height
        assertTrue("$line px", line <= with(compose.density) { 56.dp.roundToPx() })
        compose.onNode(hasText("İzin ver") and hasClickAction()).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, allowed)
    }

    @Test
    fun aScheduleThatIsOffNeedsNoPermission() {
        environment.exact = false
        show(listOf(schedule(enabled = false)))
        compose.onNodeWithTag("recordings-exact").assertDoesNotExist()
    }

    @Test
    fun aSchedulesSwitchHasNoWordBesideItAndTurnsItOff() {
        val data = show(listOf(schedule()))
        compose.onNodeWithText("Açık").assertDoesNotExist()
        compose.onNodeWithTag("schedule-switch-1").assertIsOn().assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("schedule-switch-1").assertIsOff()
        assertEquals(false, data.plans.value.single().enabled)
    }

    @Test
    fun aLengthIsNotSplitOverTwoLines() {
        show(listOf(schedule()))
        // the spaces inside a part do not break, the ones around "·" do
        compose.onNodeWithText("1\u00A0sa\u00A030\u00A0dk", substring = true, useUnmergedTree = true).assertExists()
        assertEquals("Hafta\u00A0içi · 07:30\u2060–\u206009:00 · 1\u00A0sa", RecordingText.joined(listOf("Hafta içi", "07:30–09:00", "1 sa")))
    }
}

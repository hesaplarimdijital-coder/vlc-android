package app.nagmedar.ui.widget

import app.nagmedar.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 1.6.0: the word under the widget's title: a station that still connects is not called paused. */
class WidgetWordTest {

    private val station = WidgetState("Gece Cazı", null, playing = false, hasMedia = true, coverPath = null)

    @Test
    fun aStationThatConnectsHasNoWord() {
        assertNull(station.copy(connecting = true).word())
        assertEquals(R.string.nag_widget_paused, station.word())
        assertEquals(R.string.nag_widget_playing, station.copy(playing = true).word())
        assertEquals(R.string.nag_widget_idle, station.copy(hasMedia = false).word())
    }
}

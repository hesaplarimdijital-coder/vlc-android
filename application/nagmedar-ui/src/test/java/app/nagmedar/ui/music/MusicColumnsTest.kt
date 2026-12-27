package app.nagmedar.ui.music

import androidx.compose.ui.unit.dp
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.music.MusicColumn.Album
import app.nagmedar.ui.music.MusicColumn.Artist
import app.nagmedar.ui.music.MusicColumn.Duration
import app.nagmedar.ui.music.MusicColumn.Format
import app.nagmedar.ui.music.MusicColumn.Number
import app.nagmedar.ui.music.MusicColumn.Title
import app.nagmedar.ui.music.MusicColumn.Year
import org.junit.Assert.assertEquals
import org.junit.Test

/** Desktop Kit 1.0: the column chooser's rules and each way in's own columns. */
class MusicColumnsTest {

    @Test
    fun aColumnShownAgainGoesBesideTheOneItFollows() {
        val columns = listOf(Title, Artist, Duration)
        assertEquals(listOf(Title, Artist, Album, Duration), MusicColumns.toggle(columns, Album))
        // moved columns keep their places; the new one follows its neighbour in the table's own order
        assertEquals(listOf(Duration, Title, Artist, Year), MusicColumns.toggle(listOf(Duration, Title, Artist), Year))
        assertEquals(listOf(Title, Duration), MusicColumns.toggle(columns, Artist))
        // the title always stays
        assertEquals(columns, MusicColumns.toggle(columns, Title))
    }

    @Test
    fun aColumnMovesWithinTheTable() {
        val columns = listOf(Title, Number, Format, Duration)
        assertEquals(listOf(Number, Title, Format, Duration), MusicColumns.move(columns, Number, -1))
        assertEquals(listOf(Title, Number, Duration, Format), MusicColumns.move(columns, Format, 1))
        assertEquals(columns, MusicColumns.move(columns, Title, -1))
        assertEquals(columns, MusicColumns.move(columns, Duration, 1))
        assertEquals(columns, MusicColumns.move(columns, Artist, 1))
    }

    @Test
    fun eachWayInKeepsItsOwnColumns() {
        val kept = mutableMapOf<MusicView, List<MusicColumn>>()
        val stored = mapOf(MusicView.Albums to listOf(Number, Title, Duration))
        val state = MusicBrowserState(
            view = MusicView.Tracks,
            keep = { view, columns -> kept[view] = columns },
            columnsOf = { view -> stored[view] ?: MusicColumn.DEFAULT },
        )
        state.move(Artist, -1)
        assertEquals(listOf(Artist, Title, Album, Year, Format, Duration, MusicColumn.Rating), state.columns)
        assertEquals(state.columns, kept[MusicView.Tracks])
        state.open(MusicView.Albums)
        assertEquals(listOf(Number, Title, Duration), state.columns)
        // 1.1.2 (the design's tablet page): an album's own columns are No, Ad, Süre, Çalınma, Biçim
        state.resetColumns()
        assertEquals(MusicColumn.ALBUM_DEFAULT, state.columns)
        assertEquals(MusicColumn.ALBUM_DEFAULT, kept[MusicView.Albums])
    }

    // 1.6.0 (O14): a tablet's table beside the panel

    private fun fit(columns: List<MusicColumn>, width: Int, scale: Float = 1f, keep: MusicColumn? = null) = MusicColumns.fitting(columns, width.dp, scale, keep)

    @Test
    fun aNarrowTableHidesTheLeastImportantFirst() {
        val all = MusicColumn.DEFAULT
        assertEquals(all, fit(all, 1000))
        // each once the name would get less than its 196 dp of what is shared (the album's share is larger than the artist's)
        assertEquals(listOf(Title, Artist, Album, Duration, MusicColumn.Rating), fit(all, 700))
        assertEquals(listOf(Title, Artist, Album, Duration), fit(all, 600))
        assertEquals(listOf(Title, Artist, Duration), fit(all, 480))
        assertEquals(listOf(Title, Artist, Duration), fit(all, 400))
        // the name and the artist stay, however narrow
        assertEquals(listOf(Title, Artist), fit(all, 200))
        // the user's order is kept
        assertEquals(listOf(Duration, Artist, Title), fit(listOf(Duration, Year, Artist, Format, Title), 400))
    }

    /** A playlist's line on a 360 dp phone, its handle and "⋯" taken off: the length stays, and goes with large text. */
    @Test
    fun aPhonesLineKeepsItsLength() {
        val line = listOf(Title, Duration)
        assertEquals(line, MusicColumns.fitting(line, 248.dp, name = MusicColumns.PHONE_NAME_LEAST))
        assertEquals(listOf(Title), MusicColumns.fitting(line, 248.dp, scale = 1.3f, name = MusicColumns.PHONE_NAME_LEAST))
    }

    @Test
    fun theColumnSortedByGoesLast() {
        assertEquals(listOf(Title, Artist, Year), fit(MusicColumn.DEFAULT, 400, keep = Year))
        assertEquals(listOf(Title, Artist), fit(MusicColumn.DEFAULT, 200, keep = Year))
    }

    @Test
    fun largeTextNeedsMoreRoom() {
        assertEquals(MusicColumn.ALBUM_DEFAULT, fit(MusicColumn.ALBUM_DEFAULT, 500))
        assertEquals(listOf(Number, Title, Duration), fit(MusicColumn.ALBUM_DEFAULT, 500, scale = 1.5f))
    }

    @Test
    fun theChooserSaysWhichHasNoRoomAndMovesPastIt() {
        val state = MusicBrowserState(view = MusicView.Tracks, columns = listOf(Title, Artist, Year, Duration))
        state.noRoom = listOf(Year)
        val labels = MusicColumn.entries.associateWith { it.key }
        val menu = columnMenu(state, labels, ColumnMenuWords("sola", "sağa", "sıfırla", "%1\$s (sığmıyor)"), clicked = Duration).filterIsInstance<MenuEntry.Item>()
        assertEquals(true, menu.first { it.label == "year (sığmıyor)" }.checked)
        assertEquals(1, menu.count { it.label == "duration" })
        menu.first { it.label == "sola" }.onClick()
        assertEquals(listOf(Title, Duration, Artist, Year), state.columns)
    }
}

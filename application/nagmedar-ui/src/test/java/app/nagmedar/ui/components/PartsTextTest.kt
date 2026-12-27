package app.nagmedar.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** 1.6.0: a line of parts breaks between two of them, without the dot; a path is shortened from its beginning. */
class PartsTextTest {

    /** A letter is one pixel wide. */
    private fun lines(width: Int, vararg parts: String) = partLines(parts.toList(), width) { it.length }

    @Test
    fun oneLineWhereItFits() {
        assertEquals(listOf("Hafta içi · 07:30–09:00 · 1 sa 30 dk"), lines(36, "Hafta içi", "07:30–09:00", "1 sa 30 dk"))
        assertEquals(emptyList<String>(), lines(36))
    }

    @Test
    fun noLineEndsOrBeginsWithTheDot() {
        assertEquals(listOf("Hafta içi · 07:30–09:00", "1 sa 30 dk"), lines(35, "Hafta içi", "07:30–09:00", "1 sa 30 dk"))
        assertEquals(listOf("Hafta içi", "07:30–09:00", "1 sa 30 dk"), lines(12, "Hafta içi", "07:30–09:00", "1 sa 30 dk"))
    }

    @Test
    fun aPartWiderThanTheLineHasItToItself() {
        assertEquals(listOf("Barış Manço ve Kurtalan Ekspres", "3:00 · 6 MB"), lines(14, "Barış Manço ve Kurtalan Ekspres", "3:00", "6 MB"))
    }

    @Test
    fun aPartWithDotsOfItsOwnIsTakenApartOnlyWhereItMustBe() {
        assertEquals(listOf("Sezen Aksu", "2:00 · 4 MB"), lines(17, "Sezen Aksu", "2:00 · 4 MB"))
        assertEquals(listOf("Radyo", "1:30:00", "129 MB"), lines(12, "Radyo", "1:30:00 · 129 MB"))
    }

    @Test
    fun aPathLosesItsFoldersNeverItsName() {
        val path = "Şebnem Ağaoğlu/Gece Yolcusu/07 Şafak.opus"
        fun within(room: Int) = shortPath(path) { it.length <= room }
        assertEquals(path, within(41))
        assertEquals("…/Gece Yolcusu/07 Şafak.opus", within(40))
        assertEquals("…/07 Şafak.opus", within(27))
        assertEquals("07 Şafak.opus", within(13))
        assertEquals("07 Şafak.opus", within(5))
        assertEquals("tek.opus", shortPath("tek.opus") { false })
    }
}

package app.nagmedar.ui.library

import android.app.Application
import android.content.Context
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NagmedarPreferences
import app.nagmedar.ui.onboarding.StorageSource
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Settings › Library's rows: the folders the music shows, how many, where each is, and its buttons.
 * 1.6.0: these rows were tested on the first run's Sources step, which no longer shows them.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w390dp-h844dp-hdpi")
class LibrarySourcesSectionTest {

    @get:Rule
    val compose = createComposeRule()

    private val device = StorageSource("/storage/emulated/0", "", removable = false, totalBytes = 0)
    private val drive = StorageSource("/storage/1A2B-3C4D", "SAMSUNG T7", removable = true, totalBytes = 2_000_000_000_000)

    private val sourceActions = SourceActions(
        suggestions = emptyList(),
        storages = listOf(device, drive),
        pick = {},
        add = { _, _ -> },
        toggleExclude = { _, _ -> },
        remove = { _, _ -> },
    )

    private fun render(scopes: () -> LibraryScopes) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                LibrarySourcesSection(scopes(), sourceActions, onRescan = {})
            }
        }
        compose.waitForIdle()
    }

    private fun count(text: String): Int = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().size

    @Test
    fun withoutFoldersTheMusicShowsAllOfTheLibrary() {
        render { LibraryScopes.Empty }
        assertEquals(1, count("Kütüphanenin tümü"))
        LibrarySection.entries.forEach { compose.onNodeWithTag("library-sources-add-${it.key}").assertExists() }
        // 1.6.0: one short line, nothing about the rescan
        compose.onNodeWithText("Müziğin göstereceği klasörler; alt klasörler dahil.").assertExists()
        compose.onNodeWithText("Müzik bir kez taranır", substring = true).assertDoesNotExist()
    }

    @Test
    fun aFolderChosenForASectionShowsInItsRow() {
        render {
            LibraryScopes.Empty
                .plus(LibrarySection.Music, SourceFolder("/storage/emulated/0/Music/Plaklar"))
                .plus(LibrarySection.Music, SourceFolder("/storage/1A2B-3C4D/Konserler"))
        }
        compose.onNodeWithText("Plaklar").assertExists()
        compose.onNodeWithText("Bu cihaz › Music › Plaklar").assertExists()
        compose.onNodeWithText("Konserler").assertExists()
        compose.onNodeWithText("SAMSUNG T7 › Konserler").assertExists()
        assertEquals(1, count("2 klasör"))
        assertEquals(0, count("Kütüphanenin tümü"))
    }

    @Test
    fun aFolderPickedLaterShowsInItsRowAtOnce() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = NagmedarPreferences(app.getSharedPreferences("library-sources-test", Context.MODE_PRIVATE))
        render { prefs.librarySources }
        compose.onNodeWithText("Plaklar").assertDoesNotExist()
        assertEquals(1, count("Kütüphanenin tümü"))

        // the picker's answer goes to the library's own store, which the rows follow
        compose.runOnUiThread {
            prefs.updateLibrarySources(prefs.librarySources.plus(LibrarySection.Music, SourceFolder("/storage/emulated/0/Music/Plaklar")))
        }
        compose.waitForIdle()
        compose.onNodeWithText("Plaklar").assertExists()
        assertEquals(0, count("Kütüphanenin tümü"))
        assertEquals(listOf(LibrarySection.Music), LibrarySection.entries.filter { prefs.librarySources.constrained(it) })
    }

    private fun SemanticsNode.label(): String =
        config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            ?: config.getOrNull(SemanticsProperties.Text)?.joinToString()
            ?: ""

    @Test
    fun theRowsKeepTheTargetsBigAndNamed() {
        render { LibraryScopes.Empty.plus(LibrarySection.Music, SourceFolder("/storage/emulated/0/Music/Plaklar")) }
        val density = compose.density
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        val small = nodes.filter { node -> with(density) { node.size.width.toDp() < 47.5.dp || node.size.height.toDp() < 47.5.dp } }
        assertTrue(small.joinToString("\n") { "'${it.label()}' ${it.size}" }, small.isEmpty())
        val unnamed = nodes.filter { it.label().isBlank() }
        assertTrue("${unnamed.size} unnamed", unnamed.isEmpty())
    }

    /** 1.6.0: the button says it, and no title says it again. */
    @Test
    fun theRescanIsNamedOnce() {
        render { LibraryScopes.Empty }
        assertEquals(1, count("Kütüphaneyi yeniden tara"))
        compose.onNodeWithTag("library-rescan").assertExists()
    }
}

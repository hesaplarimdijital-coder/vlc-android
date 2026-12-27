package app.nagmedar.ui.quality

import android.content.Context
import android.content.ContextWrapper
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 1.6.0 (the emulator walk's StrictMode): the library's checks ask the disk nothing on the main thread. */
@RunWith(AndroidJUnit4::class)
class LibraryChecksTest {

    /** The app's context, telling on which threads its files' folder was asked for: whether each was the main one. */
    private class Watched(base: Context) : ContextWrapper(base) {
        val onMain = CopyOnWriteArrayList<Boolean>()

        override fun getApplicationContext(): Context = this

        override fun getFilesDir(): File {
            onMain += Looper.myLooper() == Looper.getMainLooper()
            return super.getFilesDir()
        }
    }

    private val built = LibraryChecks::class.java.getDeclaredField("built").apply { isAccessible = true }
    private var before: Any? = null

    /** As when the app starts: the checks not made yet. */
    @Before
    fun fresh() {
        before = built.get(LibraryChecks)
        built.set(LibraryChecks, null)
    }

    @After
    fun back() = built.set(LibraryChecks, before)

    @Test
    fun theMusicPagesFilesAreHandedOverWithoutADiskReadOnTheMainThread() {
        val context = Watched(ApplicationProvider.getApplicationContext())
        assertEquals("the test hands them over from the main thread, as the page does", Looper.getMainLooper(), Looper.myLooper())
        runBlocking { LibraryChecks.submit(context, emptyList()) }
        assertTrue("the checks were made", built.get(LibraryChecks) != null)
        assertTrue("the folder was asked for", context.onMain.isNotEmpty())
        assertTrue("on the main thread: ${context.onMain}", context.onMain.none { it })
    }
}

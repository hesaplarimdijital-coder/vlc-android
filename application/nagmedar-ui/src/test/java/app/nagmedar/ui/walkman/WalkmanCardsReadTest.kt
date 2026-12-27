package app.nagmedar.ui.walkman

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.walkman.runtime.AppDispatchers
import app.nagmedar.walkman.runtime.Clock
import app.nagmedar.walkman.runtime.Logger
import app.nagmedar.walkman.storage.SafVolumeRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** 1.6.0: "Walkman'e aktar" opens without reading the disk on the main thread: the chosen cards are read on the I/O threads. */
@RunWith(AndroidJUnit4::class)
class WalkmanCardsReadTest {

    /** Notes the thread each preferences file is opened on. */
    private class Watched(base: Context) : ContextWrapper(base) {
        val openedOnMain = CopyOnWriteArrayList<Boolean>()
        val opened = CountDownLatch(1)

        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences {
            openedOnMain += Looper.myLooper() == Looper.getMainLooper()
            opened.countDown()
            return super.getSharedPreferences(name, mode)
        }
    }

    @Test
    fun theChosenCardsAreNotReadOnTheMainThread() {
        assertEquals("the test makes it as the page does", Looper.getMainLooper(), Looper.myLooper())
        val context = Watched(ApplicationProvider.getApplicationContext())
        val scope = CoroutineScope(SupervisorJob())
        try {
            SafVolumeRegistry(context, AppDispatchers.Default, Clock.System, Logger.None, scope)
            assertTrue("the cards are read", context.opened.await(10, TimeUnit.SECONDS))
            assertEquals(listOf(false), context.openedOnMain.distinct())
        } finally {
            scope.cancel()
        }
    }
}

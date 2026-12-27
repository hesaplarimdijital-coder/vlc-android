package app.nagmedar.ui

import android.content.Context
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 1.0.3, 1.6.0: the device's country, for Android Auto's lists and the radio's Keşfet. */
@RunWith(AndroidJUnit4::class)
class DeviceCountriesTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val phone get() = shadowOf(context.getSystemService(TelephonyManager::class.java))

    @Test @Config(qualifiers = "tr-rTR")
    fun theNetworksThenTheSimsThenTheLanguagesRegion() {
        phone.setNetworkCountryIso("")
        phone.setSimCountryIso("")
        assertEquals("TR", radioCountry(deviceCountries(context)))
        phone.setSimCountryIso("de")
        assertEquals("DE", radioCountry(deviceCountries(context)))
        phone.setNetworkCountryIso("fr")
        assertEquals("FR", radioCountry(deviceCountries(context)))
    }

    @Test
    fun whatIsNoCountrysCodeIsPassedOver() {
        assertEquals("TR", radioCountry(listOf(null, "", "419", " tr ")))
        assertNull(radioCountry(listOf(null, "", "419")))
    }
}

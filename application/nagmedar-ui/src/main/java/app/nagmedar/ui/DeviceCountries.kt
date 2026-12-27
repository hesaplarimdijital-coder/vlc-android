package app.nagmedar.ui

import android.content.Context
import android.telephony.TelephonyManager
import app.nagmedar.ui.audio.locale
import java.util.Locale

/**
 * The countries the device names, the likeliest first: its mobile network's, its SIM's, its language's region, the
 * default's. 1.0.3's, of Android Auto's lists; 1.6.0: the radio's Keşfet and the Podcasts page's ask it too.
 */
internal fun deviceCountries(context: Context): List<String?> {
    val phone = runCatching { context.getSystemService(TelephonyManager::class.java) }.getOrNull()
    return listOf(
        runCatching { phone?.networkCountryIso }.getOrNull(),
        runCatching { phone?.simCountryIso }.getOrNull(),
        context.resources.locale().country,
        Locale.getDefault().country,
    )
}

/** The device's country for the radio directory: the first of [countries] that is a country's code; null with none. */
internal fun radioCountry(countries: List<String?>): String? =
    countries.firstNotNullOfOrNull { code -> code?.trim()?.takeIf { it.length == 2 && it.all(Char::isLetter) }?.uppercase(Locale.ROOT) }

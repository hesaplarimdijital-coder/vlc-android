package app.nagmedar.ui.radio

import java.text.Collator
import java.util.IllformedLocaleException
import java.util.Locale

/** S-1105: names of the directory's countries, languages and bitrates as the screen words them. */
object RadioLabels {

    /** The codecs the filter offers. */
    val CODECS = listOf("MP3", "AAC", "AAC+", "OGG", "FLAC", "OPUS")

    /** The lowest bitrates the filter offers, in kbit/s. */
    val BITRATES = listOf(64, 96, 128, 192, 256, 320)

    /** A country in the language of the interface ("Türkiye"); the directory's own name when the code is not known. */
    fun country(code: String?, fallback: String?, locale: Locale): String {
        val named = code?.let {
            try {
                Locale.Builder().setRegion(it).build().getDisplayCountry(locale)
            } catch (e: IllformedLocaleException) {
                ""
            }
        }.orEmpty()
        return named.takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) } ?: fallback?.takeIf { it.isNotBlank() } ?: code.orEmpty()
    }

    /** The two-letter codes of languages by their English names in lower case ("turkish" to "tr"): the directory names languages in English. */
    private val codesByEnglishName: Map<String, String> by lazy {
        Locale.getISOLanguages().associateBy { Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH).lowercase(Locale.ROOT) }
    }

    /**
     * A language in the language of the interface ("Türkçe"), from its [code] or else from the
     * directory's English [name]; the name, capitalised, when neither is a language known.
     */
    fun language(name: String, code: String?, locale: Locale): String {
        val known = languageCode(name, code)
        val named = known?.let { Locale.forLanguageTag(it).getDisplayLanguage(locale) }.orEmpty()
        val shown = named.takeIf { it.isNotBlank() && !it.equals(known, ignoreCase = true) } ?: name
        return shown.replaceFirstChar { it.uppercase(locale) }
    }

    /**
     * 1.0.3: a language's ISO 639 code: its own [code] when it has one, else the one of its English [name] ("turkish":
     * "tr"); null when neither is a language known.
     */
    fun languageCode(name: String, code: String?): String? =
        code?.trim()?.takeIf { it.length in 2..3 }?.lowercase(Locale.ROOT) ?: codesByEnglishName[name.trim().lowercase(Locale.ROOT)]

    /**
     * One entry for each country. The directory lists a country under several names ("Turkey",
     * "The Republic Of Türkiye") and in several cases of its code ("tr", "TR"): entries of one ISO
     * 3166-1 code are one, with the station counts added and the name of the largest; one with
     * no code is grouped by its name, without case, accents or spaces at the ends.
     */
    fun mergeCountries(list: List<DirectoryCountry>): List<DirectoryCountry> {
        val groups = LinkedHashMap<String, MutableList<DirectoryCountry>>()
        list.forEach { entry ->
            val code = entry.code.trim().uppercase(Locale.ROOT)
            val key = code.ifEmpty { "name:" + normalisedName(entry.name) }
            groups.getOrPut(key) { mutableListOf() }.add(entry.copy(code = code))
        }
        return groups.values.map { group ->
            group.maxByOrNull { it.stations }!!.copy(stations = group.sumOf { it.stations })
        }
    }

    private fun normalisedName(name: String): String =
        java.text.Normalizer.normalize(name.trim(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)

    /** The countries in the interface's alphabet, each once, with its label. */
    fun countries(list: List<DirectoryCountry>, locale: Locale): List<Pair<DirectoryCountry, String>> {
        val collator = Collator.getInstance(locale)
        return mergeCountries(list).map { it to country(it.code, it.name, locale) }.sortedWith { a, b -> collator.compare(a.second, b.second) }
    }

    /** The languages in the interface's alphabet, each with its label. */
    fun languages(list: List<DirectoryLanguage>, locale: Locale): List<Pair<DirectoryLanguage, String>> {
        val collator = Collator.getInstance(locale)
        return list.map { it to language(it.name, it.code, locale) }.sortedWith { a, b -> collator.compare(a.second, b.second) }
    }

    /**
     * 1.6.0: a station's line under its name: "Türkiye · jazz", the country and one genre (before 1.6.0 the language, three
     * tags, the codec and the votes too, on three lines).
     */
    fun line(station: Station, locale: Locale): String = listOfNotNull(
        station.countryCode?.let { country(it, station.country, locale) } ?: station.country,
        genre(station, locale),
    ).filter { it.isNotBlank() }.joinToString(" · ")

    /** The first tag that says something the country does not: the directory's stations are often tagged "turkey" or "turkish" first. */
    private fun genre(station: Station, locale: Locale): String? {
        val said = listOfNotNull(
            station.countryCode, station.country, station.countryCode?.let { country(it, null, locale) },
            station.language, station.language?.let { language(it, null, locale) },
        ).mapTo(HashSet(), ::normalisedName)
        return station.tags.firstOrNull { normalisedName(it) !in said }
    }
}

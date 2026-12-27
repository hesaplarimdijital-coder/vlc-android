package app.nagmedar.ui.music

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.quality.LibraryChecks
import app.nagmedar.ui.quality.QualityCell
import app.nagmedar.ui.quality.formatOf
import app.nagmedar.ui.quality.qualityRank
import app.nagmedar.ui.quality.qualityText
import app.nagmedar.ui.audio.formatName
import app.nagmedar.ui.audio.kiloHertz
import app.nagmedar.ui.audio.locale
import app.nagmedar.ui.components.ColumnWidth
import app.nagmedar.ui.components.RatingStars
import app.nagmedar.ui.components.TableColumn
import app.nagmedar.ui.library.formatDuration
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.stats.TrackStats
import app.nagmedar.ui.theme.NagTheme
import java.text.Collator
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * S-1001: the columns the music table can show; [key] is how the settings keep the choice, and
 * [Title] is always there.
 */
enum class MusicColumn(val key: String, @StringRes val label: Int, val width: ColumnWidth, val alignEnd: Boolean = false, val mono: Boolean = false) {
    Title("title", R.string.nag_column_title, ColumnWidth.Weight(1.6f)),
    Artist("artist", R.string.nag_column_artist, ColumnWidth.Weight(1f)),
    /** 1.6.0: wider than an artist's: album names are longer, and were cut beside a title's empty room; the composers' too. */
    Album("album", R.string.nag_column_album, ColumnWidth.Weight(1.4f)),
    AlbumArtist("album_artist", R.string.nag_column_album_artist, ColumnWidth.Weight(1f)),
    Genre("genre", R.string.nag_column_genre, ColumnWidth.Weight(0.7f)),
    Composer("composer", R.string.nag_column_composer, ColumnWidth.Weight(1.2f)),
    Year("year", R.string.nag_column_year, ColumnWidth.Fixed(64.dp), alignEnd = true, mono = true),
    Number("number", R.string.nag_column_track_number, ColumnWidth.Fixed(48.dp), alignEnd = true, mono = true),
    Duration("duration", R.string.nag_column_duration, ColumnWidth.Fixed(68.dp), alignEnd = true, mono = true),
    /** S-808: the stars, set with a click. */
    Rating("rating", R.string.nag_column_rating, ColumnWidth.Fixed(108.dp)),
    Format("format", R.string.nag_column_format, ColumnWidth.Fixed(108.dp), mono = true),
    Depth("depth", R.string.nag_column_depth, ColumnWidth.Fixed(72.dp), alignEnd = true, mono = true),
    Rate("rate", R.string.nag_column_rate, ColumnWidth.Fixed(88.dp), alignEnd = true, mono = true),
    Bitrate("bitrate", R.string.nag_column_bitrate, ColumnWidth.Fixed(96.dp), alignEnd = true, mono = true),
    /** 1.4.0: what the library's check found of a FLAC or WAV file's audio (Metamatik's): "Gerçek kayıpsız", "Sahte FLAC". */
    Quality("quality", R.string.nag_music_column_quality, ColumnWidth.Fixed(156.dp)),
    /** S-808: Nağmedar's own counts: a play once half the track (or four minutes) is heard. */
    Plays("plays", R.string.nag_column_plays, ColumnWidth.Fixed(72.dp), alignEnd = true, mono = true),
    Skips("skips", R.string.nag_column_skips, ColumnWidth.Fixed(72.dp), alignEnd = true, mono = true),
    LastPlayed("last_played", R.string.nag_column_last_played, ColumnWidth.Fixed(112.dp), alignEnd = true, mono = true),
    Added("added", R.string.nag_column_added, ColumnWidth.Fixed(104.dp), alignEnd = true, mono = true);

    companion object {
        /** What a new table shows. */
        val DEFAULT = listOf(Title, Artist, Album, Year, Format, Duration, Rating)

        /** 1.1.2 (the design's tablet page): what an album's tracks show until other columns are chosen: No, Ad, Süre, Çalınma, Biçim. */
        val ALBUM_DEFAULT = listOf(Number, Title, Duration, Plays, Format)

        /** 1.6.0: what an artist's tracks show under their albums' headings: No, Ad, Çalınma, Süre. */
        val ARTIST_DEFAULT = listOf(Number, Title, Plays, Duration)

        /** 1.6.0: [ARTIST_DEFAULT] without the headings (the most played, by name): the album in place of a number within it. */
        val ARTIST_FLAT_DEFAULT = listOf(Title, Album, Plays, Duration)

        /** The columns of [view] until the user chose some. */
        fun defaultFor(view: MusicView): List<MusicColumn> = when (view) {
            MusicView.Albums -> ALBUM_DEFAULT
            MusicView.Artists -> ARTIST_DEFAULT
            else -> DEFAULT
        }

        /**
         * The columns kept in the settings, in the order kept (Desktop Kit 1.0: the user moves them), Title among
         * them (first when it was missing); the default for nothing kept.
         */
        fun parse(text: String?): List<MusicColumn> {
            val chosen = text?.split(',')?.mapNotNull { key -> entries.firstOrNull { it.key == key.trim() } }?.distinct().orEmpty()
            return when {
                chosen.isEmpty() -> DEFAULT
                Title in chosen -> chosen
                else -> listOf(Title) + chosen
            }
        }

        fun format(columns: List<MusicColumn>): String = columns.joinToString(",") { it.key }
    }
}

/**
 * The column chooser's rules (Desktop Kit 1.0), free of Compose: the columns shown, in their order;
 * [MusicColumn.Title] always among them.
 */
object MusicColumns {

    /** [column] shown or hidden; shown again it goes back beside the column it follows in the table's own order. */
    fun toggle(columns: List<MusicColumn>, column: MusicColumn): List<MusicColumn> = when {
        column == MusicColumn.Title -> columns
        column in columns -> columns - column
        else -> {
            val before = MusicColumn.entries.subList(0, column.ordinal).lastOrNull { it in columns }
            val at = if (before == null) 0 else columns.indexOf(before) + 1
            columns.toMutableList().apply { add(at, column) }
        }
    }

    /** [column] moved [delta] places (negative: towards the start), kept within the table. */
    fun move(columns: List<MusicColumn>, column: MusicColumn, delta: Int): List<MusicColumn> {
        val from = columns.indexOf(column)
        if (from < 0) return columns
        val to = (from + delta).coerceIn(0, columns.lastIndex)
        if (to == from) return columns
        return columns.toMutableList().apply { add(to, removeAt(from)) }
    }

    /** Hidden first, the least important first, in a table too narrow for them all; the name and the artist never are. */
    private val HIDDEN_FIRST = listOf(
        MusicColumn.Skips, MusicColumn.LastPlayed, MusicColumn.Added, MusicColumn.Bitrate, MusicColumn.Rate, MusicColumn.Depth,
        MusicColumn.Quality, MusicColumn.AlbumArtist, MusicColumn.Composer, MusicColumn.Genre, MusicColumn.Year, MusicColumn.Format,
        MusicColumn.Rating, MusicColumn.Plays, MusicColumn.Album, MusicColumn.Number, MusicColumn.Duration,
    )

    /**
     * 1.6.0 (O14, O18): of [columns] those that fit in [width] (the cells' room) with the name at least [name] wide, the
     * other names wide enough to be told apart; the least important ones go first, [keep] (the one the table is sorted by)
     * after all the others. The user's choice stays as it is: they come back with the room. [scale]: the text's size.
     */
    fun fitting(columns: List<MusicColumn>, width: Dp, scale: Float = 1f, keep: MusicColumn? = null, name: Dp = NAME_LEAST): List<MusicColumn> {
        val shown = columns.toMutableList()
        val going = HIDDEN_FIRST.filter { it in columns && it != keep } + listOfNotNull(keep.takeIf { it in HIDDEN_FIRST && it in columns })
        for (column in going) {
            if (shown.sumOf { it.least(scale, name).value.toDouble() } <= width.value && nameIn(shown, width, scale) >= name * scale.coerceAtLeast(1f)) break
            shown -= column
        }
        return shown
    }

    /** What the name's column gets of [width] beside the others of [shown]: its share of what the fixed ones leave. */
    internal fun nameIn(shown: List<MusicColumn>, width: Dp, scale: Float = 1f): Dp {
        var fixed = 0f
        var shares = 0f
        shown.forEach { column ->
            when (val w = column.scaled(scale)) {
                is ColumnWidth.Fixed -> fixed += w.width.value
                is ColumnWidth.Weight -> shares += w.weight
            }
        }
        val own = (MusicColumn.Title.width as ColumnWidth.Weight).weight
        return ((width.value - fixed) * own / shares).dp
    }

    /** The least a column has its values in. */
    private fun MusicColumn.least(scale: Float, name: Dp): Dp = when (val w = scaled(scale)) {
        is ColumnWidth.Fixed -> w.width
        is ColumnWidth.Weight -> (if (this == MusicColumn.Title) name else WORDS_LEAST * w.weight.coerceAtMost(1f)) * scale.coerceAtLeast(1f)
    }

    /** The width the name's column has at least before another column is hidden for it, and the other names' (at a share of 1). */
    private val NAME_LEAST = 196.dp
    private val WORDS_LEAST = 108.dp

    /** The name's on a phone, whose artist is under it. */
    internal val PHONE_NAME_LEAST = 150.dp
}

/** 1.6.0: the column's width with the text [scale] times as large: a number, a date or a format is read whole. */
internal fun MusicColumn.scaled(scale: Float): ColumnWidth {
    val fixed = width as? ColumnWidth.Fixed ?: return width
    // the stars and the check's sign do not grow with the text
    return if (scale <= 1f || this == MusicColumn.Rating) fixed else ColumnWidth.Fixed(fixed.width * scale)
}

/** 1.6.0 (Y13): from this text size a table's names have no room beside each other: the artist goes under the name. */
internal const val LARGE_TEXT = 1.3f

/** Whether the window's text is large ([LARGE_TEXT]): names then take two lines. */
@Composable
internal fun largeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT

/** 1.6.0 (Y13): a track's row in two lines, its artist under its name: on a phone, and wherever the text is large. */
@Composable
internal fun twoLineRows(): Boolean = largeText() || currentWidthClass() == WidthClass.Compact

/**
 * 1.6.0: [content] with those of [columns] that fit in its width ([MusicColumns.fitting]) with [rowRoom] taken off (a row's
 * handle and "⋯"); the artist, under the name in two-line rows, takes no room of its own.
 */
@Composable
internal fun FittedColumns(columns: List<MusicColumn>, modifier: Modifier = Modifier, keep: MusicColumn? = null, rowRoom: Dp = 0.dp, content: @Composable (List<MusicColumn>) -> Unit) {
    val scale = LocalDensity.current.fontScale
    val folded = twoLineRows()
    val phone = currentWidthClass() == WidthClass.Compact
    // a row's own padding at both sides (DenseTable's)
    val sides = (NagTheme.dimens.pagePadding - 8.dp) * 2
    BoxWithConstraints(modifier, propagateMinConstraints = true) {
        val room = maxWidth - sides - rowRoom
        val shown = remember(columns, room, scale, folded, phone, keep) {
            val beside = if (folded) columns - MusicColumn.Artist else columns
            val fit = if (phone) MusicColumns.fitting(beside, room, scale, keep, MusicColumns.PHONE_NAME_LEAST) else MusicColumns.fitting(beside, room, scale, keep)
            columns.filter { it in fit || it !in beside }
        }
        content(shown)
    }
}

/** A sort of the music table: a column, either way. */
data class MusicSort(val column: MusicColumn, val ascending: Boolean)

/** "FLAC 24/96", "DSD64", "MP3 320 kb/s"; the technical notation is dotted in every language. */
fun formatLabel(tech: TrackTech): String {
    val codec = formatName(tech.codec, tech.container)
    return when {
        tech.dsdRate > 0 -> "DSD${Math.round(tech.dsdRate / 44100.0)}"
        tech.lossless -> "$codec ${tech.bits}/${shortKiloHertz(tech.rate)}"
        tech.bitrate > 0 -> "$codec ${tech.bitrate / 1000} kb/s"
        else -> codec
    }
}

/** 44100 → "44.1", 96000 → "96". */
private fun shortKiloHertz(rate: Int): String = if (rate % 1000 == 0) "${rate / 1000}" else "%.1f".format(Locale.ROOT, rate / 1000.0)

/**
 * The [columns] as the table shows them, with their texts in the interface's language; [stats]
 * gives the ratings and counts (S-808), and [onRate] sets a rating from the stars (null: they
 * only show). 1.6.0 (Y13): in two-line rows ([twoLines]) the artist stands under the name, no column of its own: the
 * columns made are [besideName]'s.
 */
@Composable
fun rememberMusicColumns(
    columns: List<MusicColumn>,
    stats: Map<String, TrackStats> = emptyMap(),
    onRate: ((Track, Int) -> Unit)? = null,
    /**
     * 1.1.2 (the design's tablet page): an album's tracks as the design has them: the playing one's bars in place of its
     * number ([playing]), a bar as long as its plays beside their count (in the ink while the album plays), the format
     * in a small frame.
     */
    designed: Boolean = false,
    playing: String? = null,
    twoLines: Boolean = false,
    /** 1.6.0: no room for a column of the lengths: each at the end of the line under the name. */
    lengthUnder: Boolean = false,
): List<TableColumn<Track>> {
    val scale = LocalDensity.current.fontScale
    val artistUnder = twoLines && MusicColumn.Artist in columns
    // large text, and a phone's narrow rows: a long name on two lines
    val nameLines = if (largeText() || currentWidthClass() == WidthClass.Compact) 2 else 1
    val made = if (artistUnder) besideName(columns) else columns
    val resources = LocalContext.current.resources
    val locale = resources.locale()
    val unknownArtist = stringResource(R.string.nag_unknown_artist)
    val titles = made.map { stringResource(it.label) }
    val latestRate by rememberUpdatedState(onRate)
    val rates = onRate != null
    return remember(made, locale, unknownArtist, titles, stats, rates, designed, playing, scale, artistUnder, nameLines, lengthUnder) {
        val dates = DateFormat.getDateInstance(DateFormat.SHORT, locale)
        made.mapIndexed { i, column ->
            val stars: (@Composable (Track, Boolean) -> Unit)? = if (column != MusicColumn.Rating) null else { track, selected ->
                RatingStars(
                    rating = stats[track.statsKey]?.rating ?: 0,
                    onRate = if (rates) ({ stars -> latestRate?.invoke(track, stars) }) else null,
                    emptyTint = if (selected) NagTheme.colors.onSelection.copy(alpha = 0.45f) else NagTheme.colors.textTertiary.copy(alpha = 0.6f),
                    filledTint = if (selected) NagTheme.colors.onSelection else NagTheme.colors.accent,
                )
            }
            val quality: (@Composable (Track, Boolean) -> Unit)? = if (column != MusicColumn.Quality) null else { track, selected -> QualityCell(track.uri, selected) }
            val drawn: (@Composable (Track, Boolean) -> Unit)? = stars ?: quality ?: if (!designed) null else when (column) {
                // 1.6.0: a name after its number is the row's name still, in the text's colour
                MusicColumn.Title -> if (i == 0) null else { track, selected -> DesignedTitle(track.title, track.uri == playing, selected, nameLines) }
                MusicColumn.Number -> { track, selected -> DesignedNumber(track, track.uri == playing, selected) }
                MusicColumn.Plays -> { track, selected -> DesignedPlays(stats[track.statsKey]?.plays ?: 0, playing != null, selected) }
                MusicColumn.Format -> { track, selected -> track.tech?.let { DesignedFormat(formatLabel(it), selected) } }
                else -> null
            }
            TableColumn<Track>(
                titles[i], column.scaled(scale), alignEnd = column.alignEnd && !(designed && column == MusicColumn.Plays), mono = column.mono, content = drawn, id = column.key,
                under = if (artistUnder && column == MusicColumn.Title) ({ track ->
                    val artist = track.artist?.takeIf { it.isNotBlank() } ?: unknownArtist
                    if (lengthUnder) "$artist · ${formatDuration(track.durationMs)}" else artist
                }) else null,
                lines = if (column == MusicColumn.Title) nameLines else 1,
            ) { track ->
                when (column) {
                    MusicColumn.Title -> track.title
                    MusicColumn.Artist -> track.artist?.takeIf { it.isNotBlank() } ?: unknownArtist
                    MusicColumn.Album -> track.album.orEmpty()
                    MusicColumn.AlbumArtist -> track.albumArtist.orEmpty()
                    MusicColumn.Genre -> track.genre.orEmpty()
                    MusicColumn.Composer -> track.composer.orEmpty()
                    MusicColumn.Year -> track.year?.takeIf { it > 0 }?.toString().orEmpty()
                    MusicColumn.Number -> numberOf(track)
                    MusicColumn.Duration -> formatDuration(track.durationMs)
                    MusicColumn.Format -> track.tech?.let(::formatLabel).orEmpty()
                    MusicColumn.Depth -> track.tech?.let { tech ->
                        when {
                            tech.dsdRate > 0 -> resources.getString(R.string.nag_sp_bits, 1)
                            tech.lossless -> resources.getString(R.string.nag_sp_bits, tech.bits)
                            else -> ""
                        }
                    }.orEmpty()
                    MusicColumn.Rate -> track.tech?.let { kiloHertz(if (it.dsdRate > 0) it.dsdRate else it.rate, locale) }.orEmpty()
                    MusicColumn.Bitrate -> track.tech?.bitrate?.takeIf { it > 0 }?.let { resources.getString(R.string.nag_sp_kbps, (it / 1000).toInt()) }.orEmpty()
                    MusicColumn.Quality -> qualityText(resources, LibraryChecks.qualityOf(track.uri), formatOf(track.uri))?.first.orEmpty()
                    MusicColumn.Rating -> stats[track.statsKey]?.rating?.takeIf { it > 0 }?.let { "★".repeat(it) }.orEmpty()
                    MusicColumn.Plays -> stats[track.statsKey]?.plays?.takeIf { it > 0 }?.toString().orEmpty()
                    MusicColumn.Skips -> stats[track.statsKey]?.skips?.takeIf { it > 0 }?.toString().orEmpty()
                    MusicColumn.LastPlayed -> stats[track.statsKey]?.lastPlayedAt?.takeIf { it > 0 }?.let { dates.format(Date(it)) }.orEmpty()
                    MusicColumn.Added -> if (track.addedAt > 0) dates.format(Date(epochMillis(track.addedAt))) else ""
                }
            }
        }
    }
}

/** 1.6.0: the columns of two-line rows: [columns] without the artist's, who stands under the name. */
internal fun besideName(columns: List<MusicColumn>): List<MusicColumn> = columns - MusicColumn.Artist

/** The medialibrary keeps seconds; picked folders, milliseconds. */
internal fun epochMillis(time: Long): Long = if (time < 100_000_000_000L) time * 1000 else time

/** [tracks] in the order [sort] asks, [stats] giving the ratings and counts; ties stay in album order. */
fun sortTracks(tracks: List<Track>, sort: MusicSort?, locale: Locale, stats: Map<String, TrackStats> = emptyMap()): List<Track> {
    if (sort == null) return tracks
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    val text: (Track) -> String? = when (sort.column) {
        MusicColumn.Title -> { t -> t.title }
        MusicColumn.Artist -> { t -> t.artist?.takeIf { it.isNotBlank() } }
        MusicColumn.Album -> { t -> t.album?.takeIf { it.isNotBlank() } }
        MusicColumn.AlbumArtist -> { t -> t.albumArtist?.takeIf { it.isNotBlank() } }
        MusicColumn.Genre -> { t -> t.genre?.takeIf { it.isNotBlank() } }
        MusicColumn.Composer -> { t -> t.composer }
        else -> { _ -> null }
    }
    val number: (Track) -> Double? = when (sort.column) {
        MusicColumn.Year -> { t -> t.year?.takeIf { it > 0 }?.toDouble() }
        MusicColumn.Number -> { t -> (t.discNumber * 10_000 + t.trackNumber).toDouble() }
        MusicColumn.Duration -> { t -> t.durationMs.toDouble() }
        MusicColumn.Format -> { t -> t.tech?.let { it.depth.ordinal * 1e9 + it.bits * 1e6 + it.rate } }
        MusicColumn.Depth -> { t -> t.tech?.let { if (it.dsdRate > 0) 1.0 else it.bits.toDouble() } }
        MusicColumn.Rate -> { t -> t.tech?.let { (if (it.dsdRate > 0) it.dsdRate else it.rate).toDouble() } }
        MusicColumn.Bitrate -> { t -> t.tech?.bitrate?.toDouble() }
        // the made from lossy first, the real lossless last; the unchecked and the lossy after them either way
        MusicColumn.Quality -> { t -> qualityRank(LibraryChecks.qualityOf(t.uri))?.toDouble() }
        // unrated, never played: last either way
        MusicColumn.Rating -> { t -> stats[t.statsKey]?.rating?.takeIf { it > 0 }?.toDouble() }
        MusicColumn.Plays -> { t -> (stats[t.statsKey]?.plays ?: 0).toDouble() }
        MusicColumn.Skips -> { t -> (stats[t.statsKey]?.skips ?: 0).toDouble() }
        MusicColumn.LastPlayed -> { t -> stats[t.statsKey]?.lastPlayedAt?.takeIf { it > 0 }?.toDouble() }
        MusicColumn.Added -> { t -> epochMillis(t.addedAt).toDouble() }
        else -> { _ -> null }
    }
    val comparator: Comparator<Track> = when (sort.column) {
        MusicColumn.Title, MusicColumn.Artist, MusicColumn.Album, MusicColumn.AlbumArtist, MusicColumn.Genre, MusicColumn.Composer ->
            compareBy(nullsLast(collator), text)
        else -> compareBy(nullsLast(), number)
    }
    // the empty ones stay last either way
    val ordered = tracks.sortedWith(if (sort.ascending) comparator else Comparator { a, b ->
        val ka = text(a) ?: number(a)
        val kb = text(b) ?: number(b)
        when {
            ka == null && kb == null -> 0
            ka == null -> 1
            kb == null -> -1
            else -> comparator.compare(b, a)
        }
    })
    return ordered
}

/** A track's number on its album, its disc's before it past the first: "4", "2-4"; "" for one without. */
internal fun numberOf(track: Track): String = when {
    track.trackNumber <= 0 -> ""
    track.discNumber > 1 -> "${track.discNumber}-${track.trackNumber}"
    else -> "${track.trackNumber}"
}

/** 1.6.0 (the design): a track's name in the text's colour where its number comes first; the playing one's in bold. */
@Composable
private fun DesignedTitle(title: String, now: Boolean, selected: Boolean, lines: Int) {
    val style = NagTheme.type.body
    Text(
        title,
        style = if (now) style.copy(fontWeight = FontWeight.SemiBold) else style,
        color = if (selected) NagTheme.colors.onSelection else NagTheme.colors.text,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 1.1.2 (the design): a track's number, or the bars of the one that plays, in the ink. */
@Composable
private fun DesignedNumber(track: Track, now: Boolean, selected: Boolean) {
    val colors = NagTheme.colors
    if (now) {
        PlayingBars(Modifier.semantics { contentDescription = "" })
        return
    }
    Text(numberOf(track), style = designText(13f, 18f).copy(fontFeatureSettings = "tnum"), color = if (selected) colors.onSelection else colors.textTertiary, maxLines = 1)
}

/** 1.1.2 (the design): a bar as long as the track's plays (the ink's while its album plays), then how many; "—" for none. */
@Composable
private fun DesignedPlays(plays: Int, inPlayingAlbum: Boolean, selected: Boolean) {
    val colors = NagTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (plays > 0) {
            // 1.6.0: short enough for the count beside it, which comes first (34 plays read "3" in DeX's narrower column)
            Box(Modifier.weight(1f, fill = false).width((4 + plays.coerceAtMost(10) * 2.4f).dp).height(4.dp).background(if (inPlayingAlbum) colors.accent else colors.textTertiary, RoundedCornerShape(2.dp)))
        }
        Text(if (plays > 0) plays.toString() else "—", style = designText(12f, 16f).copy(fontFeatureSettings = "tnum"), color = if (selected) colors.onSelection else colors.textTertiary, maxLines = 1)
    }
}

/** 1.1.2 (the design): the format in a small frame ("FLAC 24/96"). */
@Composable
private fun DesignedFormat(text: String, selected: Boolean) {
    val colors = NagTheme.colors
    Box(
        Modifier
            .heightIn(min = 22.dp)
            .border(1.dp, if (selected) colors.onSelection.copy(alpha = 0.4f) else colors.borderStrong, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = designText(11.5f, 20f, FontWeight.SemiBold).copy(fontFeatureSettings = "tnum"),
            color = if (selected) colors.onSelection else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

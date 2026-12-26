package app.nagmedar.ui.podcast

import android.content.res.Resources
import app.nagmedar.ui.R

/** S-1101: what a failure means for the person, in words they can act on. */
internal fun FeedFailure.describe(res: Resources): String = when (this) {
    is FeedFailure.BadAddress -> res.getString(R.string.nag_pod_fail_address)
    is FeedFailure.Offline -> res.getString(R.string.nag_pod_fail_offline)
    is FeedFailure.Server -> when (status) {
        HTTP_NOT_FOUND, HTTP_GONE -> res.getString(R.string.nag_pod_fail_gone)
        OkHttpFeedSource.TOO_MANY_REDIRECTS -> res.getString(R.string.nag_pod_fail_redirects)
        else -> res.getString(R.string.nag_pod_fail_server, status)
    }
    is FeedFailure.Invalid -> res.getString(
        when (reason) {
            InvalidReason.NotXml -> R.string.nag_pod_fail_not_xml
            InvalidReason.NotFeed -> R.string.nag_pod_fail_not_feed
            InvalidReason.NoEpisodes -> R.string.nag_pod_fail_no_episodes
            InvalidReason.Empty -> R.string.nag_pod_fail_empty
        },
    )
}

private const val HTTP_NOT_FOUND = 404
private const val HTTP_GONE = 410

/** What Keşfet says when a country's popular shows could not be read: the search's words, but for the title and for being offline. */
internal fun SearchFailure.chartDescription(res: Resources): String =
    if (this == SearchFailure.Offline) res.getString(R.string.nag_pod_fail_offline) else description(res)

/** 1.0.3: Apple's top-level categories in the app's language; one Apple adds later keeps its English name. */
internal fun ChartGenre.label(res: Resources): String = when (id) {
    ApplePodcasts.ARTS -> R.string.nag_auto_genre_arts
    ApplePodcasts.BUSINESS -> R.string.nag_auto_genre_business
    ApplePodcasts.COMEDY -> R.string.nag_auto_genre_comedy
    ApplePodcasts.EDUCATION -> R.string.nag_auto_genre_education
    ApplePodcasts.FICTION -> R.string.nag_auto_genre_fiction
    ApplePodcasts.GOVERNMENT -> R.string.nag_auto_genre_government
    ApplePodcasts.HEALTH -> R.string.nag_auto_genre_health
    ApplePodcasts.HISTORY -> R.string.nag_auto_genre_history
    ApplePodcasts.KIDS -> R.string.nag_auto_genre_kids
    ApplePodcasts.LEISURE -> R.string.nag_auto_genre_leisure
    ApplePodcasts.MUSIC -> R.string.nag_auto_genre_music
    ApplePodcasts.NEWS -> R.string.nag_auto_genre_news
    ApplePodcasts.RELIGION -> R.string.nag_auto_genre_religion
    ApplePodcasts.SCIENCE -> R.string.nag_auto_genre_science
    ApplePodcasts.SOCIETY -> R.string.nag_auto_genre_society
    ApplePodcasts.SPORTS -> R.string.nag_auto_genre_sports
    ApplePodcasts.TECHNOLOGY -> R.string.nag_auto_genre_technology
    ApplePodcasts.TRUE_CRIME -> R.string.nag_auto_genre_true_crime
    ApplePodcasts.TV -> R.string.nag_auto_genre_tv
    else -> null
}?.let { res.getString(it) } ?: name

/** The word on a search that found nothing to show. */
internal fun SearchFailure.title(res: Resources): String = res.getString(
    when (this) {
        SearchFailure.Offline -> R.string.nag_pod_search_offline_title
        SearchFailure.Busy -> R.string.nag_pod_search_busy_title
        SearchFailure.Server -> R.string.nag_pod_search_failed_title
    },
)

internal fun SearchFailure.description(res: Resources): String = res.getString(
    when (this) {
        SearchFailure.Offline -> R.string.nag_pod_search_offline_desc
        SearchFailure.Busy -> R.string.nag_pod_search_busy_desc
        SearchFailure.Server -> R.string.nag_pod_search_failed_desc
    },
)

/** The OPML import's word when the file is no use. */
internal fun OpmlProblem?.describe(res: Resources): String = res.getString(
    when (this) {
        OpmlProblem.NotOpml -> R.string.nag_pod_opml_not_opml
        OpmlProblem.NoFeeds -> R.string.nag_pod_opml_no_feeds
        OpmlProblem.TooLarge -> R.string.nag_pod_opml_too_large
        null -> R.string.nag_pod_opml_unreadable
    },
)

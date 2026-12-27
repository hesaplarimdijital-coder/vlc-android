package app.nagmedar.ui.podcast

import app.nagmedar.data.DownloadState
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.data.PodcastFeedSummary

/** S-1101: shows and episodes for screenshots and screen tests; no network, no database. */
internal object PodcastSamples {
    /** 2026-10-12 12:00 UTC. */
    const val NOW = 1_791_806_400_000L
    private const val DAY = 86_400_000L

    private fun feed(id: Long, title: String, author: String?, url: String, description: String? = null, link: String? = null, funding: String? = null) =
        PodcastFeed(id = id, feedUrl = url, title = title, author = author, description = description, link = link, fundingUrl = funding, subscribedAt = NOW - 30 * DAY, refreshedAt = NOW)

    val gece = feed(
        1, "Gece Yayını", "Gece Ekibi", "https://feeds.example.org/gece.xml",
        description = "Her hafta gece yarısı: müzik, edebiyat ve sohbet. Konuklarımızla Itrî\'den Cinuçen\'e, Neva Kâr\'dan Segâh\'a Türk müziğinin köşelerinde dolaşıyoruz.",
        link = "https://gece.example.org", funding = "https://gece.example.org/destek",
    )
    val bilim = feed(2, "Bilim ve Teknik Sohbetleri", "Ayşe Demir", "https://feeds.example.org/bilim.xml", "Haftanın bilim haberleri.")
    val yolculuk = feed(3, "Yolculuk", "Yolculuk Ekibi", "https://yolculuk.example.org/feed")
    val tarih = feed(4, "Tarih Sohbetleri", null, "https://tarih.example.org/rss.xml")
    val kitap = feed(5, "Kitap Kulübü", "Mert Aksoy", "https://kitap.example.org/rss")
    val makam = feed(6, "Makam Dersleri", "Itrî Vakfı", "https://makam.example.org/feed.xml")

    val summaries = listOf(
        PodcastFeedSummary(bilim, 148, 0),
        PodcastFeedSummary(gece, 42, 3),
        PodcastFeedSummary(kitap, 31, 0),
        PodcastFeedSummary(makam, 12, 1),
        PodcastFeedSummary(tarih, 96, 0),
        PodcastFeedSummary(yolculuk, 7, 0),
    ).sortedBy { it.feed.title }

    private fun episode(id: Long, title: String, daysAgo: Int, minutes: Int, played: Boolean = false, fresh: Boolean = false) = PodcastEpisode(
        id = id, feedId = 1, guid = "gece-$id", title = title, audioUrl = "https://cdn.example.org/gece/$id.mp3", mimeType = "audio/mpeg",
        durationMs = minutes * 60_000L + 3_000, publishedAt = NOW - daysAgo * DAY, played = played,
        addedAt = if (fresh) NOW - daysAgo * DAY else gece.subscribedAt,
    )

    val episodes = listOf(
        episode(10, "Üçüncü gece: Neva Kâr", 1, 62, fresh = true),
        episode(9, "İkinci gece: Itrî ve mirası", 3, 74, fresh = true),
        episode(8, "Gece yarısı sohbeti: bir bestenin doğuşu", 5, 48, fresh = true),
        episode(7, "Birinci gece", 12, 55, played = true),
        episode(6, "Tanıtım", 30, 4, played = true),
    )

    val page = PodcastPage(PodcastFeedSummary(gece, 42, 3), episodes)

    val hits = listOf(
        PodcastHit("https://feeds.example.org/gece.xml", "Gece Yayını", "Gece Ekibi", episodeCount = 42, source = HitSource.PodcastIndex),
        PodcastHit("https://gece2.example.org/rss", "Gece Kuşları", "Deniz Ak", episodeCount = 118),
        PodcastHit("https://geceyarisi.example.org/feed", "Gece Yarısı Masalları", "Masal Atölyesi", episodeCount = 9),
        PodcastHit("https://bozuk.example.org/sayfa", "Gece Müziği", "Bir Yazar", episodeCount = null),
        PodcastHit("https://nobet.example.org/rss", "Gece Nöbeti", null, episodeCount = 230, source = HitSource.ITunes),
    )

    // ------------------------------------------------------------ 1.6.0: what was half heard, what is new

    /** [page] with its second episode left 12:40 in, the fourth and the fifth played, the third on the device. */
    val begun = episodes.map {
        when (it.id) {
            9L -> it.copy(positionMs = 760_000)
            8L -> it.copy(downloadState = DownloadState.DONE, downloadBytes = 44_000_000)
            else -> it
        }
    }

    private fun shelved(feed: PodcastFeed, id: Long, title: String, daysAgo: Int, minutes: Int, heardMinutes: Int = 0) = ShelfEpisode(
        feed,
        PodcastEpisode(
            id = id, feedId = feed.id, guid = "raf-$id", title = title, audioUrl = "https://cdn.example.org/raf/$id.mp3", mimeType = "audio/mpeg",
            durationMs = minutes * 60_000L, publishedAt = NOW - daysAgo * DAY, addedAt = NOW - daysAgo * DAY, positionMs = heardMinutes * 60_000L,
        ),
    )

    /** Three episodes left in the middle and seven new ones, of five shows. */
    val shelves = PodcastShelves(
        continuing = listOf(
            shelved(gece, 9, "İkinci gece: Itrî ve mirası", 3, 74, heardMinutes = 51),
            shelved(tarih, 41, "Surların dibinde: İstanbul'un unutulmuş kapıları ve onları bekleyenler", 9, 95, heardMinutes = 12),
            shelved(bilim, 21, "Uykuda ne öğreniriz?", 20, 38, heardMinutes = 37),
        ),
        fresh = listOf(
            shelved(gece, 10, "Üçüncü gece: Neva Kâr", 1, 62),
            shelved(makam, 61, "Segâh perdesine giriş", 1, 41),
            shelved(kitap, 51, "Tutunamayanlar'ı yeniden okumak: Ayşe Demir, Mert Aksoy ve bir masa dolusu okurla uzun bir akşam", 2, 118),
            shelved(gece, 8, "Gece yarısı sohbeti: bir bestenin doğuşu", 5, 48),
            shelved(yolculuk, 31, "Kars'a trenle", 6, 60),
            shelved(kitap, 52, "Kısa öykü neden kısa?", 8, 35),
            shelved(tarih, 42, "Bir haritanın hikâyesi", 11, 53),
        ),
    )

    // ------------------------------------------------------------ 1.6.0: Keşfet, and a show not subscribed to

    private val kus = hits[1]

    /** The page of [hits]' second show, opened before "Abone ol": its feed read, or not yet ([episodes] null), or not at all ([failure]). */
    fun preview(episodes: List<PodcastEpisode>? = previewEpisodes, failure: FeedFailure? = null, subscribing: SubscribeUi? = null, playing: PagePlaying? = null) = PodcastPage(
        PodcastFeedSummary(
            PodcastFeed(
                id = -1, feedUrl = kus.feedUrl, title = kus.title, author = kus.author,
                description = if (episodes == null) null else "Gece çalışanlarla, uykusuzlarla ve şehrin sabaha karşı hâlleriyle haftalık sohbetler. Yeni bölümler her pazartesi, konuklar mahallelerden.",
                link = "https://gece2.example.org",
            ),
            118, 0,
        ),
        episodes, PreviewUi(kus, subscribing, failure), playing,
    )

    val previewEpisodes = listOf(
        "118 · Fırıncının saati" to 54, "117 · Son vapuru kaçıranlar" to 62, "116 · Nöbetçi eczane defteri" to 47,
        "115 · Gece bekçisiyle Balat" to 58, "114 · Taksi durağında çay" to 51, "113 · Köprüde sabah" to 44,
    ).mapIndexed { index, (title, minutes) ->
        PodcastEpisode(
            id = -10L - index, feedId = -1, guid = "kus-${118 - index}", title = title, audioUrl = "https://cdn.example.org/kus/${118 - index}.mp3", mimeType = "audio/mpeg",
            durationMs = minutes * 60_000L, publishedAt = NOW - (index * 7 + 2) * DAY,
        )
    }

    /** A country's popular shows: the second is subscribed to, as are the names of [summaries] among them. */
    val popular: List<ChartShow> = run {
        val society = ChartGenre(ApplePodcasts.SOCIETY, "Society & Culture")
        val education = ChartGenre(ApplePodcasts.EDUCATION, "Education")
        val comedy = ChartGenre(ApplePodcasts.COMEDY, "Comedy")
        val news = ChartGenre(ApplePodcasts.NEWS, "News")
        listOf(
            Triple(kus.feedUrl, "Gece Kuşları" to "Deniz Ak", society),
            Triple("https://zihin.example.org/rss", "Zihin Haritası" to "Dr. Efe Tunç", education),
            Triple("https://kiyi.example.org/rss", "Kıyıdan Köşeden" to "Selin Arı", society),
            Triple(gece.feedUrl, "Gece Yayını" to "Gece Ekibi", comedy),
            Triple("https://sahne.example.org/rss", "Sahne Arkası" to "Perde Yapım", comedy),
            Triple("https://atolye.example.org/rss", "Tarih Atölyesiyle Yakın Çağın Unutulan Büyük Davaları" to "Tarih Atölyesi Yayınları", education),
            Triple("https://mutfak.example.org/rss", "Mutfakta Bir Saat" to "Lale Öz", society),
            Triple("https://borsa.example.org/rss", "Borsa Kahvesi" to "Kahve Medya", news),
            Triple(kitap.feedUrl, "Kitap Kulübü" to "Mert Aksoy", education),
            Triple("https://mac.example.org/rss", "Maç Sonu" to "Tribün FM", comedy),
            Triple("https://uzay.example.org/rss", "Uzay Çayı" to "Gökyüzü Atölyesi", education),
            Triple("https://atik.example.org/rss", "Sıfır Atık Günlüğü" to "Ece Yeşil", society),
            Triple("https://dil.example.org/rss", "Dil Meselesi" to "Harf Kolektifi", education),
            Triple("https://yokus.example.org/rss", "Yokuş Aşağı" to "Pedal Radyo", comedy),
            Triple("https://plak.example.org/rss", "Eski Plaklar" to "Taş Plak Kulübü", society),
            Triple("https://stand.example.org/rss", "Ayakta Kalanlar" to "Kulis", comedy),
        ).map { (url, show, genre) -> ChartShow(PodcastHit(url, show.first, show.second, episodeCount = 40, source = HitSource.ITunes), listOf(genre)) }
    }

    fun discover(category: Int? = null, chart: ChartUi = ChartUi.Ready(popular), country: String = "tr") = DiscoverUi(country, "tr", chart, category)

    /** S-205: the newest episode's page: its notes and chapters, where it was left, its download, the player [listening] or not. */
    fun episodePage(listening: Listening? = null, download: DownloadUi = DownloadUi.None, positionMs: Long = 0) = EpisodeDetailUi(
        feed = gece,
        episode = episodes[0].copy(positionMs = positionMs, season = 2, episodeNumber = 14),
        notes = listOf(
            NoteBlock.Paragraph(listOf(NoteRun("Üçüncü gecede Neva Kâr'ı dinliyor, Itrî'nin bestelerinin izini sürüyoruz."))),
            NoteBlock.Heading(2, listOf(NoteRun("Bu bölümde"))),
            NoteBlock.Item("•", 0, listOf(NoteRun("Neva makamı ve geçkileri"))),
            NoteBlock.Item("•", 0, listOf(NoteRun("Konuğumuz: "), NoteRun("Ayşe Demir", bold = true))),
            NoteBlock.Paragraph(listOf(NoteRun("Destek olmak için: "), NoteRun("gece.example.org/destek", link = "https://gece.example.org/destek"))),
        ),
        chapters = ExtraUi.Ready(
            listOf(Chapter(0, "Giriş"), Chapter(4 * 60_000L, "Neva makamı"), Chapter(21 * 60_000L, "Konuk: Ayşe Demir"), Chapter(55 * 60_000L, "Kapanış")),
        ),
        transcript = ExtraUi.None,
        download = download,
        listening = listening,
    )

    /** The newest episode's transcript as its feed gives it (WebVTT: timed). */
    val feedTranscript = Transcript(
        listOf(
            TranscriptCue(0, 4_200, null, "Merhaba, Gece Yayını'nın üçüncü gecesine hoş geldiniz."),
            TranscriptCue(4_200, 9_800, null, "Bu akşam Neva Kâr'ı dinliyor, Itrî'nin bestelerinin izini sürüyoruz."),
            TranscriptCue(9_800, 15_000, null, "Konuğumuz Ayşe Demir; hoş geldiniz."),
            TranscriptCue(15_000, 21_500, null, "Hoş bulduk, davetiniz için çok teşekkür ederim."),
            TranscriptCue(21_500, 28_000, null, "Neva makamıyla başlayalım: geçkileri nelerdir, nasıl duyulur?"),
            TranscriptCue(28_000, 36_400, null, "Neva, dügâh perdesinde başlar, neva perdesinde güçlü yapar ve sık sık bayatiye geçer."),
            TranscriptCue(36_400, 42_000, null, "Itrî'nin Neva Kâr'ı bunun en güzel örneklerinden biri."),
        ),
        timed = true,
    )

    fun model(
        subscriptions: List<PodcastFeedSummary>? = summaries,
        query: String = "",
        search: SearchUi = SearchUi.Idle,
        subscribing: Map<String, SubscribeUi> = emptyMap(),
        page: PodcastPage? = null,
        add: AddUi? = null,
        importing: ImportUi? = null,
        tab: PodcastTab? = null,
        discover: DiscoverUi = discover(),
        shelves: PodcastShelves? = PodcastShelves(),
    ) = PodcastScreenModel(subscriptions, query, search, subscribing, page, add, importing, tab = tab, discover = discover, shelves = shelves, year = 2026)
}

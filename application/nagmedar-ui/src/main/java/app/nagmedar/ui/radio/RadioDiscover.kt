package app.nagmedar.ui.radio

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import app.nagmedar.ui.R
import app.nagmedar.ui.components.ChipRow
import app.nagmedar.ui.components.LoadingState
import app.nagmedar.ui.components.MenuButton
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MenuPopup
import app.nagmedar.ui.components.NagButton
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NoResultsState
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.animateStateColor
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberMenuState
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.tabMovesFocus
import app.nagmedar.ui.library.currentLocale
import app.nagmedar.ui.music.BelowEndPositionProvider
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import androidx.compose.ui.input.InputMode as ComposeInputMode

/**
 * 1.6.0: Keşfet, the directory's page: the box for a station's name, then one row: "Popüler" (what the world listens to
 * most), the country (the device's, where the page starts: the world's list is another country's radio), the genre, and
 * one button for the rest of the filters and the order ([FilterPanel]); under them the stations found.
 */
@Composable
internal fun DiscoverTab(controller: RadioController, focus: FocusRequester, rows: StationRows) {
    val search = controller.search
    LaunchedEffect(search) {
        search.start()
        search.loadOptions()
    }
    Column(Modifier.fillMaxSize()) {
        // its end on the rows' end: they run 8 dp past the page's margins
        Column(Modifier.padding(horizontal = NagTheme.dimens.pagePadding).widthIn(max = RadioContentWidth - 16.dp)) {
            Spacer(Modifier.size(NagTheme.dimens.gapS))
            RadioSearchField(search.text, search::type, search::search, focus)
            Spacer(Modifier.size(NagTheme.dimens.gapXs))
            DiscoverBar(search)
        }
        Box(Modifier.fillMaxWidth().weight(1f)) { Results(search, controller, rows) }
    }
}

@Composable
private fun RadioSearchField(text: String, onChange: (String) -> Unit, onSearch: () -> Unit, focus: FocusRequester) {
    val focusManager = LocalFocusManager.current
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = RoundedCornerShape(dimens.radiusControl)
    val placeholder = stringResource(R.string.nag_radio_search_stations)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = dimens.minTarget.coerceAtLeast(44.dp))
            .background(colors.surface, shape)
            .border(1.dp, colors.controlBorder, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NagIcons.Search, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(dimens.icon))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (text.isEmpty()) Text(placeholder, style = NagTheme.type.body, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                value = text,
                onValueChange = onChange,
                singleLine = true,
                textStyle = NagTheme.type.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .tabMovesFocus(focusManager)
                    .testTag("radio-search-field")
                    .semantics { contentDescription = placeholder },
            )
        }
        if (text.isNotEmpty()) NagIconButton(NagIcons.Close, stringResource(R.string.nag_search_clear), { onChange("") })
    }
}

/** The row under the box: "Popüler", the country, the genre; at its end the button for the rest. */
@Composable
private fun DiscoverBar(search: RadioSearch) {
    val res = LocalContext.current.resources
    val locale = currentLocale()
    val filters = search.filters
    val options = search.options
    val country = search.country
    fun countryName(code: String) = RadioLabels.country(code, options.countries.firstOrNull { it.code == code }?.name, locale)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ChipRow(Modifier.weight(1f), wrap = false) {
            RadioChip(
                stringResource(R.string.nag_radio_popular),
                selected = filters.countryCode == null && search.order == StationOrder.Popularity,
                onClick = search::everywhere,
                modifier = Modifier.testTag("radio-popular"),
            )
            val here = filters.countryCode != null
            RadioChip(
                country?.let(::countryName) ?: stringResource(R.string.nag_radio_filter_country),
                selected = here,
                // one tap back from the world to the country; on the country itself (or with none known) the tap opens the list
                onClick = if (!here && country != null) ({ search.within(country) }) else null,
                menu = {
                    countryEntries(res, options, search.home?.let { it to countryName(it) }, filters.countryCode, RadioLabels.countries(options.countries, locale), search::within)
                },
                modifier = Modifier.testTag("radio-filter-country"),
            )
            RadioChip(
                filters.tag ?: stringResource(R.string.nag_radio_filter_tag),
                selected = filters.tag != null,
                menu = {
                    listEntries(res, options.phase, res.getString(R.string.nag_radio_any), selected = filters.tag == null, onAny = { search.filter(filters.copy(tag = null)) },
                        items = options.tags.map { tag -> Triple(tag.name, filters.tag == tag.name) { search.filter(filters.copy(tag = tag.name)) } })
                },
                modifier = Modifier.testTag("radio-filter-tag"),
            )
        }
        FilterButton(search)
    }
}

/**
 * A pill of the row: chosen, it takes the selection's colours. With [onClick] it is one of the lists; without it opens
 * [menu], and shows it with a chevron.
 */
@Composable
private fun RadioChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    menu: () -> List<MenuEntry> = { emptyList() },
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val touch = NagTheme.inputMode == InputMode.Touch
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(50)
    val popup = rememberMenuState()
    var height by remember { mutableIntStateOf(0) }
    val inputModes = LocalInputModeManager.current
    // opened from the keyboard, the menu's first item takes the focus
    var byKeys by remember { mutableStateOf(false) }
    val content = animateStateColor(if (selected) colors.onSelection else colors.text, "chipText")
    val edge = animateStateColor(if (selected) colors.selection else colors.borderStrong, "chipBorder")
    Box(modifier) {
        // the target: 48 dp by touch, the pill drawn inside it, as the filter chips
        Box(
            Modifier
                .heightIn(min = dimens.minTarget.coerceAtLeast(32.dp))
                .onSizeChanged { height = it.height }
                .semantics { this.selected = selected }
                .nagClickable(
                    interaction,
                    {
                        if (onClick != null) {
                            onClick()
                        } else {
                            byKeys = inputModes.inputMode == ComposeInputMode.Keyboard
                            popup.open(IntOffset(0, height + 4))
                        }
                    },
                    role = if (onClick != null) Role.RadioButton else Role.DropdownList,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier
                    .height(if (touch) 40.dp else 28.dp)
                    .focusRing(state, shape)
                    .background(stateBackground(state, selected || popup.isOpen, rest = colors.surface.copy(alpha = 0f)), shape)
                    .border(1.dp, edge, shape)
                    .padding(start = if (touch) 14.dp else 12.dp, end = if (onClick != null) (if (touch) 14.dp else 12.dp) else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = NagTheme.type.label, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp))
                if (onClick == null) {
                    Spacer(Modifier.width(4.dp))
                    Icon(NagIcons.ChevronDown, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
                }
            }
        }
        MenuPopup(
            visible = popup.isOpen,
            onDismiss = popup::close,
            entries = if (popup.isOpen) menu() else emptyList(),
            offset = popup.offset ?: IntOffset.Zero,
            minWidth = 180.dp,
            focusFirst = byKeys,
        )
    }
}

/**
 * The filter's button, a dot on it while one of its filters is on or (1.6.0) the list is in another order than the
 * page's own: nothing else on the page says so; [FilterPanel] opens under it.
 */
@Composable
private fun FilterButton(search: RadioSearch) {
    var open by remember { mutableStateOf(false) }
    val res = LocalContext.current.resources
    val state = listOfNotNull(
        res.getString(R.string.nag_music_filter_on).takeIf { search.filters.refined },
        res.getString(R.string.nag_radio_sort, orderName(res, search.order)).takeIf { search.order != StationOrder.Popularity },
    ).joinToString(", ")
    val active = state.isNotEmpty()
    Box {
        NagIconButton(
            NagIcons.Filter,
            stringResource(R.string.nag_music_filter),
            { open = !open },
            modifier = Modifier.semantics { if (active) stateDescription = state }.testTag("radio-filter"),
            selected = open,
        )
        if (active) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = if (NagTheme.inputMode == InputMode.Touch) 9.dp else 2.dp, end = if (NagTheme.inputMode == InputMode.Touch) 9.dp else 2.dp)
                    .size(9.dp)
                    .background(NagTheme.colors.accent, CircleShape),
            )
        }
        if (open) FilterPanel(search, onDismiss = { open = false })
    }
}

/**
 * What the row has no room for, in a popover under the button (as Music's filters): the order, the language, the codec
 * and the lowest bitrate, and the page's one "Filtreleri temizle", which takes the genre off too.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterPanel(search: RadioSearch, onDismiss: () -> Unit) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val res = LocalContext.current.resources
    val locale = currentLocale()
    val shape = RoundedCornerShape(dimens.radiusCard.coerceAtMost(10.dp))
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val filters = search.filters
    val options = search.options
    val any = stringResource(R.string.nag_radio_any)
    fun label(title: Int, value: String?): String =
        if (value == null) res.getString(title) else res.getString(R.string.nag_radio_filter_value, res.getString(title), value)
    val languageName = filters.language?.let { name -> RadioLabels.language(name, options.languages.firstOrNull { it.name == name }?.code, locale) }
    Popup(
        popupPositionProvider = remember(rtl) { BelowEndPositionProvider(rtl) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        val panel = remember { FocusRequester() }
        Column(
            Modifier
                .width(PANEL_WIDTH)
                .shadow(12.dp, shape)
                .background(colors.surfaceRaised, shape)
                .border(1.dp, colors.borderStrong, shape)
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        // acted on when released, so the release does not reach the window below
                        Key.Escape, Key.Back -> {
                            if (event.type == KeyEventType.KeyUp) onDismiss()
                            true
                        }
                        else -> false
                    }
                }
                .focusRequester(panel)
                .focusable()
                .verticalScroll(rememberScrollState())
                .padding(dimens.gapM)
                .testTag("radio-filter-panel"),
            verticalArrangement = Arrangement.spacedBy(dimens.gapM),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.nag_music_filter), style = NagTheme.type.bodyStrong, color = colors.text, modifier = Modifier.weight(1f).semantics { heading() })
                NagButton(stringResource(R.string.nag_clear_filters), search::clearFilters, enabled = filters.narrowed, modifier = Modifier.testTag("radio-filters-clear"))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuButton(
                    res.getString(R.string.nag_radio_sort, orderName(res, search.order)),
                    entries = {
                        StationOrder.entries.map { order -> MenuEntry.Item(orderName(res, order), { search.sort(order) }, checked = search.order == order) }
                    },
                    icon = NagIcons.Sort,
                    modifier = Modifier.testTag("radio-sort"),
                )
                MenuButton(
                    label(R.string.nag_radio_filter_language, languageName),
                    entries = {
                        listEntries(res, options.phase, any, selected = filters.language == null, onAny = { search.filter(filters.copy(language = null)) },
                            items = RadioLabels.languages(options.languages, locale).map { (language, name) ->
                                Triple(name, filters.language == language.name) { search.filter(filters.copy(language = language.name)) }
                            })
                    },
                    modifier = Modifier.testTag("radio-filter-language"),
                )
                MenuButton(
                    label(R.string.nag_radio_filter_codec, filters.codec),
                    entries = {
                        listOf(MenuEntry.Item(any, { search.filter(filters.copy(codec = null)) }, checked = filters.codec == null), MenuEntry.Separator) +
                            RadioLabels.CODECS.map { codec -> MenuEntry.Item(codec, { search.filter(filters.copy(codec = codec)) }, checked = filters.codec == codec) }
                    },
                    modifier = Modifier.testTag("radio-filter-codec"),
                )
                MenuButton(
                    label(R.string.nag_radio_filter_bitrate, filters.minBitrate.takeIf { it > 0 }?.let { res.getString(R.string.nag_radio_bitrate_at_least, it) }),
                    entries = {
                        listOf(MenuEntry.Item(any, { search.filter(filters.copy(minBitrate = 0)) }, checked = filters.minBitrate == 0), MenuEntry.Separator) +
                            RadioLabels.BITRATES.map { rate ->
                                MenuEntry.Item(res.getString(R.string.nag_radio_bitrate_at_least, rate), { search.filter(filters.copy(minBitrate = rate)) }, checked = filters.minBitrate == rate)
                            }
                    },
                    modifier = Modifier.testTag("radio-filter-bitrate"),
                )
            }
        }
        LaunchedEffect(Unit) { panel.requestFocus() }
    }
}

private val PANEL_WIDTH = 320.dp

/** The countries: the device's first, then the directory's in the interface's alphabet, or a word on where the list is. */
private fun countryEntries(
    res: Resources,
    options: FilterOptions,
    home: Pair<String, String>?,
    chosen: String?,
    countries: List<Pair<DirectoryCountry, String>>,
    onPick: (String) -> Unit,
): List<MenuEntry> = buildList {
    if (home != null) {
        add(MenuEntry.Item(home.second, { onPick(home.first) }, checked = chosen == home.first))
        add(MenuEntry.Separator)
    }
    countries.filter { (country, _) -> country.code.isNotEmpty() && country.code != home?.first }
        .forEach { (country, name) -> add(MenuEntry.Item(name, { onPick(country.code) }, checked = chosen == country.code)) }
    if (countries.isEmpty()) add(whereTheListIs(res, options.phase))
}

/** A filter menu: "Any", then the directory's list, or a word on where the list is. */
private fun listEntries(
    res: Resources,
    phase: OptionsPhase,
    any: String,
    selected: Boolean,
    onAny: () -> Unit,
    items: List<Triple<String, Boolean, () -> Unit>>,
): List<MenuEntry> = buildList {
    add(MenuEntry.Item(any, onAny, checked = selected))
    if (items.isEmpty()) {
        add(whereTheListIs(res, phase))
    } else {
        add(MenuEntry.Separator)
        items.forEach { (name, checked, pick) -> add(MenuEntry.Item(name, pick, checked = checked)) }
    }
}

private fun whereTheListIs(res: Resources, phase: OptionsPhase): MenuEntry =
    MenuEntry.Item(res.getString(if (phase == OptionsPhase.Failed) R.string.nag_radio_options_failed else R.string.nag_radio_options_loading), {}, enabled = false)

private fun orderName(res: Resources, order: StationOrder): String = res.getString(
    when (order) {
        StationOrder.Votes -> R.string.nag_radio_sort_votes
        StationOrder.Popularity -> R.string.nag_radio_sort_popular
        StationOrder.Name -> R.string.nag_radio_sort_name
        StationOrder.Bitrate -> R.string.nag_radio_sort_bitrate
    },
)

@Composable
private fun Results(search: RadioSearch, controller: RadioController, rows: StationRows) {
    val stations = search.stations
    val failure = search.failure
    val list = rememberLazyListState()
    // another list (another country, other words) is read from its top; coming back to the page keeps the place
    var read by rememberSaveable { mutableIntStateOf(search.round) }
    LaunchedEffect(search.round) {
        if (read == search.round) return@LaunchedEffect
        read = search.round
        list.scrollToItem(0)
    }
    when {
        stations.isEmpty() && search.loading -> LoadingState(
            title = stringResource(R.string.nag_radio_searching),
            posters = 0,
            modifier = Modifier.padding(horizontal = NagTheme.dimens.pagePadding, vertical = NagTheme.dimens.gapL).testTag("radio-loading"),
        )
        stations.isEmpty() && failure != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { FailurePanel(failure, search::retry) }
        stations.isEmpty() && search.searched -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { NothingFound(search) }
        stations.isNotEmpty() -> StationList(
            stations, RadioTab.Discover, controller, rows,
            list = list,
            // the votes are what the list is ordered by, or nothing
            showVotes = search.order == StationOrder.Votes,
            footer = {
                when {
                    search.loading -> Text(stringResource(R.string.nag_radio_loading_more), style = NagTheme.type.label, color = NagTheme.colors.textSecondary)
                    search.failure != null -> NagButton(stringResource(R.string.nag_radio_retry), search::retry, modifier = Modifier.testTag("radio-retry"))
                    search.more -> NagButton(stringResource(R.string.nag_radio_more), search::loadMore, modifier = Modifier.testTag("radio-more"))
                }
            },
        )
    }
}

/** Nothing found: the filters off, or (a foreign station's name typed while the page is on a country) the whole world. */
@Composable
private fun NothingFound(search: RadioSearch) {
    val ways = buildList {
        if (search.filters.narrowed) add(StateAction(stringResource(R.string.nag_clear_filters), search::clearFilters))
        if (search.filters.countryCode != null) add(StateAction(stringResource(R.string.nag_radio_search_world), search::everywhere))
    }
    NoResultsState(
        title = stringResource(R.string.nag_radio_none_title),
        detail = stringResource(R.string.nag_radio_none_desc),
        suggestions = ways,
        modifier = Modifier.testTag("radio-none"),
    )
}

@Composable
private fun FailurePanel(failure: RadioFailure, onRetry: () -> Unit) {
    val retry = StateAction(stringResource(R.string.nag_radio_retry), onRetry)
    when (failure) {
        is RadioFailure.Offline -> StatePanel(
            tone = StateTone.Warning,
            icon = NagIcons.NetworkOff,
            title = stringResource(R.string.nag_radio_offline_title),
            description = stringResource(R.string.nag_radio_offline_desc),
            primary = retry,
            modifier = Modifier.testTag("radio-offline"),
        )
        is RadioFailure.Busy -> StatePanel(
            tone = StateTone.Warning,
            icon = NagIcons.Warning,
            title = stringResource(R.string.nag_radio_busy_title),
            description = stringResource(R.string.nag_radio_busy_desc),
            primary = retry,
            modifier = Modifier.testTag("radio-busy"),
        )
        is RadioFailure.Server -> StatePanel(
            tone = StateTone.Error,
            icon = NagIcons.ErrorCircle,
            title = stringResource(R.string.nag_radio_error_title),
            description = stringResource(R.string.nag_radio_error_desc, failure.status),
            primary = retry,
            modifier = Modifier.testTag("radio-error"),
        )
    }
}

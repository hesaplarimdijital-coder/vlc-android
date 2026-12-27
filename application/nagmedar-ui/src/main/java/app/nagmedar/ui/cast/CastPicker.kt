package app.nagmedar.ui.cast

import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings as AndroidSettings
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.components.NagDialog
import androidx.fragment.app.FragmentActivity
import app.nagmedar.network.LocalNetworkState
import app.nagmedar.playback.RendererKind
import app.nagmedar.ui.R
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NagProgressBar
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StateIconTile
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.dialogEdge
import app.nagmedar.ui.components.dialogPadding
import app.nagmedar.ui.components.dialogShape
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.input.hasPrecisePointer
import app.nagmedar.ui.music.rememberAlbumSeed
import app.nagmedar.ui.network.LocalNetworkAccess
import app.nagmedar.ui.network.LocalNetworkHost
import app.nagmedar.ui.network.localNetworkWords
import app.nagmedar.ui.network.rememberLocalNetworkState
import app.nagmedar.ui.playback.rememberNowPlaying
import app.nagmedar.ui.rememberNagmedarPreferences
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import org.videolan.tools.NetworkMonitor
import org.videolan.vlc.RendererDelegate

/**
 * S-1302: the device picker, over the window: "This device" first, then the devices found as they
 * answer (Chromecasts, DLNA renderers), each with its kind; what cannot be cast as it is, said
 * under them (1.6.0; above them before); while nothing is found, a search under way, then the way
 * to look again, with what to check behind "Neden görünmüyor?". The devices are
 * looked for only while it is open (and while casting). [request] says what for: what plays now,
 * or what a menu chose to play.
 */
@Composable
fun CastPickerDialog(request: CastRequest, onDismiss: () -> Unit) {
    NagDialog(onDismissRequest = onDismiss) {
        CastPickerHost(request, onDismiss)
    }
}

/** The picker on the app's casting: the devices found, the one cast to, the network, the setting. */
@Composable
private fun CastPickerHost(request: CastRequest, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val (found, discovering) = rememberDiscovery()
    val active = rememberCastDevice()
    var enabled by remember { mutableStateOf(Casting.enabled(context)) }
    val connection by remember(context) { NetworkMonitor.getInstance(context).connectionFlow }.collectAsState()
    val lan = connection.connected && (!connection.mobile || connection.vpn)
    // how long it has looked: what to check after a while, and again after "Search again"
    var searchFrom by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val searchedMs by produceState(0L, searchFrom) {
        while (true) {
            value = SystemClock.elapsedRealtime() - searchFrom
            if (value >= CastPicker.EMPTY_AFTER_MS) break
            delay(500)
        }
    }
    val nowPlaying = rememberNowPlaying()
    val payload = request.payload
    val subject = payload?.first ?: nowPlaying.media
    // Android 17: the devices are looked for and reached only with the local network permission
    val access = rememberLocalNetworkState()
    val view = CastPicker.view(enabled, lan, found, active, discovering.value, searchedMs, permitted = access == LocalNetworkState.Granted)
    // the question the first time the picker needs it; once given, the search starts again from its beginning
    LaunchedEffect(view == CastPickerView.NoPermission) {
        if (view == CastPickerView.NoPermission && access == LocalNetworkState.Ask) LocalNetworkAccess.ask(context)
    }
    var unanswered by remember { mutableStateOf(access != LocalNetworkState.Granted) }
    LaunchedEffect(access) {
        if (access == LocalNetworkState.Granted && unanswered) {
            RendererDelegate.restart()
            searchFrom = SystemClock.elapsedRealtime()
        }
        unanswered = access != LocalNetworkState.Granted
    }
    CastPickerSurface(
        view = view,
        active = active,
        notices = remember(subject) { Casting.notices(subject) },
        playing = payload?.first?.title,
        onChoose = { device ->
            if (payload != null) Casting.play(context, device, payload) else Casting.cast(device)
            onDismiss()
        },
        onThisDevice = {
            if (payload != null) Casting.play(context, null, payload) else Casting.stop()
            onDismiss()
        },
        onClose = onDismiss,
        onTurnOn = {
            Casting.turnOn(context)
            enabled = true
        },
        onWifiSettings = {
            val panel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) AndroidSettings.Panel.ACTION_WIFI else AndroidSettings.ACTION_WIFI_SETTINGS
            runCatching { context.startActivity(Intent(panel)) }
        },
        onSearchAgain = {
            RendererDelegate.restart()
            searchFrom = SystemClock.elapsedRealtime()
        },
        access = access,
        onAllowLocalNetwork = { LocalNetworkAccess.ask(context) },
    )
}

/**
 * S-1302: the picker over [activity] (the video player's cast button and Ctrl+Shift+C there), in
 * the player's dark theme; it goes when it is closed.
 */
fun showCastPicker(activity: FragmentActivity) {
    val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
    // open already
    if (root.findViewWithTag<View>(PICKER_TAG) != null) return
    val view = ComposeView(activity)
    view.tag = PICKER_TAG
    view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
    view.setContent {
        val prefs = rememberNagmedarPreferences()
        val mode = if (hasPrecisePointer(activity)) InputMode.Pointer else InputMode.Touch
        NagmedarTheme(themeMode = ThemeMode.Dark, accent = prefs.accent, inputMode = mode, albumSeed = rememberAlbumSeed(prefs.accent)) {
            // the view goes after the click that closed it
            CastPickerDialog(CastRequest()) { root.post { root.removeView(view) } }
            // Android 17: the local network permission's question, from this window
            LocalNetworkHost()
        }
    }
    root.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
}

private const val PICKER_TAG = "nagmedar-cast-picker"

/**
 * The picker as it looks (S-1302), for the app and the screenshots: a card in the middle of a
 * wide window, a sheet along the bottom of a phone's. Up and Down move between the devices,
 * Enter casts, Esc closes; a right click or a long press gives a device's menu.
 */
@Composable
fun CastPickerSurface(
    view: CastPickerView,
    active: CastDevice?,
    notices: List<CastNotice>,
    onChoose: (CastDevice) -> Unit,
    onThisDevice: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** What a menu chose to play on a device; null: what plays now is cast. */
    playing: String? = null,
    onTurnOn: () -> Unit = {},
    onWifiSettings: () -> Unit = {},
    onSearchAgain: () -> Unit = {},
    /** Android 17: the local network permission (what [CastPickerView.NoPermission] says), and the way to give it. */
    access: LocalNetworkState = LocalNetworkState.Granted,
    onAllowLocalNetwork: () -> Unit = {},
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } }) {
        val sheet = maxWidth < SHEET_BELOW
        // 1.1.0 (Ebru): a dialog's corners (a sheet's top ones), edge and room; its title in Bodoni's italic
        val corner = if (dimens.minTarget >= 48.dp) 24.dp else 16.dp
        val shape = if (sheet) RoundedCornerShape(topStart = corner, topEnd = corner) else dialogShape()
        Column(
            modifier
                .align(if (sheet) Alignment.BottomCenter else Alignment.Center)
                .then(if (sheet) Modifier.fillMaxWidth() else Modifier.width(CARD_WIDTH))
                .heightIn(max = maxHeight * 0.9f)
                .shadow(24.dp, shape)
                .background(colors.surfaceRaised, shape)
                .border(1.dp, dialogEdge(colors), shape)
                // taps inside stay inside
                .pointerInput(Unit) { detectTapGestures { } }
                .then(if (sheet) Modifier.navigationBarsPadding() else Modifier)
                .padding(dialogPadding())
                .verticalScroll(rememberScrollState())
                .testTag("cast-picker"),
            verticalArrangement = Arrangement.spacedBy(dimens.gapS),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (playing != null) R.string.nag_cast_title_play else R.string.nag_cast_title),
                        style = NagTheme.type.headline,
                        color = colors.text,
                    )
                    if (playing != null) Text(playing, style = NagTheme.type.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                NagIconButton(NagIcons.Close, stringResource(R.string.nag_cast_close), onClose)
            }
            PickerBody(view, active, notices, onChoose, onThisDevice, onTurnOn, onWifiSettings, onSearchAgain, access, onAllowLocalNetwork)
        }
    }
}

/** Below this width the picker is a sheet along the bottom. */
private val SHEET_BELOW = 600.dp

private val CARD_WIDTH = 420.dp

@Composable
private fun ColumnScope.PickerBody(
    view: CastPickerView,
    active: CastDevice?,
    notices: List<CastNotice>,
    onChoose: (CastDevice) -> Unit,
    onThisDevice: () -> Unit,
    onTurnOn: () -> Unit,
    onWifiSettings: () -> Unit,
    onSearchAgain: () -> Unit,
    access: LocalNetworkState,
    onAllowLocalNetwork: () -> Unit,
) {
    val first = remember { FocusRequester() }
    val keyboard = NagTheme.inputMode == InputMode.Pointer
    // the keyboard starts on the device cast to, or on this device
    val focusOn = active?.takeIf { view is CastPickerView.Devices }?.id
    DeviceRow(
        icon = NagIcons.Device,
        name = stringResource(R.string.nag_cast_this_device),
        detail = stringResource(if (active != null) R.string.nag_cast_here_stop else R.string.nag_cast_here),
        selected = active == null,
        onClick = onThisDevice,
        menu = { listOf(MenuEntry.Item(it.getString(R.string.nag_cast_menu_here), onThisDevice, icon = NagIcons.Device)) },
        modifier = if (focusOn == null) Modifier.focusRequester(first).testTag("cast-this-device") else Modifier.testTag("cast-this-device"),
    )
    when (view) {
        CastPickerView.Off -> StatePanel(
            StateTone.Info,
            NagIcons.Cast,
            stringResource(R.string.nag_cast_off_title),
            Modifier.align(Alignment.CenterHorizontally),
            description = stringResource(R.string.nag_cast_off_desc),
            primary = StateAction(stringResource(R.string.nag_cast_turn_on), onTurnOn),
            dense = true,
        )
        CastPickerView.NoNetwork -> StatePanel(
            StateTone.Warning,
            NagIcons.NetworkOff,
            stringResource(R.string.nag_cast_no_lan_title),
            Modifier.align(Alignment.CenterHorizontally),
            description = stringResource(R.string.nag_cast_no_lan_desc),
            primary = StateAction(stringResource(R.string.nag_net_wifi_settings), onWifiSettings),
            dense = true,
        )
        CastPickerView.NoPermission -> {
            // what the permission is for, in the app's words, and the way to give it
            val words = localNetworkWords(access) ?: localNetworkWords(LocalNetworkState.Ask)!!
            StatePanel(
                if (access == LocalNetworkState.Ask) StateTone.Info else StateTone.Warning,
                NagIcons.Shield,
                stringResource(words.title),
                Modifier.align(Alignment.CenterHorizontally).testTag("cast-permission"),
                description = stringResource(words.description),
                primary = StateAction(stringResource(words.action), onAllowLocalNetwork),
                dense = true,
            )
        }
        CastPickerView.Searching -> Searching()
        CastPickerView.Empty -> {
            StatePanel(
                StateTone.Neutral,
                NagIcons.SearchOff,
                stringResource(R.string.nag_cast_empty_title),
                Modifier.align(Alignment.CenterHorizontally),
                primary = StateAction(stringResource(R.string.nag_cast_search_again), onSearchAgain),
                dense = true,
            )
            WhyNotFound()
        }
        is CastPickerView.Devices -> {
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                view.devices.forEach { device ->
                    val on = device.id == active?.id
                    DeviceRow(
                        icon = kindIcon(device.kind),
                        name = device.name,
                        detail = if (on) stringResource(R.string.nag_cast_now, kindLabel(device.kind)) else kindLabel(device.kind),
                        selected = on,
                        onClick = { onChoose(device) },
                        menu = { res ->
                            if (on) {
                                listOf(MenuEntry.Item(res.getString(R.string.nag_cast_stop), onThisDevice, icon = NagIcons.Stop))
                            } else {
                                listOf(MenuEntry.Item(res.getString(R.string.nag_cast_menu_cast, device.name), { onChoose(device) }, icon = NagIcons.Cast))
                            }
                        },
                        modifier = if (on) Modifier.focusRequester(first).testTag("cast-device") else Modifier.testTag("cast-device"),
                    )
                }
            }
            // 1.6.0: under the devices only the bar moves while it looks, and one line says what is not cast as it is
            if (view.searching) NagProgressBar(null, label = stringResource(R.string.nag_cast_still_searching), modifier = Modifier.padding(top = 4.dp), thickness = 2.dp)
            CastNote(notices)
        }
    }
    if (keyboard) LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
}

/** 1.6.0: what a missing device may need, closed until it is asked for; read as collapsed or expanded. */
@Composable
private fun WhyNotFound() {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = dimens.minTarget)
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .semantics {
                if (open) collapse { open = false; true } else expand { open = true; true }
            }
            .nagClickable(interaction, { open = !open })
            .padding(horizontal = dimens.gapS)
            .testTag("cast-why"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.nag_cast_why), style = NagTheme.type.label, color = colors.text, modifier = Modifier.weight(1f))
        Icon(if (open) NagIcons.ChevronUp else NagIcons.ChevronDown, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(dimens.icon))
    }
    if (!open) return
    Column(Modifier.fillMaxWidth().padding(horizontal = dimens.gapS), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.nag_cast_empty_desc), style = NagTheme.type.labelSmall, color = colors.textSecondary)
        listOf(R.string.nag_cast_tip_wifi, R.string.nag_cast_tip_multicast, R.string.nag_cast_tip_tv, R.string.nag_cast_tip_vpn).forEach { tip ->
            Row(Modifier.fillMaxWidth()) {
                Text(BULLET, style = NagTheme.type.labelSmall, color = colors.textTertiary, modifier = Modifier.width(14.dp))
                Text(stringResource(tip), style = NagTheme.type.labelSmall, color = colors.textSecondary)
            }
        }
    }
}

/** Looking, nothing found yet: the search under way, said once. */
@Composable
private fun Searching() {
    val colors = NagTheme.colors
    val text = stringResource(R.string.nag_cast_searching)
    Column(
        Modifier.fillMaxWidth().padding(vertical = NagTheme.dimens.gapM).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NagTheme.dimens.gapS),
    ) {
        StateIconTile(NagIcons.Cast, StateTone.Info)
        Text(text, style = NagTheme.type.body, color = colors.textSecondary)
        NagProgressBar(null, label = text, modifier = Modifier.width(160.dp))
    }
}

/** A device to choose: its kind's icon, its name, what it is, a check on the one that plays. */
@Composable
private fun DeviceRow(
    icon: ImageVector,
    name: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    menu: (android.content.res.Resources) -> List<MenuEntry>,
    modifier: Modifier = Modifier,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val res = LocalContext.current.resources
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    ContextMenuArea({ menu(res) }, accessibilityLabel = name) {
        Row(
            modifier
                .fillMaxWidth()
                .heightIn(min = dimens.minTarget.coerceAtLeast(52.dp))
                .focusRing(state, shape)
                .background(stateBackground(state, selected), shape)
                .nagClickable(interaction, onClick)
                .semantics(mergeDescendants = true) { this.selected = selected }
                .padding(horizontal = dimens.gapS, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) colors.onSelection else colors.accentText, modifier = Modifier.size(dimens.iconLarge))
            Spacer(Modifier.width(dimens.gapM))
            Column(Modifier.weight(1f)) {
                Text(name, style = NagTheme.type.bodyStrong, color = if (selected) colors.onSelection else colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = NagTheme.type.labelSmall, color = if (selected) colors.onSelection else colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (selected) Icon(NagIcons.Check, contentDescription = null, tint = colors.onSelection, modifier = Modifier.size(dimens.icon))
        }
    }
}

/**
 * What is not cast as it is, in one line under the devices (1.6.0; a band for each above them before). That the item
 * does not go to the device at all keeps its warning.
 */
@Composable
private fun CastNote(notices: List<CastNotice>) {
    if (notices.isEmpty()) return
    val warning = CastNotice.TrackerHere in notices
    val text = stringResource(
        when {
            warning -> R.string.nag_cast_notice_tracker
            CastNotice.DsdAsPcm !in notices -> R.string.nag_cast_notice_engine
            CastNotice.EngineSettings !in notices -> R.string.nag_cast_notice_dsd
            else -> R.string.nag_cast_notice_dsd_engine
        },
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = NagTheme.dimens.gapS, vertical = 4.dp).testTag("cast-notice"), verticalAlignment = Alignment.CenterVertically) {
        val color = if (warning) NagTheme.colors.warning else NagTheme.colors.textSecondary
        if (warning) {
            Icon(NagIcons.Warning, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = NagTheme.type.labelSmall, color = color)
    }
}

/** A device's kind as an icon: the cast mark for a Chromecast, a screen for a DLNA renderer. */
fun kindIcon(kind: RendererKind): ImageVector = when (kind) {
    RendererKind.Chromecast -> NagIcons.Cast
    // the series' icon is a television
    RendererKind.Dlna -> NagIcons.Series
    RendererKind.Other -> NagIcons.Network
}

@Composable
fun kindLabel(kind: RendererKind): String = stringResource(
    when (kind) {
        RendererKind.Chromecast -> R.string.nag_cast_kind_chromecast
        RendererKind.Dlna -> R.string.nag_cast_kind_dlna
        RendererKind.Other -> R.string.nag_cast_kind_other
    },
)

private const val BULLET = "•"

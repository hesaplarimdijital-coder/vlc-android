package app.nagmedar.ui.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.locale
import app.nagmedar.ui.components.HoverTooltip
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MenuPopup
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.pressScale
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.podcast.speedLabel
import app.nagmedar.ui.theme.NagTheme

/**
 * 1.6.0 (Y9): back or forward by [seconds] in a podcast's episode: the round arrow with the seconds in it, where music
 * has previous and next. [size]: its target.
 */
@Composable
fun SkipButton(forward: Boolean, seconds: Int, onClick: () -> Unit, size: Dp, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val label = stringResource(if (forward) R.string.nag_player_skip_forward else R.string.nag_player_skip_back, seconds)
    val icon = size * SKIP_ICON
    // the figures are a part of the drawing: they grow with it, not with the system's letters, which it could not hold
    val figures = with(LocalDensity.current) { (icon * SKIP_FIGURES).toSp() }
    Box(
        modifier
            .size(size)
            .pressScale(state.pressed, 0.92f)
            .focusRing(state, CircleShape)
            .background(stateBackground(state), CircleShape)
            .nagClickable(interaction, onClick, onClickLabel = label)
            .semantics { contentDescription = label }
            .testTag(if (forward) "skip-forward" else "skip-back"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (forward) NagIcons.Forward else NagIcons.Resume, contentDescription = null, tint = colors.text, modifier = Modifier.size(icon))
        Text(
            seconds.toString(),
            style = NagTheme.type.caption.copy(fontSize = figures, lineHeight = figures, fontWeight = FontWeight.Bold),
            color = colors.text,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
        HoverTooltip(state.hovered && !state.pressed, label, focused = state.focused && !state.pressed)
    }
}

/** The arrow's share of its target (40 dp in 56, the mockup's), and the figures' of the arrow. */
private const val SKIP_ICON = 0.72f
private const val SKIP_FIGURES = 0.25f

/**
 * 1.6.0 (Y9): the speed an episode plays at ("1×", lit when it is another), which opens the speeds a show's settings
 * have; the one chosen stays the show's, as one set with the keys does.
 */
@Composable
fun SpeedButton(speed: Float, onSpeed: (Float) -> Unit, size: Dp, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    val locale = LocalContext.current.resources.locale()
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shown = speedLabel(speed, locale)
    val label = stringResource(R.string.nag_player_speed, shown)
    val inputModes = LocalInputModeManager.current
    var open by remember { mutableStateOf(false) }
    var byKeys by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val target = NagTheme.type.label
    Box(
        modifier
            .size(size)
            .pressScale(state.pressed, 0.92f)
            .focusRing(state, CircleShape)
            .background(stateBackground(state, open), CircleShape)
            .nagClickable(
                interaction,
                {
                    byKeys = inputModes.inputMode == InputMode.Keyboard
                    open = true
                },
                role = Role.DropdownList,
                onClickLabel = label,
            )
            .semantics { contentDescription = label }
            .testTag("player-speed"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            shown,
            // "1,75×" in 48 dp: in dp, as the seconds beside it
            style = target.copy(fontSize = with(density) { SPEED_LETTERS.toSp() }, lineHeight = with(density) { SPEED_LETTERS.toSp() }, fontWeight = FontWeight.SemiBold),
            color = if (PlaybackRules.sameSpeed(speed, 1f)) colors.text else colors.accentText,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
        HoverTooltip(state.hovered && !state.pressed && !open, label, focused = state.focused && !state.pressed && !open)
        MenuPopup(
            visible = open,
            onDismiss = { open = false },
            entries = if (!open) emptyList() else PlaybackRules.SPEEDS.map { choice ->
                MenuEntry.Item(speedLabel(choice, locale), { onSpeed(choice) }, checked = PlaybackRules.sameSpeed(choice, speed))
            },
            offset = IntOffset(0, with(density) { size.roundToPx() }),
            minWidth = 120.dp,
            focusFirst = byKeys,
        )
    }
}

private val SPEED_LETTERS = 15.dp

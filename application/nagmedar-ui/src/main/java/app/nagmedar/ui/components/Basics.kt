package app.nagmedar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import app.nagmedar.ui.library.currentLocale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.input.ShortcutRegistry
import app.nagmedar.ui.theme.NagColors
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.SemiBoldPlus

/**
 * Round icon button with hover, press and focus states (1.1.0, Ebru: a circle, as a drop; square
 * before). Its size never drops below the touch or pointer target. A mouse resting on it shows its
 * name and, for a [shortcut], the keys (S-404).
 */
@Composable
fun NagIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    size: Dp = NagTheme.dimens.minTarget.coerceAtLeast(NagTheme.dimens.controlHeight),
    iconSize: Dp = NagTheme.dimens.icon,
    tint: Color = if (selected) NagTheme.colors.onSelection else NagTheme.colors.textSecondary,
    shortcut: ShortcutId? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = CircleShape
    val keys = shortcut?.let { ShortcutRegistry.chordLabel(it, LocalContext.current.resources) }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(state.pressed, 0.92f)
            .focusRing(state, shape)
            .background(stateBackground(state, selected), shape)
            .nagClickable(interaction, onClick, enabled = enabled, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = animateStateColor(if (enabled) tint else tint.copy(alpha = 0.4f), "iconTint"),
            modifier = Modifier.size(iconSize),
        )
        // 1.0.8 (Desktop Kit 2.8.0): it names itself to the keyboard's focus as well; inside a TooltipArea that one names it
        if (!LocalInTooltipArea.current) HoverTooltip(state.hovered && !state.pressed, contentDescription, keys, focused = state.focused && !state.pressed)
    }
}

/**
 * The play button of a row (podcast episodes, recordings): an accent-filled circle (1.1.0; a
 * rounded box before) with the play glyph on it, always drawn so, with or without hover, so it is found at a glance in a list
 * whose tap opens the item. The hit area is 48 dp by touch and 36 dp with a pointer; the box in
 * it is 6 dp smaller. 1.6.0: [icon] is what a press does (a pause where the row's item plays); not [filled], the circle is
 * its edge alone: in a list where the filled one tells the item that plays from the others (podcast episodes).
 */
@Composable
fun NagPlayButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector = NagIcons.Play,
    filled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = CircleShape
    val hit = dimens.minTarget.coerceAtLeast(36.dp)
    // with a mouse the hover and the press show at once (Desktop Kit 0.2.1)
    val fill by animateInteractionColor(
        when {
            !filled && state.pressed -> colors.pressed
            !filled && state.hovered -> colors.hover
            !filled -> colors.surfaceRaised.copy(alpha = 0f)
            state.pressed -> lerp(colors.accent, colors.onAccent, 0.24f)
            state.hovered -> lerp(colors.accent, colors.onAccent, 0.12f)
            else -> colors.accent
        },
    )
    Box(
        modifier = modifier
            .size(hit)
            .pressScale(state.pressed, 0.92f)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .nagClickable(interaction, onClick, enabled = enabled, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(hit - 6.dp).focusRing(state, shape).background(fill, shape)
                .then(if (filled) Modifier else Modifier.border(1.dp, colors.controlBorder, shape)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = contentDescription, tint = if (filled) colors.onAccent else colors.text, modifier = Modifier.size(dimens.icon))
        }
        if (!LocalInTooltipArea.current) HoverTooltip(state.hovered && !state.pressed, contentDescription, null, focused = state.focused && !state.pressed)
    }
}

/**
 * Text button. [primary] fills it with the accent colour, or with [fill] and [onFill] when a
 * state asks for its own (the success state's green button).
 *
 * 1.1.0 (Ebru): a pill, half its height round; the plain one has no fill of its own, only its edge,
 * so the page's paper shows through; a filled one's label is a weight heavier.
 */
@Composable
fun NagButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    enabled: Boolean = true,
    fill: Color? = null,
    onFill: Color? = null,
    /**
     * 1.0.8 (Desktop Kit 2.8.0, DeskMail's request 17): an action that takes something away (clear the history, forget
     * the library): its text, icon and edge in the danger colour, its hover and press in that colour too; never filled.
     */
    danger: Boolean = false,
    /**
     * 1.1.0 (Ebru): the answer of a question that takes something away for good (“… silinsin mi?” › Sil): filled with
     * the danger colour, as the primary answer is with the accent.
     */
    destructive: Boolean = false,
    /** 1.6.0: a plain button's edge where [NagColors.borderStrong] cannot be told from what is under it (a tinted card). */
    edge: Color? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = RoundedCornerShape(50)
    @Suppress("NAME_SHADOWING") val primary = (primary || destructive) && !danger
    val primaryFill = if (destructive) colors.danger else fill ?: colors.accent
    val primaryContent = if (destructive) onDanger(colors) else onFill ?: colors.onAccent
    // with a mouse the hover and the press show at once (Desktop Kit 0.2.1)
    val background by animateInteractionColor(
        when {
            // 1.0.8 (Desktop Kit 2.8.0): a button that cannot be pressed now has no fill of its own (a primary one keeps
            // a quiet one), tertiary text and a faint edge; at half strength it read as a pale enabled one
            !enabled -> if (primary) colors.hover else colors.surfaceRaised.copy(alpha = 0f)
            danger && state.pressed -> colors.danger.copy(alpha = 0.22f).compositeOver(colors.surfaceRaised)
            danger && state.hovered -> colors.danger.copy(alpha = 0.12f).compositeOver(colors.surfaceRaised)
            danger -> colors.surfaceRaised
            // the fill moves toward its text colour: darker on the dark themes, lighter on the light one
            primary && state.pressed -> lerp(primaryFill, primaryContent, 0.24f)
            primary && state.hovered -> lerp(primaryFill, primaryContent, 0.12f)
            primary -> primaryFill
            state.pressed -> colors.pressed
            state.hovered -> colors.hover
            else -> colors.surfaceRaised.copy(alpha = 0f)
        },
    )
    val content = when {
        !enabled -> colors.textTertiary
        danger -> colors.danger
        primary -> primaryContent
        else -> colors.text
    }
    // a pill's sides: room for the round ends
    val pad = if (dimens.minTarget >= 48.dp) 18.dp else 12.dp
    Row(
        modifier = modifier
            // by touch a 48 dp target either way (S-310)
            .defaultMinSize(minWidth = dimens.minTarget, minHeight = dimens.minTarget.coerceAtLeast(dimens.controlHeight))
            .pressScale(state.pressed)
            .focusRing(state, shape)
            .background(background, shape)
            .then(
                when {
                    !enabled -> Modifier.border(1.dp, colors.border, shape)
                    primary -> Modifier
                    else -> Modifier.border(1.dp, if (danger) colors.danger.copy(alpha = 0.6f) else edge ?: colors.borderStrong, shape)
                },
            )
            .nagClickable(interaction, onClick, enabled = enabled, role = Role.Button)
            .padding(start = if (icon != null) pad - 4.dp else pad, end = pad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size((dimens.icon - 4.dp).coerceAtLeast(15.dp)))
            Spacer(Modifier.width(dimens.gapS))
        }
        val label = NagTheme.type.label
        Text(text, style = if (primary && enabled) label.copy(fontWeight = SemiBoldPlus) else label, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 1.1.0: the label on the danger colour as a fill: near black on the dark themes' light coral, white on the light one's deep red. */
fun onDanger(colors: NagColors): Color = if (colors.isDark) Color(0xFF1A0A08) else Color.White

/** How faded a control is that cannot be used now. */
private const val DISABLED_ALPHA = 0.45f

/**
 * A section's caption in the sidebar and the settings. 1.1.0 (Ebru): the overline: small capitals in the reader's
 * locale ("KÜTÜPHANE", "İNDİRMELER"), a little air between them; read out, and found by tests, as it is written.
 */
@Composable
fun SectionCaption(text: String, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    Text(
        text = remember(text, locale) { text.uppercase(locale) },
        style = NagTheme.type.overline,
        color = NagTheme.colors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
    )
}

@Composable
fun HorizontalRule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(NagTheme.colors.border))
}

@Composable
fun VerticalRule(modifier: Modifier = Modifier) {
    Box(modifier.width(1.dp).background(NagTheme.colors.border))
}

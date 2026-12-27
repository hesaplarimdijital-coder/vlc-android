package app.nagmedar.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.theme.NagDimens
import app.nagmedar.ui.theme.NagMotion
import app.nagmedar.ui.theme.NagPalette
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.rememberNagHaptics

/**
 * Row of mutually exclusive options (theme, density, view mode); [fill], the options share the
 * row's width equally (the player panel's). Not [enabled], it shows its choice faded and takes none.
 *
 * 1.0.1: options that do not fit the width side by side go on as many lines as they need
 * ([segmentLines]), each line filling the width, and a label longer than the whole width wraps
 * onto a second line: no option is ever cut (a phone at 320 dp, One UI's largest font). By touch
 * another option picked ticks ([app.nagmedar.ui.theme.NagHaptics.tick], Desktop Kit 2.0).
 *
 * 1.6.0: with [squeeze], options that miss the width by a little (a 360 dp phone) stay on one line with less room beside
 * their labels ([TIGHT_PAD] at the least); only those that do not fit so either go on more lines.
 */
@Composable
fun <T> SegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fill: Boolean = false,
    enabled: Boolean = true,
    squeeze: Boolean = false,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val pad = if (squeeze) TIGHT_PAD else dimens.gapM
    // 1.1.0 (Ebru): a pill holding pills
    val outer = RoundedCornerShape(dimens.radiusPill)
    val gap = 2.dp
    val haptics = rememberNagHaptics()
    Layout(
        modifier = modifier
            .then(if (enabled) Modifier else Modifier.alpha(0.45f))
            .background(colors.surface, outer)
            .border(1.dp, colors.border, outer)
            .padding(2.dp)
            .selectableGroup(),
        content = {
            options.forEach { (value, label) ->
                val interaction = remember { MutableInteractionSource() }
                val state = interaction.collectState()
                val isSelected = value == selected
                val shape = RoundedCornerShape(dimens.radiusPill - 2.dp)
                Box(
                    modifier = Modifier
                        // by touch a 48 dp target either way (S-310)
                        .heightIn(min = dimens.minTarget.coerceAtLeast(dimens.controlHeight))
                        // squeezed, the least width is the measuring's below: it has to tell the label's own
                        .then(if (squeeze) Modifier else Modifier.widthIn(min = dimens.minTarget))
                        .pressScale(state.pressed)
                        .focusRing(state, shape)
                        .background(stateBackground(state, isSelected), shape)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .selectable(selected = isSelected, interactionSource = interaction, indication = null, enabled = enabled, role = Role.RadioButton) {
                            if (!isSelected) haptics.tick()
                            onSelect(value)
                        }
                        .padding(horizontal = pad),
                    contentAlignment = Alignment.Center,
                ) {
                    // as the kit has it, no "…": the options take more lines instead, and a label wider than the whole
                    // width wraps within its option
                    Text(
                        label,
                        style = NagTheme.type.label,
                        color = animateStateColor(if (isSelected) colors.onSelection else colors.textSecondary, "segmentLabel"),
                        maxLines = 2,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val bounded = constraints.hasBoundedWidth
        val labels = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val target = dimens.minTarget.roundToPx()
        val roomy = if (squeeze) labels.map { (it + 2 * (dimens.gapM - pad).roundToPx()).coerceAtLeast(target) } else labels
        val tight = labels.map { it.coerceAtLeast(target) }
        val squeezed = squeeze && bounded && segmentLines(roomy, constraints.maxWidth, gapPx).size > 1 &&
            segmentLines(tight, constraints.maxWidth, gapPx).size == 1
        val natural = if (squeezed) tight else roomy
        val lines = if (bounded) segmentLines(natural, constraints.maxWidth, gapPx) else listOf(natural.indices)
        val single = lines.size == 1
        // one line keeps the options' own widths (or shares the width, [fill]); more lines each fill the width
        val stretch = bounded && (!single || fill || squeezed)
        val widths = IntArray(measurables.size)
        for (line in lines) {
            val count = line.last - line.first + 1
            val room = if (bounded) constraints.maxWidth - gapPx * (count - 1) else 0
            when {
                !stretch -> line.forEach { widths[it] = minOf(natural[it], if (bounded) room else natural[it]) }
                // the width shared as a Row's weights share it: the pixels left over go to the first ones
                fill && single && (!squeezed || natural.max() <= room / count) -> line.forEachIndexed { n, i -> widths[i] = room / count + if (n < room % count) 1 else 0 }
                else -> {
                    // the width left over goes to the options of the line evenly; one alone wider than the width takes it all
                    val used = line.sumOf { natural[it] }
                    val extra = (room - used).coerceAtLeast(0)
                    line.forEachIndexed { n, i -> widths[i] = minOf(natural[i], room) + extra / count + if (n < extra % count) 1 else 0 }
                }
            }
        }
        val heights = lines.map { line -> line.maxOf { measurables[it].maxIntrinsicHeight(widths[it]) } }
        val placeables = measurables.mapIndexed { i, m ->
            val h = heights[lines.indexOfFirst { i in it }]
            m.measure(Constraints.fixed(widths[i], h))
        }
        val lineWidths = lines.map { line -> line.sumOf { widths[it] } + gapPx * (line.last - line.first) }
        val width = (lineWidths.maxOrNull() ?: 0).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (heights.sum() + gapPx * (lines.size - 1).coerceAtLeast(0)).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            var y = 0
            lines.forEachIndexed { l, line ->
                var x = 0
                line.forEach { i ->
                    placeables[i].placeRelative(x, y)
                    x += widths[i] + gapPx
                }
                y += heights[l] + gapPx
            }
        }
    }
}

/** The least room on either side of a squeezed option's label. */
private val TIGHT_PAD = 6.dp

/**
 * The options of a [SegmentedChoice] by line (1.0.1): in order, all on one line when they fit in
 * [maxWidth] with [gap] between them. Otherwise on as few lines as they need, as even as they fit
 * (four options two by two rather than three and one); an option wider than [maxWidth] on a line
 * of its own.
 */
internal fun segmentLines(widths: List<Int>, maxWidth: Int, gap: Int): List<IntRange> {
    if (widths.isEmpty()) return emptyList()
    val greedy = mutableListOf<IntRange>()
    var start = 0
    var used = widths[0]
    for (i in 1 until widths.size) {
        if (used + gap + widths[i] <= maxWidth) {
            used += gap + widths[i]
        } else {
            greedy += start until i
            start = i
            used = widths[i]
        }
    }
    greedy += start until widths.size
    if (greedy.size == 1) return greedy
    // the same number of lines, the options shared out evenly, where each line still fits
    val perLine = (widths.size + greedy.size - 1) / greedy.size
    val even = widths.indices.chunked(perLine).map { it.first()..it.last() }
    val fits = even.size == greedy.size && even.all { line -> line.sumOf { widths[it] } + gap * (line.last - line.first) <= maxWidth }
    return if (fits) even else greedy
}

/**
 * Colour swatches for the accent choice. More colours than fit the width (a phone's, with touch
 * targets) go on to a second line (Desktop Kit 2.1). 1.1.0: a swatch of [marks] carries its sign while
 * it is not chosen (the playing album's: a note).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SwatchChoice(
    options: List<Triple<T, Color, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<T, ImageVector> = emptyMap(),
) {
    val colors = NagTheme.colors
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        options.forEach { (value, swatch, label) ->
            val interaction = remember { MutableInteractionSource() }
            val state = interaction.collectState()
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .size(NagTheme.dimens.minTarget.coerceAtLeast(32.dp))
                    .focusRing(state, CircleShape)
                    .background(stateBackground(state), CircleShape) // hover and press: a halo around the swatch
                    .pointerHoverIcon(PointerIcon.Hand)
                    .semantics { contentDescription = label }
                    .selectable(selected = isSelected, interactionSource = interaction, indication = null, role = Role.RadioButton) {
                        onSelect(value)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .background(swatch, CircleShape)
                        .border(if (isSelected) 2.dp else 1.dp, if (isSelected) colors.text else colors.borderStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val mark = marks[value]
                    if (isSelected) {
                        Icon(NagIcons.Check, contentDescription = null, tint = NagPalette.onSwatch, modifier = Modifier.size(14.dp))
                    } else if (mark != null) {
                        Icon(mark, contentDescription = null, tint = NagPalette.onSwatch, modifier = Modifier.size(14.dp))
                    }
                }
                // a colour has no words: a resting mouse brings its name (S-404), and the keyboard's focus (1.0.8)
                HoverTooltip(state.hovered && !state.pressed, label, focused = state.focused && !state.pressed)
            }
        }
    }
}

/**
 * Label and control on one settings line. When the control leaves the label less room than the
 * label needs, up to [MinLabelWidth] (a phone), the control goes under its label instead of
 * squeezing it; a short label keeps a wide control beside it (Desktop Kit 0.2.0).
 *
 * 1.0.8 (Desktop Kit 2.8.0, DeskMail's request 17): with [onClick] the whole line is one button that opens something (a
 * page of its own): a chevron ends it, after [control] if there is one (a value), and hover, press and the focus ring
 * reach a little past its edges, so its text stays in the column of the lines around it. The control may be left out.
 *
 * 1.6.0 (Y12): a row says no more than its title, its control and one short [subtitle] (its state). What needs
 * explaining is [info]: an ⓘ ([InfoButton]) on the line opens it under the row, closed at first. With the control beside
 * the label the ⓘ follows the label; with the control under it (a phone) the ⓘ ends the label's line. The ⓘ alone sends no
 * control under its label: the label gives it the room, on one line more if need be. [labelMin]: the
 * room a long label (its [subtitle] wraps) must have for the control to stay beside it.
 */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    info: String? = null,
    labelMin: Dp = MinLabelWidth,
    control: @Composable () -> Unit = {},
) {
    if (info == null) {
        SettingLine(title, modifier, subtitle, onClick, explain = null, labelMin, control = control)
    } else {
        var open by rememberSaveable { mutableStateOf(false) }
        val gap = NagTheme.dimens.gapS
        Column(modifier) {
            SettingLine(title, Modifier, subtitle, onClick, explain = { InfoButton(title, open, { open = !open }) }, labelMin, control = control)
            if (open) InfoText(info, Modifier.padding(bottom = gap))
        }
    }
}

/** The line of a [SettingRow]; [explain] is its ⓘ. */
@Composable
private fun SettingLine(
    title: String,
    modifier: Modifier,
    subtitle: String?,
    onClick: (() -> Unit)?,
    explain: (@Composable () -> Unit)?,
    labelMin: Dp,
    control: @Composable () -> Unit,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val tint = animateStateColor(stateBackground(state), "settingRow")
    val reach = dimens.gapS
    val radius = dimens.radiusControl
    val ring = colors.focusRing
    val clickable = if (onClick == null) Modifier else Modifier
        // the tint and the focus ring reach past the line's edges: its text keeps the column of the lines around it
        .drawBehind {
            val out = reach.toPx()
            val corner = CornerRadius(radius.toPx())
            if (tint.alpha > 0f) drawRoundRect(tint, topLeft = Offset(-out, 0f), size = Size(size.width + 2 * out, size.height), cornerRadius = corner)
            if (state.focused) {
                drawRoundRect(ring, topLeft = Offset(-out, 0f), size = Size(size.width + 2 * out, size.height), cornerRadius = corner, style = Stroke(2.dp.toPx()))
            }
        }
        .nagClickable(interaction, onClick)
    // the ⓘ is taller than a line of text: its line needs less room above and below it
    val vertical = if (explain == null) dimens.gapS else dimens.gapXs
    Layout(
        modifier = modifier.then(clickable).heightIn(min = if (onClick != null) dimens.minTarget else 0.dp).padding(vertical = vertical),
        content = {
            Column {
                Text(title, style = NagTheme.type.bodyStrong, color = colors.text)
                if (subtitle != null) Text(subtitle, style = NagTheme.type.labelSmall, color = colors.textTertiary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                control()
                if (onClick != null) {
                    Spacer(Modifier.width(dimens.gapXs))
                    Icon(NagIcons.ChevronRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(dimens.icon))
                }
            }
            if (explain != null) explain()
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val control = measurables[1].measure(loose)
        val info = measurables.getOrNull(2)?.measure(loose)
        val infoWidth = info?.width ?: 0
        val infoHeight = info?.height ?: 0
        // the ⓘ's target reaches past its sign: that much of the space before the control is there already
        val gap = if (info == null) dimens.gapL.roundToPx() else (dimens.gapL.roundToPx() - (infoWidth - INFO_SIGN.roundToPx()) / 2).coerceAtLeast(0)
        val room = if (constraints.hasBoundedWidth) constraints.maxWidth - control.width - gap - infoWidth else Constraints.Infinity
        // the ⓘ's room comes off the label's, not the control's, but never so much that a word breaks
        val least = if (info == null) labelMin.roundToPx() else maxOf(labelMin.roundToPx() - infoWidth, measurables[0].minIntrinsicWidth(Constraints.Infinity))
        val needed = minOf(measurables[0].maxIntrinsicWidth(Constraints.Infinity), least)
        // the ⓘ's sign, not its target, lines up with the edge of what is under it
        val overhang = dimens.infoOverhang.roundToPx()
        if (room >= needed) {
            val label = measurables[0].measure(loose.copy(maxWidth = room))
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else label.width + infoWidth + gap + control.width
            val height = maxOf(label.height, control.height, infoHeight).coerceAtLeast(constraints.minHeight)
            layout(width, height) {
                label.placeRelative(0, (height - label.height) / 2)
                control.placeRelative(width - control.width, (height - control.height) / 2)
                // after the label it explains; on a line without a control at the line's end
                info?.placeRelative(if (control.width > 0) label.width else width - infoWidth + overhang, (height - infoHeight) / 2)
            }
        } else {
            val labelMax = if (info != null && constraints.hasBoundedWidth) (constraints.maxWidth - infoWidth + overhang).coerceAtLeast(0) else loose.maxWidth
            val label = measurables[0].measure(loose.copy(maxWidth = labelMax))
            val top = maxOf(label.height, infoHeight)
            // the room the ⓘ takes under the label counts as the space before the control
            val between = if (control.height == 0) 0 else (dimens.gapS.roundToPx() - (top - label.height) / 2).coerceAtLeast(0)
            val width = if (info != null && constraints.hasBoundedWidth) {
                constraints.maxWidth
            } else {
                maxOf(label.width, control.width).coerceIn(constraints.minWidth, constraints.maxWidth)
            }
            layout(width, top + between + control.height) {
                label.placeRelative(0, (top - label.height) / 2)
                info?.placeRelative(width - infoWidth + overhang, (top - infoHeight) / 2)
                control.placeRelative(0, top + between)
            }
        }
    }
}

/**
 * How far an ⓘ's target reaches past the line's end, so that its 20 dp sign ends about where the lines around it do:
 * more for a finger's target than for a pointer's.
 */
internal val NagDimens.infoOverhang: Dp get() = ((minTarget.coerceAtLeast(controlHeight) - INFO_SIGN) / 2 - 2.dp).coerceAtLeast(0.dp)

/** The narrowest a setting's label may get beside its control. */
private val MinLabelWidth = 160.dp

/**
 * On/off switch with its label; the whole row toggles it (the states' "Resume automatically"). By
 * touch it vibrates as it turns on or off ([app.nagmedar.ui.theme.NagHaptics.toggle], Desktop Kit 2.0).
 */
@Composable
fun NagSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = RoundedCornerShape(dimens.radiusControl)
    val haptics = rememberNagHaptics()
    Row(
        modifier = modifier
            .heightIn(min = dimens.minTarget.coerceAtLeast(dimens.controlHeight))
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction, enabled)
            // 1.0.3: a sheet or a page opened from here gives the keyboard focus back to it
            .focusMemory()
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
            ) { on ->
                haptics.toggle(on)
                onCheckedChange(on)
            }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SwitchTrack(checked)
        Spacer(Modifier.width(10.dp))
        Text(label, style = NagTheme.type.body, color = if (enabled) colors.text else colors.textTertiary, maxLines = 2)
    }
}

/**
 * The switch's track and thumb, drawn on their own: [NagSwitch] beside its label, and (1.0.3, Desktop Kit 2.3)
 * at the end of a sheet's on/off row, which is the switch for a screen reader and flips it ([SheetActionRow]).
 */
@Composable
internal fun SwitchTrack(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    // the thumb's spring stops half a pixel from its end (Desktop Kit 2.3): without a threshold it ran on unseen to a
    // hundredth of a dp
    val halfPixel = with(LocalDensity.current) { NagMotion.PIXEL.toDp() }
    // 1.1.0 (Ebru): a pill of 52 × 32 dp by touch (40 × 24 with a pointer); off, an input's edge round an empty track
    // (3:1 to the page, 1.0.8) and a small thumb in its colour; on, the accent filled with a large thumb on it
    val touch = NagTheme.dimens.minTarget >= 48.dp
    val width = if (touch) 52.dp else 40.dp
    val height = if (touch) 32.dp else 24.dp
    val large = if (touch) 24.dp else 18.dp
    val small = if (touch) 16.dp else 12.dp
    val inset = (height - large) / 2
    // the thumb moves in the layout phase and grows in the draw phase: its spring does not recompose the switch frame by frame
    val centre = animateDpAsState(if (checked) width - inset - large / 2 else height / 2, NagTheme.motion.fastSpatial(halfPixel), label = "switchThumb")
    val scale = animateFloatAsState(if (checked) 1f else small / large, NagTheme.motion.fastSpatial(), label = "switchThumbSize")
    val pill = RoundedCornerShape(50)
    Box(
        modifier
            .size(width = width, height = height)
            .background(animateStateColor(if (checked) colors.accent else colors.accent.copy(alpha = 0f), "switchTrack"), pill)
            .border(2.dp, animateStateColor(if (checked) colors.accent else colors.controlBorder, "switchEdge"), pill),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset { IntOffset((centre.value - large / 2).roundToPx(), 0) }
                .size(large)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .background(animateStateColor(if (checked) colors.onAccent else colors.controlBorder, "switchThumbColor"), CircleShape),
        )
    }
}

/**
 * A box to tick with its label; the whole row ticks it (S-603: "Save for this file"). By touch it
 * vibrates as it is ticked or cleared ([app.nagmedar.ui.theme.NagHaptics.toggle], Desktop Kit 2.0).
 */
@Composable
fun NagCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = RoundedCornerShape(dimens.radiusControl)
    val haptics = rememberNagHaptics()
    Row(
        modifier = modifier
            .heightIn(min = dimens.minTarget.coerceAtLeast(28.dp))
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction, enabled)
            .focusMemory()
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
            ) { on ->
                haptics.toggle(on)
                onCheckedChange(on)
            }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckBox(on = checked)
        Spacer(Modifier.width(8.dp))
        Text(label, style = NagTheme.type.label, color = if (enabled) colors.text else colors.textTertiary, maxLines = 2)
    }
}

/**
 * 1.0.8 (Desktop Kit 2.8.0): a check box without a label: on, off or [ToggleableState.Indeterminate] (a dash: some of
 * the rows), a table's in a finger's select mode. A null [onClick] draws it without handling clicks (the row around it
 * toggles it); with one it is a finger's target of its own.
 */
@Composable
fun NagCheckMark(state: ToggleableState, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val interactionState = interaction.collectState()
    val halo = RoundedCornerShape(dimens.radiusControl)
    Box(
        modifier
            .size(if (onClick != null) dimens.minTarget.coerceAtLeast(28.dp) else 24.dp)
            .then(
                if (onClick == null) Modifier else Modifier
                    .focusRing(interactionState, halo)
                    .background(stateBackground(interactionState), halo)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .hoverable(interaction)
                    .focusMemory()
                    .triStateToggleable(state, interaction, indication = null, role = Role.Checkbox, onClick = onClick),
            ),
        contentAlignment = Alignment.Center,
    ) {
        CheckBox(on = state != ToggleableState.Off, dash = state == ToggleableState.Indeterminate)
    }
}

/**
 * The box of [NagCheckbox] and [NagCheckMark]: filled with the accent and ticked (or a dash) when on. 1.1.0 (Ebru):
 * 22 dp by touch (18 with a pointer), its corners rounder and its edge an input's (3:1 to the page).
 */
@Composable
private fun CheckBox(on: Boolean, dash: Boolean = false) {
    val colors = NagTheme.colors
    val touch = NagTheme.dimens.minTarget >= 48.dp
    val size = if (touch) 22.dp else 18.dp
    val box = RoundedCornerShape(if (touch) 6.dp else 5.dp)
    Box(
        Modifier
            .size(size)
            .background(animateStateColor(if (on) colors.accent else colors.accent.copy(alpha = 0f), "checkFill"), box)
            .border(2.dp, animateStateColor(if (on) colors.accent else colors.controlBorder, "checkBorder"), box),
        contentAlignment = Alignment.Center,
    ) {
        if (on) Icon(if (dash) NagIcons.Minus else NagIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(size - 6.dp))
    }
}

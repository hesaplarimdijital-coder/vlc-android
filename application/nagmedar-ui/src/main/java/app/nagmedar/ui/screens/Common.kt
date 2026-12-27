package app.nagmedar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.nagmedar.ui.shell.LocalNavKind
import app.nagmedar.ui.shell.NavKind
import app.nagmedar.ui.theme.NagTheme

/**
 * Title row of a screen. In the sidebar layout the menu bar carries no page title, so the
 * screen shows it here; on smaller windows the top bar already shows it and only [actions] remain.
 * On a phone a header with neither a subtitle nor actions takes no room at all (Desktop Kit 0.1.3).
 */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    /** 1.1.0 (Ebru): the title as the page's masthead, large in Bodoni's italic (the Music page, under its band). */
    masthead: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val dimens = NagTheme.dimens
    val navKind = LocalNavKind.current
    val showTitle = navKind == NavKind.Sidebar
    val vertical = if (navKind == NavKind.BottomBar && subtitle == null) {
        Modifier.verticalPaddingUnlessEmpty(dimens.gapS)
    } else {
        Modifier.padding(top = if (showTitle) dimens.gapL else dimens.gapS, bottom = dimens.gapS)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = dimens.pagePadding, end = dimens.pagePadding)
            .then(vertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showTitle) {
            Text(title, style = if (masthead) NagTheme.type.masthead else NagTheme.type.display, color = NagTheme.colors.text, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
            if (subtitle != null) Spacer(Modifier.width(dimens.gapS))
        }
        // the actions keep their room; a long subtitle is cut short instead
        if (subtitle != null) {
            Text(
                subtitle,
                style = if (showTitle) NagTheme.type.body else NagTheme.type.labelSmall,
                color = NagTheme.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.gapXs), content = actions)
    }
}

/** [padding] above and below what is in it, and no room at all when it is empty (a phone's header without actions). */
private fun Modifier.verticalPaddingUnlessEmpty(padding: Dp): Modifier = layout { measurable, constraints ->
    val pad = padding.roundToPx()
    val inner = constraints.copy(
        minHeight = (constraints.minHeight - 2 * pad).coerceAtLeast(0),
        maxHeight = if (constraints.hasBoundedHeight) (constraints.maxHeight - 2 * pad).coerceAtLeast(0) else constraints.maxHeight,
    )
    val placeable = measurable.measure(inner)
    val height = if (placeable.height == 0) 0 else placeable.height + 2 * pad
    layout(placeable.width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) { placeable.placeRelative(0, pad) }
}

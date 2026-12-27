package app.nagmedar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.theme.NagTheme

/**
 * 1.6.0 (Y12): the ⓘ of a setting whose explanation is not written on its row: a finger's target that opens the text in
 * place and closes it again. [title] is what it explains, for the reader and the pointer's tooltip; whether the text is
 * shown is said as the button's state. [SettingRow] and the settings cards place it.
 */
@Composable
internal fun InfoButton(title: String, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val state = stringResource(if (open) R.string.nag_explain_shown else R.string.nag_explain_hidden)
    NagIconButton(
        NagIcons.Info,
        stringResource(R.string.nag_explain, title),
        onToggle,
        modifier = modifier.testTag(INFO_BUTTON_TAG).semantics {
            stateDescription = state
            if (open) collapse { onToggle(); true } else expand { onToggle(); true }
        },
        iconSize = INFO_SIGN,
    )
}

/** 1.6.0: the explanation an [InfoButton] opened, in its own quiet box under the line it belongs to. */
@Composable
internal fun InfoText(text: String, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    Text(
        text,
        style = NagTheme.type.labelSmall,
        color = colors.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceRaised, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(INFO_TEXT_TAG),
    )
}

/** An ⓘ's sign, inside its target. */
internal val INFO_SIGN = 20.dp

/** The test tags of an [InfoButton] and of the text it opens. */
internal const val INFO_BUTTON_TAG = "explain"
internal const val INFO_TEXT_TAG = "explanation"

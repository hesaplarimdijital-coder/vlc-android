package app.nagmedar.ui.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.nagmedar.audio.SignalPath
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.AbTest
import app.nagmedar.ui.audio.AbTestState
import app.nagmedar.ui.audio.MusicEngineAccess
import app.nagmedar.ui.audio.PathStages
import app.nagmedar.ui.audio.latency.LatencyCenter
import app.nagmedar.ui.audio.reasonLabel
import app.nagmedar.ui.audio.signalPathRows
import app.nagmedar.ui.components.DialogCard
import app.nagmedar.ui.components.DialogFrame
import app.nagmedar.ui.components.NagDialog
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.StatusLine
import app.nagmedar.ui.theme.NagTheme

/**
 * 1.6.0: "Sinyal yolu" over the phone's player, opened by its format: the stages the panel of a wide window has as a
 * view of its own ([InspectorTabs.SIGNAL]), from the file to the output.
 */
@Composable
internal fun SignalPathDialog(path: SignalPath, onDismiss: () -> Unit) {
    val applied by LatencyCenter.applied.collectAsState()
    NagDialog(onDismissRequest = onDismiss) {
        DialogFrame(onDismiss) {
            SignalPathSurface(
                path,
                MusicEngineAccess.controller?.outputDevice,
                blind = AbTest.state.phase == AbTestState.Phase.Blind,
                outputLatencyMs = applied?.delayMs ?: 0,
            )
        }
    }
}

@Composable
internal fun SignalPathSurface(path: SignalPath, outputDevice: String?, blind: Boolean = false, outputLatencyMs: Int = 0) {
    DialogCard(stringResource(R.string.nag_sp_title), Modifier.testTag("signal-path-dialog")) {
        // with the largest text it scrolls
        Column(
            Modifier.heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.6f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(NagTheme.dimens.gapS),
        ) {
            if (path.bitPerfect) StatusLine(stringResource(R.string.nag_sp_bit_perfect), StateTone.Success)
            PathStages(signalPathRows(path, outputDevice, blind, outputLatencyMs))
            if (!path.bitPerfect) {
                Text(stringResource(R.string.nag_sp_because, reasonLabel(path.reason)), style = NagTheme.type.labelSmall, color = NagTheme.colors.textSecondary)
            }
        }
    }
}

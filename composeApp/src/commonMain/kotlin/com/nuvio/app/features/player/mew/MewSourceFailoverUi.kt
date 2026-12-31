package com.nuvio.app.features.player

// Mew: "Sources" on the playback error screen, so another link can be picked without
// leaving the player (it was only reachable through More controls).

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvioTypeScale
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.compose_player_sources
import org.jetbrains.compose.resources.stringResource

/** Opens the Sources panel from the error screen; null when the title has no source list. */
internal fun PlayerScreenRuntime.mewErrorSourcesAction(): (() -> Unit)? {
    if (activeVideoId == null) return null
    return {
        mewSourceFailover.job?.cancel()
        errorMessage = null
        openSourcesPanel()
    }
}

@Composable
internal fun MewErrorSourcesButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .widthIn(min = 180.dp, max = 260.dp)
            .clickable(onClick = onClick),
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
    ) {
        Text(
            text = stringResource(Res.string.compose_player_sources),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            style = MaterialTheme.nuvioTypeScale.bodyLg.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

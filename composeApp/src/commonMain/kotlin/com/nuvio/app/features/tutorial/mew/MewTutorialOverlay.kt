package com.nuvio.app.features.tutorial

// Mew: full-screen guided-tour overlay. Pure UI: the host resolves the copy, the icon
// and the actions, so the overlay renders in a host test without resource loading.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.PlatformBackHandler
import com.nuvio.app.core.ui.nuvio

/** Title and body of one tour stop. */
internal data class MewTutorialStepCopy(val title: String, val body: String)

/** Every label the overlay shows; the host localizes them. */
internal data class MewTutorialLabels(
    val skip: String,
    val back: String,
    val next: String,
    val done: String,
    val progress: String,
)

/**
 * The tour on screen: dimmed app behind a centered Mew card with the step icon, copy,
 * progress dots, Back/Skip text actions and the primary Next/Done button.
 * Back is hidden on the first step; system back goes one step back, or skips on the first.
 */
@Composable
internal fun MewTutorialOverlay(
    state: MewTutorialState,
    stepCopy: MewTutorialStepCopy,
    labels: MewTutorialLabels,
    icon: Painter?,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isActive) return
    val tokens = MaterialTheme.nuvio
    PlatformBackHandler(enabled = true) {
        if (state.stepIndex > 0) onBack() else onSkip()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        tokens.colors.background.copy(alpha = 0.96f),
                        tokens.colors.surface.copy(alpha = 0.98f),
                    ),
                ),
            )
            // Keep taps from reaching the screen behind the tour; buttons still get theirs.
            .pointerInput(Unit) { detectTapGestures { } }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                Surface(
                    modifier = Modifier.size(88.dp),
                    shape = CircleShape,
                    color = tokens.colors.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.colors.borderSubtle),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = icon,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Text(
                text = stepCopy.title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stepCopy.body,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = labels.progress
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(state.stepCount) { index ->
                    val current = index == state.stepIndex
                    Box(
                        modifier = Modifier
                            .size(if (current) 10.dp else 8.dp)
                            .background(
                                color = if (current) tokens.colors.accent else tokens.colors.borderStrong,
                                shape = CircleShape,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.stepIndex > 0) {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(text = labels.back, color = tokens.colors.textSecondary)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(text = labels.skip, color = tokens.colors.textSecondary)
                }
            }
            Spacer(Modifier.height(8.dp))
            NuvioPrimaryButton(
                text = if (state.isLastStep) labels.done else labels.next,
                onClick = onNext,
            )
        }
    }
}

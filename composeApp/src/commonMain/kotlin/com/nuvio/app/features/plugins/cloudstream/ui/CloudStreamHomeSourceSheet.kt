package com.nuvio.app.features.plugins.cloudstream.ui

// Mew: the Home "Browse source" sheet. Same hub items/overlays as Settings, with a
// fixed header, tabs and bottom pills (Add repository / Manage).

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioModalBottomSheet
import com.nuvio.app.core.ui.PlatformBackHandler
import com.nuvio.app.core.ui.dismissNuvioBottomSheet
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioSafeBottomPadding
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubRoute
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubTab
import kotlinx.coroutines.launch

internal const val CLOUDSTREAM_HOME_SHEET_TAG = "cloudstream_home_source_sheet"
internal const val CLOUDSTREAM_HOME_SHEET_MANAGE_TAG = "cloudstream_home_sheet_manage"
internal const val CLOUDSTREAM_HOME_SHEET_ADD_TAG = "cloudstream_home_sheet_add_repository"
internal const val CLOUDSTREAM_HOME_SHEET_CLOSE_TAG = "cloudstream_home_sheet_close"
internal const val CLOUDSTREAM_HOME_SHEET_BACK_TAG = "cloudstream_home_sheet_back"

// Shared Nuvio sheet/clipboard APIs; same as the rest of the app.
@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CloudStreamHomeSourceSheet(
    onDismiss: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    controller: CloudStreamHubController = CloudStreamHubController.home,
) {
    val model = rememberCloudStreamHubModel(controller)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val close: () -> Unit = { scope.launch { dismissNuvioBottomSheet(sheetState) { currentOnDismiss() } } }

    DisposableEffect(controller) {
        controller.onHostVisible()
        controller.onHomeSourceChosen = { close() }
        controller.onOpenSettings = currentOnOpenSettings?.let { open -> { close(); open() } }
        onDispose {
            controller.onHostHidden()
            controller.onHomeSourceChosen = null
            controller.onOpenSettings = null
            controller.routeStack.clear()
            controller.modal = null
        }
    }

    NuvioModalBottomSheet(
        onDismissRequest = close,
        sheetState = sheetState,
        fullHeight = true,
        scrollContent = false,
    ) {
        PlatformBackHandler(enabled = controller.routeStack.isNotEmpty()) { controller.back() }
        CloudStreamHomeSourceSheetContent(
            model = model,
            controller = controller,
            onClose = close,
            modifier = Modifier.fillMaxHeight(0.92f),
        )
    }
    CloudStreamHubOverlays(model, controller)
}

/**
 * The sheet body: header, tabs, hub list and bottom pills. Stateless apart from the
 * list scroll, so it renders the same in the sheet and in screenshot tests.
 */
@Composable
internal fun CloudStreamHomeSourceSheetContent(
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = model.copy
    val route = controller.route
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CLOUDSTREAM_HOME_SHEET_TAG),
    ) {
        SheetHeader(
            title = copy.sheetTitle,
            subtitle = copy.activeSubtitle(model.activeHomeLabel),
            showBack = route != CloudStreamHubRoute.Main,
            copy = copy,
            onBack = { controller.back() },
            onTune = { controller.modal = CloudStreamHubModal.Advanced },
            onClose = onClose,
        )
        if (route == CloudStreamHubRoute.Main) {
            CloudStreamSegmentedTabs(
                labels = cloudStreamHubTabLabels(copy),
                selectedIndex = controller.tab.ordinal,
                onSelect = { controller.openTab(CloudStreamHubTab.entries[it]) },
            )
            Spacer(Modifier.height(12.dp))
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val listState = rememberLazyListState()
            LaunchedEffect(controller.tab, route) { listState.scrollToItem(0) }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().testTag(CLOUDSTREAM_HUB_LIST_TAG),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                cloudStreamHubItems(model, controller, route, includeTabs = false)
            }
            CloudStreamHubMessageSlot(controller, copy, Modifier.align(Alignment.BottomCenter))
        }
        if (route == CloudStreamHubRoute.Main && controller.tab == CloudStreamHubTab.Home) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CloudStreamHubHorizontalPadding)
                    .padding(top = 8.dp, bottom = nuvioSafeBottomPadding(12.dp)),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CloudStreamPillButton(
                    text = copy.addRepository,
                    icon = Icons.Rounded.Add,
                    onClick = { controller.openAddRepository() },
                    modifier = Modifier.weight(1f),
                    testTag = CLOUDSTREAM_HOME_SHEET_ADD_TAG,
                )
                CloudStreamPillButton(
                    text = copy.manage,
                    icon = Icons.Rounded.Extension,
                    primary = false,
                    onClick = { controller.openTab(CloudStreamHubTab.Extensions) },
                    modifier = Modifier.weight(1f),
                    testTag = CLOUDSTREAM_HOME_SHEET_MANAGE_TAG,
                )
            }
        } else {
            Spacer(Modifier.height(nuvioSafeBottomPadding(8.dp)))
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String,
    showBack: Boolean,
    copy: CloudStreamHubCopy,
    onBack: () -> Unit,
    onTune: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            IconButton(onClick = onBack, modifier = Modifier.testTag(CLOUDSTREAM_HOME_SHEET_BACK_TAG)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = copy.back)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.nuvio.colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.nuvio.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CloudStreamTuneButton(copy, onTune)
        IconButton(onClick = onClose, modifier = Modifier.testTag(CLOUDSTREAM_HOME_SHEET_CLOSE_TAG)) {
            Icon(Icons.Rounded.Close, contentDescription = copy.close)
        }
    }
}

/** Shows the controller's transient message (with Undo/Retry) inside a visible hub host. */
@Composable
internal fun CloudStreamHubMessageSlot(
    controller: CloudStreamHubController,
    copy: CloudStreamHubCopy,
    modifier: Modifier = Modifier,
) {
    val message = controller.message ?: return
    CloudStreamHubMessageBar(
        message = message,
        onAction = { controller.runMessageAction(message) },
        onDismiss = { controller.dismissMessage() },
        dismissLabel = copy.close,
        modifier = modifier,
    )
}

/**
 * Lays [content] out full size and floats the hub message bar over its bottom edge.
 *
 * The content keeps `propagateMinConstraints` (Settings pages expect the full-size
 * minimum), but the message bar is a sibling in an outer Box so it is measured at its
 * own height. Putting it in the propagating Box stretched the translucent bar over the
 * whole screen, which looked like a scrim dimming everything behind the message.
 */
@Composable
internal fun CloudStreamHubMessageHost(
    controller: CloudStreamHubController,
    copy: CloudStreamHubCopy,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), propagateMinConstraints = true) {
            content()
        }
        CloudStreamHubMessageSlot(
            controller = controller,
            copy = copy,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding),
        )
    }
}

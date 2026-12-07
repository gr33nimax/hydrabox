package io.hydrabox.ui.app

import io.hydrabox.ui.design.tvFocusOutline
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hydrabox.core.projection.Notice
import io.hydrabox.core.projection.ScreenState
import io.hydrabox.core.projection.SubscriptionSummary
import io.hydrabox.ui.app.resources.*
import io.hydrabox.ui.app.resources.Res
import io.hydrabox.ui.design.ActionRow
import io.hydrabox.ui.design.ConfirmDialog
import io.hydrabox.ui.design.EmptyState
import io.hydrabox.ui.design.HydraField
import io.hydrabox.ui.design.HydraIcons
import io.hydrabox.ui.design.PrimaryAction
import io.hydrabox.ui.design.QrDialog
import io.hydrabox.ui.design.QuotaMeter
import io.hydrabox.ui.design.SecondaryAction
import io.hydrabox.ui.design.UiTokens
import io.hydrabox.ui.design.WarningStrip
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun SourcesScreen(
    state: ScreenState,
    actions: AppActions,
    onOpenServers: () -> Unit,
    adding: Boolean,
    onOpenAdd: () -> Unit,
    onCloseAdd: () -> Unit,
    snackbar: SnackbarHostState? = null,
) {
    var pendingRemoval by remember { mutableStateOf<SubscriptionSummary?>(null) }
    var editing by remember { mutableStateOf<SubscriptionSummary?>(null) }
    var sharing by remember { mutableStateOf<SubscriptionSummary?>(null) }
    var inspectingIds by remember { mutableStateOf<SubscriptionSummary?>(null) }
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 1.25f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        if (state.sources.size > 1) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SecondaryAction(
                    label = stringResource(Res.string.sources_refresh_all),
                    enabled = !state.busy.source,
                    onClick = { state.sources.forEach { actions.onRefreshSource(it.id) } },
                )
            }
        }
        if (state.sources.isEmpty()) {
            EmptyState(
                icon = HydraIcons.Subscription,
                title = stringResource(Res.string.sources_empty_title),
                body = stringResource(Res.string.sources_empty_body),
                primaryLabel = stringResource(Res.string.action_add_subscription),
                onPrimary = onOpenAdd,
            )
        } else {
            state.sources.forEach { source ->
                SourceCard(
                    source = source,
                    busy = state.busy.source,
                    snackbar = snackbar,
                    onOpenServers = onOpenServers,
                    onRefresh = { actions.onRefreshSource(source.id) },
                    onEdit = { editing = source },
                    onInspectIds = { inspectingIds = source },
                    onRemove = { pendingRemoval = source },
                    onToggle = { enabled -> actions.onSetSourceEnabled(source.id, enabled) },
                    onRefreshUsage = { actions.onRefreshUsage(source.id) },
                    onShare = { sharing = source },
                )
            }
        }
        Spacer(Modifier.height(80.dp))
    }
    if (adding) AddSourceSheet(state, actions, onCloseAdd)
    pendingRemoval?.let { source ->
        ConfirmDialog(
            title = stringResource(Res.string.sources_remove_title),
            body = stringResource(Res.string.sources_remove_body),
            confirmLabel = stringResource(Res.string.action_remove),
            dismissLabel = stringResource(Res.string.action_cancel),
            destructive = true,
            onConfirm = {
                actions.onRemoveSource(source.id)
                pendingRemoval = null
            },
            onDismiss = { pendingRemoval = null },
        )
    }
    editing?.let { source -> EditSourceDialog(source, state, actions) { editing = null } }
    sharing?.let { source ->
        source.link?.let { link ->
            QrDialog(
                title = source.name,
                text = link,
                dismissLabel = stringResource(Res.string.action_close),
                onDismiss = { sharing = null },
            )
        }
    }
    inspectingIds?.let { source ->
        AlertDialog(
            onDismissRequest = { inspectingIds = null },
            title = { Text(stringResource(Res.string.sources_identifiers)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
                    source.identifiers.forEach { identifier ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                identifier.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                identifier.value,
                                style = UiTokens.figures(MaterialTheme.typography.bodySmall),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingIds = null }, modifier = Modifier.tvFocusOutline()) {
                    Text(stringResource(Res.string.action_close))
                }
            },
            shape = MaterialTheme.shapes.extraLarge,
        )
    }
}

@Composable
private fun SourceCard(
    source: SubscriptionSummary,
    busy: Boolean,
    snackbar: SnackbarHostState?,
    onOpenServers: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
    onInspectIds: () -> Unit,
    onRemove: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRefreshUsage: () -> Unit,
    onShare: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(Res.string.sources_copied)
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpenServers,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().tvFocusOutline(),
    ) {
        Column(
            modifier = Modifier.padding(UiTokens.spacing * 2),
            verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 1.25f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        source.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    source.updatedAt?.let {
                        Text(
                            stringResource(Res.string.sources_updated, it),
                            style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Switch(
                    checked = source.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.tvFocusOutline(),
                )
            }
            ProtocolBadges(source)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().tvFocusOutline().clickable(onClick = onRefreshUsage),
            ) {
                Column(
                    modifier = Modifier.padding(UiTokens.spacing * 1.5f),
                    verticalArrangement = Arrangement.spacedBy(UiTokens.spacing / 2),
                ) {
                    QuotaMeter(
                        fraction = source.quota,
                        label = planAllowance(source),
                        caption = planValidity(source),
                    )
                    source.updateIntervalHours?.let { hours ->
                        Text(
                            stringResource(Res.string.home_plan_refresh_every, hours),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing),
            ) {
                FilledTonalButton(
                    onClick = onRefresh,
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = UiTokens.spacing * 1.5f, vertical = 0.dp),
                    modifier = Modifier.weight(1f).tvFocusOutline(),
                ) {
                    Icon(HydraIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        stringResource(Res.string.action_refresh),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                source.link?.let { link ->
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(link))
                            scope.launch { snackbar?.showSnackbar(copiedText) }
                        },
                        contentPadding = PaddingValues(horizontal = UiTokens.spacing * 1.5f, vertical = 0.dp),
                        modifier = Modifier.weight(1f).tvFocusOutline(),
                    ) {
                        Icon(HydraIcons.Copy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(
                            stringResource(Res.string.sources_copy),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.tvFocusOutline()) {
                        Icon(HydraIcons.Share, contentDescription = stringResource(Res.string.sources_share))
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.tvFocusOutline()) {
                        Icon(HydraIcons.MoreVert, contentDescription = stringResource(Res.string.sources_more))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.sources_edit_title)) },
                            leadingIcon = { Icon(HydraIcons.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                        if (source.identifiers.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.sources_identifiers)) },
                                leadingIcon = { Icon(HydraIcons.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    menuOpen = false
                                    onInspectIds()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.action_remove), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    HydraIcons.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onRemove()
                            },
                        )
                    }
                }
            }
            source.problem?.let { problem ->
                WarningStrip(
                    text = sourceProblemText(problem),
                    actionLabel = stringResource(Res.string.action_refresh),
                    onAction = onRefresh,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProtocolBadges(source: SubscriptionSummary) {
    if (source.protocols.isEmpty()) {
        Text(
            stringResource(Res.string.sources_servers_count, source.serverCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing / 2),
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing / 2),
    ) {
        source.protocols.entries.sortedByDescending { it.value }.forEach { entry ->
            Surface(shape = RoundedCornerShape(UiTokens.spacing), color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    if (entry.value > 1) entry.key + " ×" + entry.value else entry.key,
                    style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = UiTokens.spacing, vertical = UiTokens.spacing / 2),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSourceSheet(
    state: ScreenState,
    actions: AppActions,
    onClose: () -> Unit,
) {
    var link by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var errorNotice by remember { mutableStateOf<Notice?>(null) }
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(submitted, state.notice) {
        val current = state.notice
        if (submitted && current == Notice.SOURCE_ADDED) {
            onClose()
        } else if (submitted && current?.failure == true) {
            errorNotice = current
            submitted = false
        }
    }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2).padding(bottom = UiTokens.spacing * 3),
            verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        ) {
            Text(
                stringResource(Res.string.sources_add_title),
                style = MaterialTheme.typography.titleLarge,
            )
            HydraField(
                value = link,
                onValueChange = { link = it },
                label = stringResource(Res.string.sources_add_field),
                supporting = stringResource(Res.string.sources_add_hint),
                singleLine = false,
                minLines = 2,
            )
            HydraField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(Res.string.sources_add_name),
            )
            errorNotice?.let { failure ->
                WarningStrip(text = noticeText(failure), actionLabel = null, onAction = null)
            }
            ActionRow {
                PrimaryAction(
                    label = stringResource(Res.string.action_add),
                    enabled = link.isNotBlank() && !state.busy.source,
                    onClick = {
                        errorNotice = null
                        submitted = true
                        actions.onAddSource(name.trim(), link.trim())
                    },
                )
                SecondaryAction(
                    label = stringResource(Res.string.action_paste),
                    onClick = { clipboard.getText()?.text?.let { link = it.trim() } },
                )
            }
        }
    }
}

@Composable
private fun EditSourceDialog(
    source: SubscriptionSummary,
    state: ScreenState,
    actions: AppActions,
    onClose: () -> Unit,
) {
    var name by remember(source.id) { mutableStateOf(source.name) }
    var link by remember(source.id) { mutableStateOf(source.link.orEmpty()) }
    var submitted by remember(source.id) { mutableStateOf(false) }
    var errorNotice by remember(source.id) { mutableStateOf<Notice?>(null) }
    LaunchedEffect(submitted, state.notice) {
        val current = state.notice
        if (submitted && current == Notice.SOURCE_UPDATED) {
            onClose()
        } else if (submitted && current?.failure == true) {
            errorNotice = current
            submitted = false
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.sources_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
                HydraField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(Res.string.sources_add_name),
                )
                HydraField(
                    value = link,
                    onValueChange = { link = it },
                    label = stringResource(Res.string.sources_add_field),
                    supporting = stringResource(Res.string.sources_edit_link_hint),
                    singleLine = false,
                    minLines = 2,
                )
                errorNotice?.let { failure ->
                    WarningStrip(text = noticeText(failure), actionLabel = null, onAction = null)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !state.busy.source && (name.isNotBlank() || link.isNotBlank()),
                onClick = {
                    errorNotice = null
                    submitted = true
                    actions.onEditSource(source.id, name.trim(), link.trim())
                },
                modifier = Modifier.tvFocusOutline(),
            ) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onClose, modifier = Modifier.tvFocusOutline()) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
        shape = MaterialTheme.shapes.extraLarge,
    )
}

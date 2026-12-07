package io.hydrabox.ui.app

import io.hydrabox.ui.design.tvFocusOutline
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import io.hydrabox.core.projection.Connection
import io.hydrabox.core.projection.ScreenState
import io.hydrabox.core.projection.ServerRef
import io.hydrabox.ui.app.resources.*
import io.hydrabox.ui.app.resources.Res
import io.hydrabox.ui.design.ActionRow
import io.hydrabox.ui.design.EmptyState
import io.hydrabox.ui.design.HydraIcons
import io.hydrabox.ui.design.HydraRow
import io.hydrabox.ui.design.LoadingRows
import io.hydrabox.ui.design.RefreshButton
import io.hydrabox.ui.design.SecondaryAction
import io.hydrabox.ui.design.SectionGroup
import io.hydrabox.ui.design.UiTokens
import io.hydrabox.ui.design.WarningStrip
import org.jetbrains.compose.resources.stringResource

/**
 * Choosing where to connect. Search, measure latency and subscriptions sit in one compact bar,
 * followed by a single explicit Auto-select card, sort chips, and one segmented group per source.
 */
@Composable
fun ServersScreen(
    state: ScreenState,
    actions: AppActions,
    onOpenSources: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    if (state.sources.isEmpty() && state.autoServer == null) {
        EmptyState(
            icon = HydraIcons.Server,
            title = stringResource(Res.string.servers_empty_title),
            body = stringResource(Res.string.servers_empty_body),
            primaryLabel = stringResource(Res.string.action_add_subscription),
            onPrimary = onOpenSources,
        )
        return
    }
    var filter by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(ServerOrder.LISTED) }
    var dismissedStale by remember { mutableStateOf<String?>(null) }
    val canMeasure = canMeasure(state.connection)
    val anyMeasuring = state.autoServer?.measuring == true || state.servers.any { g -> g.servers.any { it.measuring } }
    val hasSourceProblem = state.sources.any { it.problem != null }
    val groups =
        remember(state.servers, filter, order) {
            state.servers
                .map { group ->
                    group to
                        order.arrange(
                            group.servers.filter {
                                filter.isBlank() || it.displayName.contains(filter, ignoreCase = true)
                            },
                        )
                }.filter { it.second.isNotEmpty() }
        }
    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(UiTokens.groupGap),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        item(key = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 1.25f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing / 2),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f).tvFocusOutline(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).padding(start = 14.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                HydraIcons.Search,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (filter.isEmpty()) {
                                    Text(
                                        stringResource(Res.string.servers_search),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                BasicTextField(
                                    value = filter,
                                    onValueChange = { filter = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (filter.isNotBlank()) {
                                IconButton(
                                    onClick = { filter = "" },
                                    modifier = Modifier.size(32.dp).tvFocusOutline(),
                                ) {
                                    Icon(
                                        HydraIcons.Close,
                                        contentDescription = stringResource(Res.string.servers_clear_search),
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    if (state.serverCount > 0) {
                        RefreshButton(
                            busy = anyMeasuring,
                            contentDescription = stringResource(Res.string.servers_measure),
                            onClick = { if (canMeasure) actions.onMeasure() },
                        )
                    }
                    IconButton(onClick = onOpenSources, modifier = Modifier.tvFocusOutline()) {
                        if (hasSourceProblem) {
                            BadgedBox(badge = { Badge() }) {
                                Icon(HydraIcons.Subscription, contentDescription = stringResource(Res.string.servers_sources))
                            }
                        } else {
                            Icon(HydraIcons.Subscription, contentDescription = stringResource(Res.string.servers_sources))
                        }
                    }
                }
                state.sources
                    .firstOrNull { it.problem != null && it.id != dismissedStale }
                    ?.let { source ->
                        WarningStrip(
                            text = stringResource(Res.string.servers_stale_list, source.name),
                            actionLabel = stringResource(Res.string.action_refresh),
                            onAction = { actions.onRefreshSource(source.id) },
                            dismissLabel = stringResource(Res.string.action_close),
                            onDismiss = { dismissedStale = source.id },
                        )
                    }
                state.autoServer?.let { auto ->
                    val autoSelected = state.selectedServerId == auto.id || state.selectedServerId == null
                    SectionGroup {
                        ServerEntry(
                            server = auto,
                            selected = autoSelected,
                            shape = RoundedCornerShape(if (autoSelected) UiTokens.selectedRadius else UiTokens.objectRadius),
                            actions = actions,
                        )
                    }
                }
                ActionRow {
                    ServerOrder.entries.forEach { value ->
                        val active = order == value
                        FilterChip(
                            selected = active,
                            onClick = { order = value },
                            shape = MaterialTheme.shapes.extraSmall,
                            leadingIcon =
                                if (active) {
                                    { Icon(HydraIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else {
                                    null
                                },
                            label = { Text(stringResource(value.label()), style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.tvFocusOutline(),
                        )
                    }
                }
                if (state.busy.servers && state.serverCount == 0) LoadingRows(4)
            }
        }
        if (filter.isNotBlank() && groups.isEmpty()) {
            item(key = "empty-search") {
                Spacer(Modifier.height(UiTokens.spacing))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(UiTokens.spacing * 3),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
                    ) {
                        Text(
                            stringResource(Res.string.servers_empty_search),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        SecondaryAction(
                            label = stringResource(Res.string.servers_clear_search),
                            onClick = { filter = "" },
                        )
                    }
                }
            }
        }
        groups.forEach { (group, visible) ->
            item(key = "header:${group.sourceId}") {
                Spacer(Modifier.height(UiTokens.spacing))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 1.5f, vertical = UiTokens.spacing / 2),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        group.sourceName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(Res.string.sources_servers_count, visible.size),
                        style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(visible, key = { _, it -> "server:${group.sourceId}:${it.id}" }, contentType = { _, _ -> "server" }) { index, server ->
                val selected = server.id == state.selectedServerId
                ServerEntry(
                    server = server,
                    selected = selected,
                    shape = groupedItemShape(index, visible.size, selected),
                    actions = actions,
                )
            }
        }
    }
}

private fun groupedItemShape(
    index: Int,
    count: Int,
    selected: Boolean,
): RoundedCornerShape {
    if (selected) return RoundedCornerShape(UiTokens.selectedRadius)
    val top = if (index == 0) UiTokens.objectRadius else UiTokens.innerCorner
    val bottom = if (index == count - 1) UiTokens.objectRadius else UiTokens.innerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

internal fun canMeasure(connection: Connection): Boolean =
    connection is Connection.Idle || connection is Connection.Connected || connection is Connection.Stopped

private enum class ServerOrder {
    LISTED,
    LATENCY,
    NAME,
    ;

    fun arrange(servers: List<ServerRef>): List<ServerRef> =
        when (this) {
            LISTED -> servers
            LATENCY -> {
                servers.sortedWith(
                    compareBy<ServerRef> { it.latencyStale }.thenBy { it.latencyMillis ?: Int.MAX_VALUE },
                )
            }
            NAME -> servers.sortedBy { it.displayName.lowercase() }
        }

    fun label() =
        when (this) {
            LISTED -> Res.string.servers_order_source
            LATENCY -> Res.string.servers_order_latency
            NAME -> Res.string.servers_order_name
        }
}

@Composable
private fun ServerEntry(
    server: ServerRef,
    selected: Boolean,
    shape: RoundedCornerShape,
    actions: AppActions,
) {
    val mark = serverFlag(server.displayName)
    val kind = serverSupportingKind(server)
    val latency = serverSupportingLatency(server)
    val compactBadge = latency?.takeIf { it.length <= 14 }
    val detail =
        if (compactBadge != null) {
            kind
        } else {
            listOfNotNull(kind, latency).joinToString(" · ").ifEmpty { null }
        }
    val badgeColor = latencyBadgeColor(server)

    HydraRow(
        title = if (server.auto) serverName(server) else (mark?.second ?: server.displayName),
        supporting = detail,
        leading = if (server.auto) HydraIcons.Bolt else HydraIcons.Server,
        leadingFlag = if (server.auto) null else mark?.first,
        tone = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        onClick = { actions.onSelectServer(server.id) },
        titleMaxLines = 1,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
                if (server.measuring) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (compactBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(percent = 50),
                        color = badgeColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            compactBadge,
                            style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                            color = badgeColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = UiTokens.spacing, vertical = 3.dp),
                        )
                    }
                }
                if (selected) {
                    Icon(
                        HydraIcons.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
    )
}

/**
 * The subscription's own mark for a server, split off its name: a leading country flag belongs in
 * the row's leading slot, where a generic glyph was saying nothing about which server this is.
 * Only a real pair of regional indicators counts — and only when a name follows it, because a flag
 * alone is not a row.
 */
internal fun serverFlag(name: String): Pair<String, String>? {
    if (name.length < 5 || !name.isFlagAt(0)) return null
    val rest = name.substring(4).trimStart()
    return if (rest.isEmpty()) null else name.substring(0, 4) to rest
}

private fun String.isFlagAt(index: Int): Boolean = this[index] == '\uD83C' && this[index + 1] in '\uDDE6'..'\uDDFF'

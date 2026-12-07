package io.hydrabox.ui.app

import io.hydrabox.ui.design.tvFocusOutline
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.hydrabox.core.projection.AppsMode
import io.hydrabox.core.projection.Connection
import io.hydrabox.core.projection.PrimaryAction
import io.hydrabox.core.projection.ScreenState
import io.hydrabox.core.projection.ServerRef
import io.hydrabox.core.projection.SettingsSummary
import io.hydrabox.core.projection.SubscriptionSummary
import io.hydrabox.core.projection.Trouble
import io.hydrabox.core.projection.primaryAction
import io.hydrabox.core.projection.server
import io.hydrabox.ui.app.resources.*
import io.hydrabox.ui.app.resources.Res
import io.hydrabox.ui.design.ConnectionControl
import io.hydrabox.ui.design.ConnectionVisualState
import io.hydrabox.ui.design.ControlSignal
import io.hydrabox.ui.design.ControlTone
import io.hydrabox.ui.design.EmptyState
import io.hydrabox.ui.design.HydraIcons
import io.hydrabox.ui.design.HydraRow
import io.hydrabox.ui.design.RefreshButton
import io.hydrabox.ui.design.SecondaryAction
import io.hydrabox.ui.design.SectionGroup
import io.hydrabox.ui.design.TonalAction
import io.hydrabox.ui.design.UiTokens
import org.jetbrains.compose.resources.stringResource

/**
 * The cockpit: subscription pill at the top, centered aperture with live traffic and exit IP
 * pills in the middle, and two uniform M3 Expressive cards at the bottom (Route and Mode).
 */
@Composable
fun HomeScreen(
    state: ScreenState,
    actions: AppActions,
    onOpenServers: () -> Unit,
    onOpenTraffic: () -> Unit,
    onAddSource: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenMode: () -> Unit,
    width: Dp,
    height: Dp,
) {
    if (state.connection == Connection.NeedsSubscription || state.connection == Connection.NeedsServers) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = height)
                    .padding(horizontal = UiTokens.spacing * 2, vertical = UiTokens.spacing * 2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 2, Alignment.CenterVertically),
        ) {
            if (state.connection == Connection.NeedsSubscription) {
                EmptyState(
                    icon = HydraIcons.Subscription,
                    title = stringResource(Res.string.home_empty_title),
                    body = stringResource(Res.string.home_empty_body),
                    primaryLabel = stringResource(Res.string.action_add_subscription),
                    onPrimary = onAddSource,
                )
            } else {
                val only = state.sources.singleOrNull()
                EmptyState(
                    icon = HydraIcons.Server,
                    title = stringResource(Res.string.home_no_servers_title),
                    body = stringResource(Res.string.home_no_servers_body),
                    primaryLabel =
                        stringResource(
                            if (only == null) Res.string.sources_title else Res.string.action_refresh_subscription,
                        ),
                    onPrimary = { if (only == null) onOpenSources() else actions.onRefreshSource(only.id) },
                )
            }
        }
        return
    }
    val source = homeSource(state)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .padding(horizontal = UiTokens.spacing * 2, vertical = UiTokens.spacing * 1.5f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlanHeader(
            source = source,
            busy = state.busy.source,
            onOpen = onOpenSources,
            onRefresh = { source?.let { actions.onRefreshSource(it.id) } },
        )
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Instrument(state, actions, onOpenServers, onOpenTraffic, source, controlSize(width, height))
        }
        Readings(state, source, onOpenServers, onOpenMode)
    }
}

private fun controlSize(
    width: Dp,
    height: Dp,
): Dp = minOf(width * 0.58f, height * 0.34f).coerceIn(168.dp, 218.dp)

@Composable
private fun PlanHeader(
    source: SubscriptionSummary?,
    busy: Boolean,
    onOpen: () -> Unit,
    onRefresh: () -> Unit,
) = Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing),
) {
    val planLabel = stringResource(Res.string.home_row_plan)
    Surface(
        onClick = onOpen,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.weight(1f).tvFocusOutline(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 42.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                HydraIcons.Subscription,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                source?.name ?: stringResource(Res.string.sources_title),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            source?.let {
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.semantics { contentDescription = planLabel },
                ) {
                    Text(
                        planAllowance(it),
                        style = UiTokens.figures(MaterialTheme.typography.labelSmall),
                        color = if (it.problem != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
    source?.let {
        RefreshButton(
            busy = busy,
            contentDescription = stringResource(Res.string.action_refresh_subscription),
            onClick = onRefresh,
        )
    }
}

@Composable
private fun Instrument(
    state: ScreenState,
    actions: AppActions,
    onOpenServers: () -> Unit,
    onOpenTraffic: () -> Unit,
    source: SubscriptionSummary?,
    size: Dp,
) {
    val connection = state.connection
    val traffic = (connection as? Connection.Connected)?.traffic?.takeIf { it.available }
    val exitFlag =
        state.exit.countryCode?.takeIf { connection is Connection.Connected && state.exit.address != null }?.let {
            state.exit.flag
        }
    val exitLabel = stringResource(Res.string.home_row_exit)
    val pillBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 1.5f),
        modifier = Modifier.padding(vertical = UiTokens.spacing),
    ) {
        ConnectionControl(
            tone = connection.tone(),
            visualState = connection.visualState(),
            enabled = apertureEnabled(connection),
            contentDescription = stringResource(connection.actionLabel()),
            stateDescription = connectionTitle(connection),
            onClick = { dispatchHomeAction(connection, source?.id, actions, onOpenServers) },
            size = size,
            signal =
                ControlSignal(
                    downRate = traffic?.downlinkRate ?: 0L,
                    upRate = traffic?.uplinkRate ?: 0L,
                    quota = source?.quota,
                ),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(
                shortState(connection),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        ) {
            traffic?.let {
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = pillBorder,
                    modifier = Modifier.clip(RoundedCornerShape(percent = 50)).clickable(onClick = onOpenTraffic).tvFocusOutline(),
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 34.dp).padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            HydraIcons.Traffic,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            stringResource(Res.string.home_rates, it.downlink, it.uplink),
                            style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            if (connection is Connection.Connected) {
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = pillBorder,
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(onClick = actions.onRefreshExit)
                        .tvFocusOutline()
                        .semantics { contentDescription = exitLabel },
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 32.dp).padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (exitFlag != null) {
                            Text(exitFlag, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Icon(
                                HydraIcons.Globe,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            exitValue(state),
                            style = UiTokens.figures(MaterialTheme.typography.labelSmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            HydraIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        connectionHint(connection)?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        SecondaryActionRow(connection, actions, onOpenServers)
    }
}

@Composable
private fun Readings(
    state: ScreenState,
    source: SubscriptionSummary?,
    onOpenServers: () -> Unit,
    onOpenMode: () -> Unit,
) {
    val server = state.connection.server
    val routeName = (if (server?.auto == true) server.resolvedLabel else server?.displayName)
        ?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotEmpty() }
    val routeMark = routeName?.let { serverFlag(it) }
    val routeServer = if (server?.auto == true) {
        state.servers.asSequence().flatMap { it.servers.asSequence() }.firstOrNull { it.id == server.resolvedTag }
    } else server
    val latencyText = serverSupportingLatency(server)
    val latencyColor = latencyBadgeColor(routeServer ?: server)
    val settings = state.settings
    val proxyOnly = settings?.proxyOnly == true
    val outsideCount = settings?.appsOutsideTunnel ?: 0
    val outsideDesc = outsideCount.takeIf { it > 0 }?.let { stringResource(Res.string.home_mode_outside, it) }

    SectionGroup {
        HydraRow(
            title = routeMark?.second ?: routeName ?: stringResource(Res.string.home_value_unknown),
            supporting =
                when {
                    server?.auto == true -> stringResource(Res.string.server_auto)
                    else -> serverProtocolLabel(routeServer) ?: source?.name
                },
            tone = MaterialTheme.colorScheme.surfaceContainer,
            titleMaxLines = 1,
            onClick = onOpenServers,
            leadingContent = {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (routeMark != null) {
                        Text(routeMark.first, style = MaterialTheme.typography.titleSmall)
                    } else {
                        Icon(
                            HydraIcons.Server,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (latencyText != null) {
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = latencyColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                latencyText,
                                style = UiTokens.figures(MaterialTheme.typography.labelSmall),
                                color = latencyColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Icon(
                        HydraIcons.Chevron,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        HydraRow(
            title = modeValue(settings),
            supporting = modeDetail(settings),
            tone = MaterialTheme.colorScheme.surfaceContainer,
            titleMaxLines = 1,
            onClick = onOpenMode,
            leadingContent = {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (proxyOnly) HydraIcons.Server else HydraIcons.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing),
                ) {
                    if (!proxyOnly && outsideCount > 0 && outsideDesc != null) {
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.semantics { contentDescription = outsideDesc },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = UiTokens.spacing, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    HydraIcons.Apps,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    outsideCount.toString(),
                                    style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Icon(
                        HydraIcons.Chevron,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
internal fun latencyBadgeColor(server: ServerRef?): androidx.compose.ui.graphics.Color {
    val scheme = MaterialTheme.colorScheme
    if (server == null) return scheme.onSurfaceVariant
    if (server.probe == io.hydrabox.core.projection.ProbeState.SILENT) return scheme.error
    val ms = server.quicRttMillis ?: server.latencyMillis ?: return scheme.onSurfaceVariant
    return when {
        server.latencyStale -> scheme.onSurfaceVariant
        ms < 120 -> scheme.primary
        ms < 250 -> scheme.tertiary
        else -> scheme.error
    }
}

@Composable
private fun exitValue(state: ScreenState): String {
    val connected = state.connection is Connection.Connected
    return when {
        connected && state.exit.checking && state.exit.address == null -> {
            stringResource(Res.string.home_exit_checking)
        }

        state.exit.address != null && connected -> {
            state.exit.address!!
        }

        connected -> {
            stringResource(Res.string.home_row_exit)
        }

        else -> {
            stringResource(Res.string.home_value_unknown)
        }
    }
}

@Composable
private fun modeValue(settings: SettingsSummary?): String =
    stringResource(
        if (settings?.proxyOnly == true) Res.string.home_mode_proxy_label else Res.string.home_mode_vpn_label,
    )

@Composable
private fun modeDetail(settings: SettingsSummary?): String {
    if (settings?.proxyOnly == true) {
        return stringResource(Res.string.home_mode_proxy_apps)
    }
    if ((settings?.appsOutsideTunnel ?: 0) > 0) {
        return when (settings?.appsMode) {
            AppsMode.ONLY_SELECTED -> stringResource(Res.string.home_mode_only_apps)
            AppsMode.BYPASS_SELECTED -> stringResource(Res.string.home_mode_bypass_apps)
            else -> stringResource(Res.string.home_mode_vpn_full)
        }
    }
    return stringResource(Res.string.home_mode_vpn_full)
}

/** The state in as few words as fit inside the aperture. The hint under it says what to do. */
@Composable
private fun shortState(connection: Connection): String =
    when (connection) {
        is Connection.Connected -> {
            stringResource(Res.string.state_connected)
        }

        is Connection.Reconnecting -> {
            stringResource(Res.string.state_short_reconnecting)
        }

        is Connection.Stopped -> {
            stringResource(
                when (connection.cause) {
                    Trouble.NO_INTERNET -> Res.string.trouble_short_no_internet
                    Trouble.SERVER_UNREACHABLE -> Res.string.trouble_short_server_unreachable
                    Trouble.SUBSCRIPTION_UNAVAILABLE -> Res.string.trouble_short_subscription
                    Trouble.CONFIG_REJECTED -> Res.string.trouble_short_config
                    Trouble.PERMISSION_REQUIRED -> Res.string.trouble_short_permission
                    Trouble.UNKNOWN -> Res.string.trouble_short_unknown
                },
            )
        }

        else -> {
            connectionTitle(connection)
        }
    }

/** The second action, when a state has one. Never two primary buttons on one screen. */
@Composable
private fun SecondaryActionRow(
    connection: Connection,
    actions: AppActions,
    onOpenServers: () -> Unit,
) {
    when {
        connection is Connection.Stopped && connection.cause == Trouble.PERMISSION_REQUIRED -> {
            TonalAction(stringResource(Res.string.action_grant_permission), onClick = actions.onGrantPermission)
        }

        connection is Connection.Stopped && connection.primaryAction == PrimaryAction.CHOOSE_SERVER -> {
            TonalAction(stringResource(Res.string.action_choose_server), onClick = onOpenServers)
        }

        connection is Connection.Connecting || connection is Connection.Reconnecting -> {
            SecondaryAction(stringResource(Res.string.action_cancel), onClick = actions.onDisconnect)
        }

        else -> {
            Unit
        }
    }
}

/**
 * The subscription the home screen is describing: the one the chosen route belongs to.
 *
 * The head of the stored list is not the same thing as the chosen source — that list is ordered
 * by id, and a person with two subscriptions saw the other one's name, limit and expiry here the
 * moment they picked a server from the second.
 *
 * A lone source needs no resolving: there is nothing else its plan could be, and reading it
 * through the selection would only blank the header on the frames before the automatic choice
 * names a leaf.
 *
 * An automatic choice names no server until the core reports which leaf it landed on, so with
 * several sources its source is resolved through that tag and stays unknown until then. An
 * unknown plan is honest; a plan borrowed from another subscription is not.
 */
internal fun homeSource(state: ScreenState): SubscriptionSummary? {
    state.sources.singleOrNull()?.let { return it }
    val server = state.connection.server ?: return null
    val sourceId = server.resolvedTag?.let { tag -> serverSourceId(state, tag) } ?: server.sourceId
    if (sourceId.isBlank()) return null
    return state.sources.firstOrNull { it.id == sourceId }
}

private fun serverSourceId(
    state: ScreenState,
    tag: String,
): String? =
    state.servers
        .asSequence()
        .flatMap { it.servers.asSequence() }
        .firstOrNull { it.id == tag }
        ?.sourceId

/**
 * Whether the central control takes a press at all.
 *
 * While a start or a recovery is in flight the same control's own action is Cancel, so the press
 * that asked for the tunnel would take it back if it arrived again a moment later — which is what
 * a person tapping twice does. The aperture is closed for that window, and the cancel below it
 * stays the only way out.
 */
internal fun apertureEnabled(connection: Connection): Boolean =
    when (connection) {
        is Connection.Connecting, is Connection.Reconnecting -> false
        else -> connection.primaryAction != PrimaryAction.NONE
    }

internal fun dispatchHomeAction(
    connection: Connection,
    sourceId: String?,
    actions: AppActions,
    onOpenServers: () -> Unit,
) {
    when (connection.primaryAction) {
        PrimaryAction.CONNECT, PrimaryAction.RETRY -> actions.onConnect()
        PrimaryAction.DISCONNECT, PrimaryAction.CANCEL -> actions.onDisconnect()
        PrimaryAction.CHOOSE_SERVER -> onOpenServers()
        PrimaryAction.REFRESH_SOURCE -> sourceId?.let(actions.onRefreshSource)
        PrimaryAction.ADD_SUBSCRIPTION, PrimaryAction.NONE -> Unit
    }
}

private fun Connection.actionLabel() =
    when (primaryAction) {
        PrimaryAction.CONNECT, PrimaryAction.RETRY -> Res.string.control_connect
        PrimaryAction.DISCONNECT -> Res.string.control_disconnect
        PrimaryAction.CANCEL -> Res.string.action_cancel
        PrimaryAction.CHOOSE_SERVER -> Res.string.action_choose_server
        PrimaryAction.REFRESH_SOURCE -> Res.string.action_refresh_subscription
        PrimaryAction.ADD_SUBSCRIPTION, PrimaryAction.NONE -> Res.string.control_working
    }

private fun Connection.tone(): ControlTone =
    when (this) {
        is Connection.Connected -> ControlTone.ACTIVE
        is Connection.Connecting, is Connection.Reconnecting, Connection.Disconnecting -> ControlTone.BUSY
        is Connection.Stopped -> ControlTone.TROUBLE
        else -> ControlTone.IDLE
    }

private fun Connection.visualState(): ConnectionVisualState =
    when (this) {
        is Connection.Connected -> ConnectionVisualState.CONNECTED
        is Connection.Connecting -> ConnectionVisualState.CONNECTING
        is Connection.Reconnecting -> ConnectionVisualState.RECONNECTING
        Connection.Disconnecting -> ConnectionVisualState.DISCONNECTING
        else -> ConnectionVisualState.DISCONNECTED
    }

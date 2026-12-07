package io.hydrabox.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import io.hydrabox.core.projection.AppsMode
import io.hydrabox.core.projection.DnsMode
import io.hydrabox.core.projection.NotificationDetail
import io.hydrabox.core.projection.ScreenState
import io.hydrabox.core.projection.TlsFragmentation
import io.hydrabox.core.projection.TunnelStack
import io.hydrabox.core.projection.UpdateAction
import io.hydrabox.core.projection.UpdateChannel
import io.hydrabox.core.projection.UpdateSummary
import io.hydrabox.core.update.InstallFault
import io.hydrabox.core.update.UpdateFault
import io.hydrabox.ui.app.resources.*
import io.hydrabox.ui.app.resources.Res
import io.hydrabox.ui.design.ChoiceDialog
import io.hydrabox.ui.design.ConfirmDialog
import io.hydrabox.ui.design.HydraIcons
import io.hydrabox.ui.design.HydraRow
import io.hydrabox.ui.design.InputDialog
import io.hydrabox.ui.design.OptionRow
import io.hydrabox.ui.design.ProgressRow
import io.hydrabox.ui.design.RefreshButton
import io.hydrabox.ui.design.SectionGroup
import io.hydrabox.ui.design.SegmentedChoice
import io.hydrabox.ui.design.ToggleRow
import io.hydrabox.ui.design.UiTokens
import io.hydrabox.ui.design.ValueRow
import org.jetbrains.compose.resources.stringResource

private enum class SettingsAsk { NOTIFICATION, DNS_ANSWERS, DNS_BOOTSTRAP, DNS_PROXY, DNS_DIRECT, MTU, FRAGMENTATION, STACK, PROXY_PORT }

@Composable
fun SettingsScreen(
    state: ScreenState,
    actions: AppActions,
    versionName: String = "",
    onOpenApps: () -> Unit,
    onOpenRouting: () -> Unit,
    onOpenDns: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAppearance: () -> Unit,
) {
    val settings = state.settings
    var askPort by remember { mutableStateOf(false) }
    val proxyOnly = settings?.proxyOnly == true
    val updateSummary =
        state.update.availableVersion?.let { version ->
            "${channelLabel(settings?.updateChannel ?: UpdateChannel.STABLE)} · $version"
        } ?: channelLabel(settings?.updateChannel ?: UpdateChannel.STABLE)

    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing / 2, vertical = UiTokens.spacing / 2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.nav_settings),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            if (versionName.isNotBlank()) {
                Text(
                    text = versionName,
                    style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        ) {
            SegmentedChoice(
                options =
                    listOf(
                        false to stringResource(Res.string.settings_mode_vpn),
                        true to stringResource(Res.string.settings_mode_proxy),
                    ),
                selected = proxyOnly,
                onSelect = actions.onSetProxyOnly,
            )
            Text(
                text = stringResource(if (proxyOnly) Res.string.settings_mode_proxy_hint else Res.string.settings_mode_vpn_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = UiTokens.spacing),
            )
            if (proxyOnly) {
                SectionGroup {
                    ValueRow(
                        title = stringResource(Res.string.settings_proxy_port),
                        value = settings.proxyPort.toString(),
                        leading = HydraIcons.Sliders,
                        onClick = { askPort = true },
                    )
                    ToggleRow(
                        title = stringResource(Res.string.settings_proxy_lan),
                        supporting = null,
                        checked = settings.proxyAllowLan,
                        leading = HydraIcons.Globe,
                        onCheckedChange = actions.onSetProxyAllowLan,
                    )
                }
            }
        }

        SectionGroup(stringResource(Res.string.settings_group_main)) {
            ValueRow(
                title = stringResource(Res.string.settings_apps_manage),
                value =
                    appsSummary(
                        mode = settings?.appsMode ?: AppsMode.BYPASS_SELECTED,
                        selectedCount = settings?.appsOutsideTunnel ?: 0,
                    ),
                leading = HydraIcons.Apps,
                onClick = onOpenApps,
            )
            ValueRow(
                title = stringResource(Res.string.settings_routing),
                value = stringResource(Res.string.settings_routing_hint),
                leading = HydraIcons.Shield,
                onClick = onOpenRouting,
            )
            ValueRow(
                title = stringResource(Res.string.settings_dns),
                value = stringResource(Res.string.settings_dns_hint),
                leading = HydraIcons.Globe,
                onClick = onOpenDns,
            )
        }

        SectionGroup(stringResource(Res.string.settings_group_system)) {
            ValueRow(
                title = stringResource(Res.string.settings_network),
                value = stringResource(Res.string.settings_network_hint),
                leading = HydraIcons.Sliders,
                onClick = onOpenNetwork,
            )
            ValueRow(
                title = stringResource(Res.string.settings_appearance),
                value = null,
                leading = HydraIcons.Palette,
                onClick = onOpenAppearance,
            )
            ValueRow(
                title = stringResource(Res.string.settings_updates),
                value = updateSummary,
                leading = HydraIcons.Download,
                onClick = onOpenUpdates,
            )
            ValueRow(
                title = stringResource(Res.string.settings_diagnostics_open),
                value = stringResource(Res.string.settings_support),
                leading = HydraIcons.Logs,
                onClick = onOpenDiagnostics,
            )
            ValueRow(
                title = stringResource(Res.string.settings_about),
                value = null,
                leading = HydraIcons.Document,
                onClick = onOpenAbout,
            )
        }

        SectionGroup(stringResource(Res.string.backup_title)) { BackupSettings(actions) }
    }
    if (askPort) {
        PortAsk(settings?.proxyPort ?: 2080, actions.onSetProxyPort) { askPort = false }
    }
}

@Composable
fun RoutingSettingsScreen(
    state: ScreenState,
    actions: AppActions,
) {
    val settings = state.settings
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        SectionGroup(stringResource(Res.string.settings_routing)) {
            ToggleRow(
                title = stringResource(Res.string.rules_bypass_local),
                supporting = stringResource(Res.string.rules_bypass_local_hint),
                checked = settings?.bypassLocalNetwork != false,
                leading = HydraIcons.Globe,
                onCheckedChange = actions.onSetBypassLocalNetwork,
            )
            ToggleRow(
                title = stringResource(Res.string.rules_block_leaks),
                supporting = stringResource(Res.string.rules_block_leaks_hint),
                checked = settings?.blockLeaks != false,
                leading = HydraIcons.ShieldCheck,
                onCheckedChange = actions.onSetBlockLeaks,
            )
            ToggleRow(
                title = stringResource(Res.string.settings_strict_route),
                supporting = stringResource(Res.string.settings_strict_route_hint),
                checked = settings?.strictRoute == true,
                leading = HydraIcons.Lock,
                onCheckedChange = actions.onSetStrictRoute,
            )
            RussiaDirectRow(state, actions)
        }
        SectionGroup(stringResource(Res.string.settings_ad_block)) { AdBlockRow(state, actions) }
    }
}

@Composable
fun DnsSettingsScreen(
    state: ScreenState,
    actions: AppActions,
) {
    val settings = state.settings
    var ask by remember { mutableStateOf<SettingsAsk?>(null) }
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        SectionGroup(stringResource(Res.string.settings_dns)) {
            ValueRow(
                title = stringResource(Res.string.settings_dns_answers),
                value = dnsModeLabel(settings?.dnsMode ?: DnsMode.IPV4),
                leading = HydraIcons.Globe,
                onClick = { ask = SettingsAsk.DNS_ANSWERS },
            )
            ValueRow(
                title = stringResource(Res.string.settings_dns_proxy),
                value = settings?.proxyDnsResolver,
                leading = HydraIcons.Shield,
                onClick = { ask = SettingsAsk.DNS_PROXY },
            )
            ValueRow(
                title = stringResource(Res.string.settings_dns_bootstrap),
                value = settings?.bootstrapDnsResolver,
                leading = HydraIcons.Bolt,
                onClick = { ask = SettingsAsk.DNS_BOOTSTRAP },
            )
            ValueRow(
                title = stringResource(Res.string.settings_dns_direct),
                value = settings?.directDnsResolver,
                leading = HydraIcons.Server,
                onClick = { ask = SettingsAsk.DNS_DIRECT },
            )
            ToggleRow(
                title = stringResource(Res.string.settings_fakeip),
                supporting = stringResource(Res.string.settings_fakeip_hint),
                checked = settings?.fakeIp == true,
                leading = HydraIcons.Traffic,
                onCheckedChange = actions.onSetFakeIp,
            )
        }
    }
    Asks(ask, state, actions) { ask = null }
}

@Composable
fun NetworkSettingsScreen(
    state: ScreenState,
    actions: AppActions,
) {
    val settings = state.settings
    var ask by remember { mutableStateOf<SettingsAsk?>(null) }
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        SectionGroup(stringResource(Res.string.settings_connection)) {
            ValueRow(
                title = stringResource(Res.string.settings_notification),
                value = notificationLabel(settings?.notificationDetail ?: NotificationDetail.SPEED),
                leading = HydraIcons.Traffic,
                onClick = { ask = SettingsAsk.NOTIFICATION },
            )
            ToggleRow(
                title = stringResource(Res.string.settings_interrupt),
                supporting = null,
                checked = settings?.interruptConnections == true,
                leading = HydraIcons.Refresh,
                onCheckedChange = actions.onSetInterruptConnections,
            )
        }
        SectionGroup(stringResource(Res.string.settings_performance)) {
            ToggleRow(
                title = stringResource(Res.string.settings_economy),
                supporting = stringResource(Res.string.settings_economy_hint),
                checked = settings?.economyMode == true,
                leading = HydraIcons.Bolt,
                onCheckedChange = actions.onSetEconomy,
            )
            ToggleRow(
                title = stringResource(Res.string.settings_tcp_fast_open),
                supporting = stringResource(Res.string.settings_tcp_fast_open_hint),
                checked = settings?.tcpFastOpen == true,
                leading = HydraIcons.Sliders,
                onCheckedChange = actions.onSetTcpFastOpen,
            )
            ToggleRow(
                title = stringResource(Res.string.settings_tcp_multipath),
                supporting = stringResource(Res.string.settings_tcp_multipath_hint),
                checked = settings?.tcpMultiPath == true,
                leading = HydraIcons.Connections,
                onCheckedChange = actions.onSetTcpMultiPath,
            )
            ValueRow(
                title = stringResource(Res.string.settings_mtu),
                value = (settings?.vpnMtu ?: 9000).toString(),
                leading = HydraIcons.Server,
                onClick = { ask = SettingsAsk.MTU },
            )
        }
        SectionGroup(stringResource(Res.string.settings_compatibility)) {
            ValueRow(
                title = stringResource(Res.string.settings_fragmentation),
                value = fragmentationLabel(settings?.fragmentation ?: TlsFragmentation.OFF),
                leading = HydraIcons.Lock,
                onClick = { ask = SettingsAsk.FRAGMENTATION },
            )
            ValueRow(
                title = stringResource(Res.string.settings_stack),
                value = stackLabel(settings?.stack ?: TunnelStack.MIXED),
                leading = HydraIcons.Apps,
                onClick = { ask = SettingsAsk.STACK },
            )
        }
    }
    Asks(ask, state, actions) { ask = null }
}

@Composable
fun UpdatesSettingsScreen(
    state: ScreenState,
    actions: AppActions,
) {
    val settings = state.settings
    var pickingChannel by remember { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        SectionGroup(stringResource(Res.string.settings_updates)) {
            ValueRow(
                title = stringResource(Res.string.settings_update_channel),
                value = channelLabel(settings?.updateChannel ?: UpdateChannel.STABLE),
                leading = HydraIcons.Sliders,
                onClick = { pickingChannel = true },
            )
            HydraRow(
                title = stringResource(Res.string.update_check),
                supporting = updateStatus(state.update),
                leading = HydraIcons.Refresh,
                onClick = actions.onCheckUpdate,
                trailing = {
                    RefreshButton(
                        busy = state.update.checking || state.update.downloading,
                        contentDescription = stringResource(Res.string.update_check),
                        onClick = actions.onCheckUpdate,
                    )
                },
            )
            state.update.availableVersion?.let { version ->
                when (state.update.action) {
                    UpdateAction.DOWNLOAD -> {
                        ValueRow(
                            title = stringResource(Res.string.update_download, version),
                            value = null,
                            leading = HydraIcons.Download,
                            onClick = actions.onDownloadUpdate,
                        )
                    }
                    UpdateAction.INSTALL -> {
                        ValueRow(
                            title = stringResource(Res.string.update_install, version),
                            value = null,
                            leading = HydraIcons.Check,
                            onClick = actions.onInstallUpdate,
                        )
                    }
                    UpdateAction.NONE -> {}
                }
            }
        }
    }
    if (pickingChannel) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_update_channel),
            dismissLabel = stringResource(Res.string.action_cancel),
            onDismiss = { pickingChannel = false },
        ) {
            listOf(
                UpdateChannel.STABLE to Res.string.update_channel_stable,
                UpdateChannel.CANARY to Res.string.update_channel_canary,
            ).forEach { (value, label) ->
                OptionRow(
                    title = stringResource(label),
                    supporting = null,
                    selected = (settings?.updateChannel ?: UpdateChannel.STABLE) == value,
                    onClick = {
                        actions.onSetUpdateChannel(value)
                        pickingChannel = false
                    },
                )
            }
        }
    }
}

@Composable
private fun Asks(
    ask: SettingsAsk?,
    state: ScreenState,
    actions: AppActions,
    onClose: () -> Unit,
) {
    val settings = state.settings
    val cancel = stringResource(Res.string.action_cancel)
    when (ask) {
        null -> Unit
        SettingsAsk.NOTIFICATION -> {
            ChoiceDialog(stringResource(Res.string.settings_notification), cancel, onClose) {
                listOf(
                    NotificationDetail.OFF to Res.string.notification_off,
                    NotificationDetail.STATUS to Res.string.notification_status,
                    NotificationDetail.SPEED to Res.string.notification_speed,
                    NotificationDetail.TOTAL to Res.string.notification_total,
                    NotificationDetail.BOTH to Res.string.notification_both,
                ).forEach { (value, label) ->
                    OptionRow(
                        title = stringResource(label),
                        supporting = null,
                        selected = (settings?.notificationDetail ?: NotificationDetail.SPEED) == value,
                        onClick = {
                            actions.onSetNotificationDetail(value)
                            onClose()
                        },
                    )
                }
            }
        }
        SettingsAsk.DNS_ANSWERS -> {
            ChoiceDialog(stringResource(Res.string.settings_dns_answers), cancel, onClose) {
                listOf(
                    DnsMode.AUTO to Res.string.dns_auto,
                    DnsMode.IPV4 to Res.string.dns_ipv4,
                    DnsMode.IPV6 to Res.string.dns_ipv6,
                ).forEach { (value, label) ->
                    OptionRow(
                        title = stringResource(label),
                        supporting = null,
                        selected = (settings?.dnsMode ?: DnsMode.IPV4) == value,
                        onClick = {
                            actions.onSetDnsMode(value)
                            onClose()
                        },
                    )
                }
            }
        }
        SettingsAsk.DNS_PROXY -> {
            ResolverAsk(
                title = stringResource(Res.string.settings_dns_proxy),
                current = settings?.proxyDnsResolver.orEmpty(),
                groups =
                    listOf(
                        "DoH" to
                            listOf(
                                "Cloudflare" to "https://dns.cloudflare.com/dns-query",
                                "Google" to "https://dns.google/dns-query",
                                "Quad9" to "https://dns.quad9.net/dns-query",
                                "AdGuard" to "https://dns.adguard-dns.com/dns-query",
                                "Mullvad" to "https://dns.mullvad.net/dns-query",
                            ),
                        "DoT" to
                            listOf(
                                "Cloudflare" to "tls://one.one.one.one",
                                "Google" to "tls://dns.google",
                                "Quad9" to "tls://dns.quad9.net",
                                "AdGuard" to "tls://dns.adguard-dns.com",
                            ),
                        "UDP" to
                            listOf(
                                "Cloudflare" to "udp://1.1.1.1",
                                "Google" to "udp://8.8.8.8",
                                "Quad9" to "udp://9.9.9.9",
                            ),
                    ),
                onSelect = actions.onSetProxyDns,
                onDismiss = onClose,
            )
        }
        SettingsAsk.DNS_DIRECT -> {
            ResolverAsk(
                title = stringResource(Res.string.settings_dns_direct),
                current = settings?.directDnsResolver.orEmpty(),
                groups =
                    listOf(
                        "DoH" to
                            listOf(
                                "Cloudflare" to "https://1.1.1.1/dns-query",
                                "Google" to "https://8.8.8.8/dns-query",
                                "Quad9" to "https://9.9.9.9/dns-query",
                            ),
                        "DoT" to
                            listOf(
                                "Cloudflare" to "tls://1.1.1.1",
                                "Google" to "tls://8.8.8.8",
                                "Quad9" to "tls://9.9.9.9",
                            ),
                        "UDP" to
                            listOf(
                                "Cloudflare" to "udp://1.1.1.1",
                                "Google" to "udp://8.8.8.8",
                                "Quad9" to "udp://9.9.9.9",
                                "Yandex" to "udp://77.88.8.8",
                                "AdGuard" to "udp://94.140.14.14",
                            ),
                    ),
                onSelect = actions.onSetDirectDns,
                onDismiss = onClose,
            )
        }
        SettingsAsk.DNS_BOOTSTRAP -> {
            ResolverAsk(
                title = stringResource(Res.string.settings_dns_bootstrap),
                current = settings?.bootstrapDnsResolver.orEmpty(),
                groups =
                    listOf(
                        "UDP" to
                            listOf(
                                "Yandex" to "udp://77.88.8.8",
                                "Cloudflare" to "udp://1.1.1.1",
                                "Google" to "udp://8.8.8.8",
                                "Quad9" to "udp://9.9.9.9",
                            ),
                        "DoH" to
                            listOf(
                                "Cloudflare" to "https://1.1.1.1/dns-query",
                                "Google" to "https://8.8.8.8/dns-query",
                            ),
                    ),
                platform = true,
                onSelect = actions.onSetBootstrapDns,
                onDismiss = onClose,
            )
        }
        SettingsAsk.MTU -> {
            ChoiceDialog(stringResource(Res.string.settings_mtu), cancel, onClose) {
                listOf(1280, 1500, 9000).forEach { value ->
                    OptionRow(
                        title = value.toString(),
                        supporting = null,
                        selected = (settings?.vpnMtu ?: 9000) == value,
                        onClick = {
                            actions.onSetMtu(value)
                            onClose()
                        },
                    )
                }
            }
        }
        SettingsAsk.FRAGMENTATION -> {
            ChoiceDialog(stringResource(Res.string.settings_fragmentation), cancel, onClose) {
                listOf(
                    TlsFragmentation.OFF to Res.string.fragmentation_off,
                    TlsFragmentation.RECORD to Res.string.fragmentation_record,
                    TlsFragmentation.FRAGMENT to Res.string.fragmentation_fragment,
                ).forEach { (value, label) ->
                    OptionRow(
                        title = stringResource(label),
                        supporting = null,
                        selected = (settings?.fragmentation ?: TlsFragmentation.OFF) == value,
                        onClick = {
                            actions.onSetFragmentation(value)
                            onClose()
                        },
                    )
                }
            }
        }
        SettingsAsk.STACK -> {
            ChoiceDialog(stringResource(Res.string.settings_stack), cancel, onClose) {
                listOf(
                    TunnelStack.MIXED to Res.string.stack_mixed,
                    TunnelStack.SYSTEM to Res.string.stack_system,
                    TunnelStack.GVISOR to Res.string.stack_gvisor,
                ).forEach { (value, label) ->
                    OptionRow(
                        title = stringResource(label),
                        supporting = null,
                        selected = (settings?.stack ?: TunnelStack.MIXED) == value,
                        onClick = {
                            actions.onSetStack(value)
                            onClose()
                        },
                    )
                }
            }
        }
        SettingsAsk.PROXY_PORT -> PortAsk(settings?.proxyPort ?: 2080, actions.onSetProxyPort, onClose)
    }
}

@Composable
private fun ResolverAsk(
    title: String,
    current: String,
    groups: List<Pair<String, List<Pair<String, String>>>>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    platform: Boolean = false,
) {
    var typing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(current) }
    if (typing) {
        val valid = draft.trim().let {
            it == PLATFORM_RESOLVER ||
                it.startsWith("udp://") ||
                it.startsWith("tcp://") ||
                it.startsWith("tls://") ||
                it.startsWith("https://") ||
                it.startsWith("quic://") ||
                it.startsWith("h3://")
        }
        InputDialog(
            title = title,
            value = draft,
            onValueChange = { draft = it },
            label = stringResource(Res.string.dns_custom),
            confirmLabel = stringResource(Res.string.action_save),
            dismissLabel = stringResource(Res.string.action_cancel),
            supporting = if (draft.isNotBlank() && !valid) "udp://, tls://, https://, quic://, h3://" else null,
            isError = draft.isNotBlank() && !valid,
            confirmEnabled = valid,
            onConfirm = {
                onSelect(draft.trim())
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        return
    }
    val known = groups.flatMap { it.second }.map { it.second } + listOf(PLATFORM_RESOLVER)
    ChoiceDialog(title, stringResource(Res.string.action_cancel), onDismiss) {
        if (platform) {
            ResolverCategory(stringResource(Res.string.dns_category_system))
            OptionRow(
                title = stringResource(Res.string.dns_platform),
                supporting = null,
                selected = current == PLATFORM_RESOLVER,
                onClick = {
                    onSelect(PLATFORM_RESOLVER)
                    onDismiss()
                },
            )
        }
        groups.forEach { (category, options) ->
            ResolverCategory(category)
            options.forEach { (label, value) ->
                OptionRow(
                    title = label,
                    supporting = value.substringAfter("://"),
                    selected = current == value,
                    onClick = {
                        onSelect(value)
                        onDismiss()
                    },
                )
            }
        }
        ResolverCategory(stringResource(Res.string.dns_category_custom))
        OptionRow(
            title = stringResource(Res.string.dns_custom),
            supporting = current.takeUnless { it in known },
            selected = current !in known,
            onClick = { typing = true },
        )
    }
}

@Composable
private fun ResolverCategory(text: String) =
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = UiTokens.spacing / 2),
    )

private const val PLATFORM_RESOLVER = "device://network"

@Composable
private fun PortAsk(
    current: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(current.toString()) }
    val port = draft.trim().toIntOrNull()
    val valid = port != null && port in 1024..65535
    InputDialog(
        title = stringResource(Res.string.settings_proxy_port),
        value = draft,
        onValueChange = { draft = it.filter(Char::isDigit).take(5) },
        label = stringResource(Res.string.settings_proxy_port),
        confirmLabel = stringResource(Res.string.action_save),
        dismissLabel = stringResource(Res.string.action_cancel),
        supporting = stringResource(Res.string.settings_port_hint),
        isError = draft.isNotBlank() && !valid,
        confirmEnabled = valid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        onConfirm = {
            if (port != null && valid) onSelect(port)
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun channelLabel(channel: UpdateChannel) =
    stringResource(
        when (channel) {
            UpdateChannel.STABLE -> Res.string.update_channel_stable
            UpdateChannel.CANARY -> Res.string.update_channel_canary
        },
    )

@Composable
private fun updateStatus(update: UpdateSummary): String? {
    val installFault = update.installFault
    val fault = update.fault
    return when {
        update.checking -> stringResource(Res.string.update_checking)
        !update.reachable -> stringResource(Res.string.update_unreachable)
        installFault != null -> installFaultLabel(installFault)
        update.downloading -> stringResource(Res.string.update_downloading, update.availableVersion.orEmpty())
        update.availableVersion != null -> update.availableVersion
        fault != null -> updateFaultLabel(fault)
        update.checked -> stringResource(Res.string.update_none)
        else -> null
    }
}

@Composable
private fun updateFaultLabel(fault: UpdateFault) =
    stringResource(
        when (fault) {
            UpdateFault.UNVERIFIED -> Res.string.update_unverified
            UpdateFault.WRONG_CHANNEL -> Res.string.update_wrong_channel
            UpdateFault.MALFORMED -> Res.string.update_malformed
            UpdateFault.UNSUPPORTED_SCHEMA -> Res.string.update_unsupported_schema
            UpdateFault.EMPTY_FIELD -> Res.string.update_empty_field
            UpdateFault.INSECURE_URL -> Res.string.update_insecure_url
            UpdateFault.BAD_DIGEST -> Res.string.update_bad_digest
        },
    )

@Composable
private fun installFaultLabel(fault: InstallFault) =
    stringResource(
        when (fault) {
            InstallFault.UNREACHABLE -> Res.string.update_unreachable
            InstallFault.TOO_LARGE -> Res.string.update_install_too_large
            InstallFault.DIGEST_MISMATCH -> Res.string.update_install_digest
            InstallFault.CERTIFICATE_MISMATCH -> Res.string.update_install_certificate
            InstallFault.NO_INSTALLER -> Res.string.update_install_denied
        },
    )

@Composable
private fun notificationLabel(detail: NotificationDetail) =
    stringResource(
        when (detail) {
            NotificationDetail.OFF -> Res.string.notification_off
            NotificationDetail.STATUS -> Res.string.notification_status
            NotificationDetail.SPEED -> Res.string.notification_speed
            NotificationDetail.TOTAL -> Res.string.notification_total
            NotificationDetail.BOTH -> Res.string.notification_both
        },
    )

@Composable
private fun dnsModeLabel(mode: DnsMode) =
    stringResource(
        when (mode) {
            DnsMode.AUTO -> Res.string.dns_auto
            DnsMode.IPV4 -> Res.string.dns_ipv4
            DnsMode.IPV6 -> Res.string.dns_ipv6
        },
    )

@Composable
private fun fragmentationLabel(mode: TlsFragmentation) =
    stringResource(
        when (mode) {
            TlsFragmentation.OFF -> Res.string.fragmentation_off
            TlsFragmentation.RECORD -> Res.string.fragmentation_record
            TlsFragmentation.FRAGMENT -> Res.string.fragmentation_fragment
        },
    )

@Composable
private fun stackLabel(stack: TunnelStack) =
    stringResource(
        when (stack) {
            TunnelStack.SYSTEM -> Res.string.stack_system
            TunnelStack.GVISOR -> Res.string.stack_gvisor
            TunnelStack.MIXED -> Res.string.stack_mixed
        },
    )

@Composable
private fun appsSummary(
    mode: AppsMode,
    selectedCount: Int,
): String =
    when (mode) {
        AppsMode.OFF -> stringResource(Res.string.settings_apps_all_vpn)
        AppsMode.BYPASS_SELECTED ->
            selectedCount
                .takeIf { it > 0 }
                ?.let { stringResource(Res.string.settings_apps_bypass_count, it) }
                ?: stringResource(Res.string.settings_apps_all_vpn)
        AppsMode.ONLY_SELECTED ->
            selectedCount
                .takeIf { it > 0 }
                ?.let { stringResource(Res.string.settings_apps_vpn_count, it) }
                ?: stringResource(Res.string.settings_apps_select)
    }

@Composable
private fun AdBlockRow(
    state: ScreenState,
    actions: AppActions,
) {
    val rules = state.ruleSets
    if (!rules.available) {
        if (rules.downloading) {
            ProgressRow(
                title = stringResource(Res.string.rules_downloading),
                supporting = stringResource(Res.string.rules_working_hint),
            )
        } else {
            HydraRow(
                title = stringResource(Res.string.rules_ad_block_download),
                supporting = stringResource(Res.string.rules_ad_block_download_hint),
                leading = HydraIcons.Download,
                onClick = actions.onUpdateRuleSets,
            )
        }
        return
    }
    ToggleRow(
        title = stringResource(Res.string.rules_ad_block),
        supporting =
            stringResource(
                Res.string.rules_ad_block_hint,
                rules.blockedDomains,
                rules.updatedAt.orEmpty(),
            ),
        checked = state.settings?.adBlock == true,
        leading = HydraIcons.Shield,
        onCheckedChange = actions.onSetAdBlock,
    )
    if (rules.downloading) {
        ProgressRow(
            title = stringResource(Res.string.rules_updating),
            supporting = stringResource(Res.string.rules_working_hint),
        )
    } else {
        HydraRow(
            title = stringResource(Res.string.rules_ad_block_update),
            leading = HydraIcons.Refresh,
            onClick = actions.onUpdateRuleSets,
        )
    }
}

@Composable
private fun RussiaDirectRow(
    state: ScreenState,
    actions: AppActions,
) {
    val rules = state.ruleSets
    ToggleRow(
        title = stringResource(Res.string.rules_russia_direct),
        supporting = stringResource(Res.string.rules_russia_direct_hint),
        checked = state.settings?.routeRussiaDirect == true,
        leading = HydraIcons.Globe,
        onCheckedChange = actions.onSetRouteRussiaDirect,
    )
    if (state.settings?.routeRussiaDirect == true) {
        when {
            rules.russiaDownloading -> {
                ProgressRow(
                    title = stringResource(Res.string.rules_updating),
                    supporting = stringResource(Res.string.rules_working_hint),
                )
            }
            rules.russiaAvailable -> {
                HydraRow(
                    title = stringResource(Res.string.rules_russia_geoip_update),
                    supporting =
                        stringResource(
                            Res.string.rules_russia_geoip_hint,
                            rules.russiaNetworks,
                            rules.russiaUpdatedAt.orEmpty(),
                        ),
                    leading = HydraIcons.Refresh,
                    onClick = actions.onUpdateRussiaRuleSets,
                )
            }
            else -> {
                HydraRow(
                    title = stringResource(Res.string.rules_russia_geoip_download),
                    supporting = stringResource(Res.string.rules_russia_geoip_download_hint),
                    leading = HydraIcons.Download,
                    onClick = actions.onUpdateRussiaRuleSets,
                )
            }
        }
    }
}

private enum class BackupIntent { EXPORT, IMPORT }

@Composable
private fun BackupSettings(actions: AppActions) {
    var intent by remember { mutableStateOf<BackupIntent?>(null) }
    var confirmImport by remember { mutableStateOf(false) }
    var passphrase by remember { mutableStateOf("") }
    var resetting by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(UiTokens.groupGap)) {
        HydraRow(
            title = stringResource(Res.string.backup_export),
            supporting = stringResource(Res.string.backup_body),
            leading = HydraIcons.Export,
            onClick = {
                passphrase = ""
                intent = BackupIntent.EXPORT
            },
        )
        HydraRow(
            title = stringResource(Res.string.backup_import),
            leading = HydraIcons.Download,
            onClick = {
                passphrase = ""
                confirmImport = true
            },
        )
        HydraRow(
            title = stringResource(Res.string.settings_reset),
            leading = HydraIcons.Delete,
            onClick = { resetting = true },
        )
    }
    if (confirmImport) {
        ConfirmDialog(
            title = stringResource(Res.string.backup_import_title),
            body = stringResource(Res.string.backup_import_body),
            confirmLabel = stringResource(Res.string.action_continue),
            dismissLabel = stringResource(Res.string.action_cancel),
            destructive = true,
            onConfirm = {
                confirmImport = false
                intent = BackupIntent.IMPORT
            },
            onDismiss = { confirmImport = false },
        )
    }
    intent?.let { open ->
        InputDialog(
            title = stringResource(Res.string.backup_title),
            value = passphrase,
            onValueChange = { passphrase = it },
            label = stringResource(Res.string.backup_passphrase),
            confirmLabel =
                stringResource(
                    if (open == BackupIntent.EXPORT) Res.string.action_export else Res.string.action_import,
                ),
            dismissLabel = stringResource(Res.string.action_cancel),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            onConfirm = {
                if (open == BackupIntent.EXPORT) actions.onExportBackup(passphrase) else actions.onImportBackup(passphrase)
                intent = null
            },
            onDismiss = { intent = null },
        )
    }
    if (resetting) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_reset),
            body = stringResource(Res.string.settings_reset_body),
            confirmLabel = stringResource(Res.string.action_continue),
            dismissLabel = stringResource(Res.string.action_cancel),
            destructive = true,
            onConfirm = {
                actions.onResetSettings()
                resetting = false
            },
            onDismiss = { resetting = false },
        )
    }
}

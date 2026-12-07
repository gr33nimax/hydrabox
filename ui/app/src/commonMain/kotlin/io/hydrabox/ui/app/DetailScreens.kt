package io.hydrabox.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hydrabox.core.projection.Appearance
import io.hydrabox.core.projection.AppsMode
import io.hydrabox.core.projection.Connection
import io.hydrabox.core.projection.Language
import io.hydrabox.core.projection.LogDetail
import io.hydrabox.core.projection.ScreenState
import io.hydrabox.ui.app.resources.*
import io.hydrabox.ui.app.resources.Res
import io.hydrabox.ui.design.ChoiceDialog
import io.hydrabox.ui.design.EmptyState
import io.hydrabox.ui.design.HydraField
import io.hydrabox.ui.design.HydraIcons
import io.hydrabox.ui.design.HydraRow
import io.hydrabox.ui.design.InstalledAppIcon
import io.hydrabox.ui.design.LoadingRows
import io.hydrabox.ui.design.MetricTile
import io.hydrabox.ui.design.OptionRow
import io.hydrabox.ui.design.SectionGroup
import io.hydrabox.ui.design.SegmentedChoice
import io.hydrabox.ui.design.Sparkline
import io.hydrabox.ui.design.ToggleRow
import io.hydrabox.ui.design.TonalAction
import io.hydrabox.ui.design.UiTokens
import io.hydrabox.ui.design.ValueRow
import io.hydrabox.ui.design.WarningStrip
import io.hydrabox.ui.design.tvFocusOutline
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Which apps use the tunnel: compact 3-way segmented mode selector + lazy list of apps. */
@Composable
fun AppsScreen(
    state: ScreenState,
    actions: AppActions,
) {
    val filterState = remember { mutableStateOf("") }
    val filter = filterState.value
    LaunchedEffect(Unit) { actions.onLoadApps() }
    val mode = state.settings?.appsMode ?: AppsMode.BYPASS_SELECTED
    val matching =
        remember(state.apps, filter) {
            state.apps.filter {
                filter.isBlank() || it.label.contains(filter, ignoreCase = true) || it.packageName.contains(filter, ignoreCase = true)
            }
        }
    val chosen = remember(state.apps) { state.apps.count { it.excluded } }
    val full = chosen >= APP_SELECTION_LIMIT
    val visibleApps = remember(matching) { matching.take(APP_LIMIT) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = UiTokens.spacing * 2, vertical = UiTokens.spacing),
        verticalArrangement = Arrangement.spacedBy(UiTokens.groupGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
                SegmentedChoice(
                    options =
                        listOf(
                            AppsMode.OFF to stringResource(Res.string.apps_seg_off),
                            AppsMode.BYPASS_SELECTED to stringResource(Res.string.apps_seg_bypass),
                            AppsMode.ONLY_SELECTED to stringResource(Res.string.apps_seg_only),
                        ),
                    selected = mode,
                    onSelect = actions.onSetAppsMode,
                )
                val modeTitle =
                    stringResource(
                        when (mode) {
                            AppsMode.OFF -> Res.string.apps_mode_off
                            AppsMode.BYPASS_SELECTED -> Res.string.apps_mode_bypass
                            AppsMode.ONLY_SELECTED -> Res.string.apps_mode_only
                        },
                    )
                val modeHint =
                    stringResource(
                        when (mode) {
                            AppsMode.OFF -> Res.string.apps_mode_off_hint
                            AppsMode.BYPASS_SELECTED -> Res.string.apps_mode_bypass_hint
                            AppsMode.ONLY_SELECTED -> Res.string.apps_mode_only_hint
                        },
                    )
                Text(
                    text = "$modeTitle — $modeHint",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = UiTokens.spacing),
                )
                if (state.apps.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing),
                    ) {
                        HydraField(
                            value = filter,
                            onValueChange = { filterState.value = it },
                            label = stringResource(Res.string.apps_search),
                            modifier = Modifier.weight(1f),
                        )
                        if (chosen > 0) {
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    stringResource(Res.string.apps_selected, chosen, APP_SELECTION_LIMIT),
                                    style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = UiTokens.spacing * 1.25f, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (state.apps.isEmpty()) {
            item(key = "empty") {
                Spacer(Modifier.height(UiTokens.spacing))
                if (!state.appsLoaded) {
                    LoadingRows()
                } else {
                    EmptyState(
                        icon = HydraIcons.Apps,
                        title = stringResource(Res.string.apps_title),
                        body = stringResource(Res.string.apps_empty),
                    )
                }
            }
        } else {
            item(key = "spacer") { Spacer(Modifier.height(UiTokens.spacing / 2)) }
            itemsIndexed(visibleApps, key = { _, app -> app.packageName }) { index, app ->
                val active = mode != AppsMode.OFF
                val top = if (index == 0) UiTokens.objectRadius else UiTokens.innerCorner
                val bottom = if (index == visibleApps.lastIndex) UiTokens.objectRadius else UiTokens.innerCorner
                val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
                HydraRow(
                    title = app.label,
                    supporting = app.packageName,
                    shape = shape,
                    titleMaxLines = Int.MAX_VALUE,
                    modifier = Modifier.alpha(if (active) 1f else 0.5f),
                    leadingContent = { InstalledAppIcon(app.packageName, Modifier.size(40.dp)) },
                    onClick = if (active && (app.excluded || !full)) ({ actions.onToggleApp(app.packageName) }) else null,
                    trailing = {
                        androidx.compose.material3.Switch(
                            checked = app.excluded,
                            onCheckedChange = null,
                            enabled = active && (app.excluded || !full),
                        )
                    },
                )
            }
            if (matching.size > APP_LIMIT) {
                item(key = "truncated") {
                    Text(
                        stringResource(Res.string.apps_truncated, APP_LIMIT),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = UiTokens.spacing * 2, vertical = UiTokens.spacing),
                    )
                }
            }
        }
    }
}

/** Live traffic, opened from the home screen rather than owning a tab. */
@Composable
fun TrafficScreen(state: ScreenState) {
    val traffic = (state.connection as? Connection.Connected)?.traffic
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        if (traffic == null || !traffic.available) {
            EmptyState(
                icon = HydraIcons.Traffic,
                title = stringResource(Res.string.traffic_title),
                body = stringResource(Res.string.traffic_unavailable),
            )
            return@Column
        }
        val (down, up) = rememberThroughput(traffic.downlinkRate, traffic.uplinkRate)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Sparkline(
                down = down,
                up = up,
                downLabel = stringResource(Res.string.traffic_down),
                upLabel = stringResource(Res.string.traffic_up),
                modifier = Modifier.padding(UiTokens.spacing * 2),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing), modifier = Modifier.fillMaxWidth()) {
            MetricTile(stringResource(Res.string.traffic_down), traffic.downlink, HydraIcons.Download, Modifier.weight(1f))
            MetricTile(stringResource(Res.string.traffic_up), traffic.uplink, HydraIcons.Upload, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing), modifier = Modifier.fillMaxWidth()) {
            MetricTile(stringResource(Res.string.traffic_down_total), traffic.downlinkTotal, HydraIcons.Download, Modifier.weight(1f))
            MetricTile(stringResource(Res.string.traffic_up_total), traffic.uplinkTotal, HydraIcons.Upload, Modifier.weight(1f))
        }
        SectionGroup {
            HydraRow(
                title = stringResource(Res.string.traffic_connections),
                supporting = traffic.connections.toString(),
                leading = HydraIcons.Connections,
            )
        }
    }
}

@Composable
fun DiagnosticsScreen(
    state: ScreenState,
    actions: AppActions,
    onOpenJournal: () -> Unit,
) {
    val diagnostics = state.diagnostics
    val settings = state.settings
    val pickingLevelState = remember { mutableStateOf(false) }
    val pickingLevel = pickingLevelState.value
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 1.25f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        diagnostics?.lastError?.let { error ->
            WarningStrip(
                text = "${stringResource(Res.string.diagnostics_error)}: $error",
            )
        }
        SectionGroup {
            HydraRow(
                title = stringResource(Res.string.diagnostics_version),
                supporting =
                    listOfNotNull(
                        diagnostics?.appVersion?.takeIf(String::isNotBlank),
                        diagnostics?.coreVersion?.takeIf(String::isNotBlank),
                    ).joinToString(" · "),
                leading = HydraIcons.Shield,
            )
            HydraRow(
                title = stringResource(Res.string.diagnostics_server),
                supporting = diagnostics?.activeServer ?: stringResource(Res.string.server_auto),
                leading = HydraIcons.Server,
            )
            HydraRow(
                title = stringResource(Res.string.diagnostics_dns),
                supporting = diagnostics?.dnsResolver?.takeIf(String::isNotBlank),
                leading = HydraIcons.Globe,
            )
            ValueRow(
                title = stringResource(Res.string.journal_title),
                value = stringResource(Res.string.journal_count, diagnostics?.journal?.size ?: 0),
                leading = HydraIcons.Logs,
                onClick = onOpenJournal,
            )
            ValueRow(
                title = stringResource(Res.string.diagnostics_level),
                value = diagnostics?.level?.uppercase(),
                leading = HydraIcons.Sliders,
                onClick = { pickingLevelState.value = true },
            )
            if (settings?.pprofAvailable == true) {
                ToggleRow(
                    title = stringResource(Res.string.diagnostics_pprof),
                    supporting = stringResource(Res.string.diagnostics_pprof_hint),
                    checked = settings.pprofEnabled,
                    leading = HydraIcons.Traffic,
                    onCheckedChange = actions.onSetPprof,
                )
            }
        }
        TonalAction(stringResource(Res.string.diagnostics_export), onClick = actions.onExportDiagnostics)
    }
    if (pickingLevel) {
        ChoiceDialog(
            title = stringResource(Res.string.diagnostics_level),
            dismissLabel = stringResource(Res.string.action_cancel),
            onDismiss = { pickingLevelState.value = false },
        ) {
            listOf(
                LogDetail.OFF to Res.string.diagnostics_level_off,
                LogDetail.ERROR to Res.string.diagnostics_level_error,
                LogDetail.WARN to Res.string.diagnostics_level_warn,
                LogDetail.INFO to Res.string.diagnostics_level_info,
                LogDetail.DEBUG to Res.string.diagnostics_level_debug,
                LogDetail.TRACE to Res.string.diagnostics_level_trace,
            ).forEach { (value, label) ->
                OptionRow(
                    title = stringResource(label),
                    supporting = null,
                    selected = (state.settings?.logDetail ?: LogDetail.WARN) == value,
                    onClick = {
                        actions.onSetLogDetail(value)
                        pickingLevelState.value = false
                    },
                )
            }
        }
    }
}

private object Project {
    const val CLIENT = "https://github.com/gr33nimax/hydrabox"
    const val SERVER = "https://github.com/gr33nimax/HYDRA-ULTIMATE"
    const val CORE = "https://github.com/gr33nimax/hydracore"
}

@Composable
fun AboutScreen(
    version: String,
    coreVersion: String,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        SectionGroup {
            HydraRow(
                title = stringResource(Res.string.app_name),
                supporting = stringResource(Res.string.about_version, version),
                leading = HydraIcons.Shield,
            )
            HydraRow(
                title = stringResource(Res.string.about_core, coreVersion),
                leading = HydraIcons.Server,
            )
            ValueRow(stringResource(Res.string.about_terms), null, HydraIcons.Document, onOpenTerms)
            ValueRow(stringResource(Res.string.about_privacy), null, HydraIcons.Lock, onOpenPrivacy)
        }
        SectionGroup(title = stringResource(Res.string.about_projects)) {
            AboutLink(stringResource(Res.string.about_project_client), Project.CLIENT, onOpenLink)
            AboutLink(stringResource(Res.string.about_project_server), Project.SERVER, onOpenLink)
            AboutLink(stringResource(Res.string.about_project_core), Project.CORE, onOpenLink)
        }
        Text(
            stringResource(Res.string.about_signature),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = UiTokens.spacing),
        )
    }
}

@Composable
private fun AboutLink(
    title: String,
    url: String,
    onOpenLink: (String) -> Unit,
) = ValueRow(
    title = title,
    value = url.removePrefix("https://"),
    leading = HydraIcons.Link,
    onClick = { onOpenLink(url) },
)

/** Theme visual swatches, language, and TV mode. */
@Composable
fun AppearanceScreen(
    state: ScreenState,
    actions: AppActions,
) {
    val settings = state.settings
    val currentTheme = settings?.appearance ?: Appearance.SYSTEM
    Column(
        verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 1.5f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.spacing * 2),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
            Text(
                text = stringResource(Res.string.appearance_theme),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = UiTokens.spacing),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing),
            ) {
                ThemeSwatchCard(
                    label = stringResource(Res.string.theme_system),
                    selected = currentTheme == Appearance.SYSTEM,
                    bg = MaterialTheme.colorScheme.surfaceContainer,
                    card = MaterialTheme.colorScheme.surfaceContainerHigh,
                    accent = MaterialTheme.colorScheme.primary,
                    split = true,
                    onClick = { actions.onSetAppearance(Appearance.SYSTEM) },
                    modifier = Modifier.weight(1f),
                )
                ThemeSwatchCard(
                    label = stringResource(Res.string.theme_light),
                    selected = currentTheme == Appearance.LIGHT,
                    bg = Color(0xFFF4F9F7),
                    card = Color(0xFFFFFFFF),
                    accent = Color(0xFF006B58),
                    split = false,
                    onClick = { actions.onSetAppearance(Appearance.LIGHT) },
                    modifier = Modifier.weight(1f),
                )
                ThemeSwatchCard(
                    label = stringResource(Res.string.theme_dark),
                    selected = currentTheme == Appearance.DARK,
                    bg = Color(0xFF0E1413),
                    card = Color(0xFF161E1C),
                    accent = Color(0xFF67DBBE),
                    split = false,
                    onClick = { actions.onSetAppearance(Appearance.DARK) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        SectionGroup(stringResource(Res.string.settings_interface)) {
            ToggleRow(
                title = stringResource(Res.string.settings_tv_mode),
                supporting = stringResource(if (settings?.tvModeOverride == null) Res.string.settings_tv_auto else Res.string.settings_tv_manual),
                checked = settings?.tvModeOverride ?: (settings?.tvDetected == true),
                leading = HydraIcons.Sliders,
                onCheckedChange = { actions.onSetTvMode(it) },
            )
            if (settings?.tvModeOverride != null) {
                ValueRow(
                    title = stringResource(Res.string.settings_tv_reset),
                    value = null,
                    leading = HydraIcons.Refresh,
                    onClick = { actions.onSetTvMode(null) },
                )
            }
        }
        if (settings?.languageChoice != true) return@Column
        SectionGroup(stringResource(Res.string.appearance_language)) {
            listOf(
                Language.SYSTEM to Res.string.language_system,
                Language.RUSSIAN to Res.string.language_ru,
                Language.ENGLISH to Res.string.language_en,
            ).forEach { (value, label) ->
                OptionRow(
                    title = stringResource(label),
                    supporting = null,
                    selected = (settings.language) == value,
                    onClick = { actions.onSetLanguage(value) },
                )
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    label: String,
    selected: Boolean,
    bg: Color,
    card: Color,
    accent: Color,
    split: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier.tvFocusOutline(),
    ) {
        Column(
            modifier = Modifier.padding(UiTokens.spacing * 1.25f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                if (split) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFF4F9F7)))
                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF0E1413)))
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(percent = 50)).background(accent))
                    Box(Modifier.size(20.dp, 10.dp).clip(RoundedCornerShape(4.dp)).background(card))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val APP_LIMIT = 200
private const val APP_SELECTION_LIMIT = 128

@Composable
private fun rememberThroughput(
    down: Long,
    up: Long,
): Pair<List<Long>, List<Long>> {
    val downs = remember { mutableStateListOf<Long>() }
    val ups = remember { mutableStateListOf<Long>() }
    val latest = rememberUpdatedState(down to up)
    LaunchedEffect(Unit) {
        while (true) {
            downs += latest.value.first
            ups += latest.value.second
            while (downs.size > TRAFFIC_SAMPLES) downs.removeAt(0)
            while (ups.size > TRAFFIC_SAMPLES) ups.removeAt(0)
            delay(1000)
        }
    }
    return downs to ups
}

private const val TRAFFIC_SAMPLES = 60

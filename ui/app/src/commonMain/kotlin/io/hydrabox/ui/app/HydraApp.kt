package io.hydrabox.ui.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.hydrabox.core.projection.Appearance
import io.hydrabox.core.projection.ScreenState
import io.hydrabox.ui.app.resources.*
import io.hydrabox.ui.app.resources.Res
import io.hydrabox.ui.design.AppShell
import io.hydrabox.ui.design.ConfirmDialog
import io.hydrabox.ui.design.DetailScreen
import io.hydrabox.ui.design.HydraIcons
import io.hydrabox.ui.design.HydraTheme
import io.hydrabox.ui.design.LoadingRows
import io.hydrabox.ui.design.RefreshButton
import io.hydrabox.ui.design.ShellDestination
import io.hydrabox.ui.design.TvPresentation
import io.hydrabox.ui.design.UiTokens
import io.hydrabox.ui.design.WindowClass
import io.hydrabox.ui.design.tvFocusOutline
import org.jetbrains.compose.resources.stringResource

enum class Tab { HOME, SERVERS, SETTINGS }

sealed interface Route {
    data object Main : Route

    data object Sources : Route

    data object Traffic : Route

    data object Apps : Route

    data object Routing : Route

    data object Dns : Route

    data object Network : Route

    data object Updates : Route

    data object Diagnostics : Route

    data object Journal : Route

    data object About : Route

    data object Appearance : Route

    data class Document(
        val privacy: Boolean,
    ) : Route
}

class AppNavigation {
    var tab by mutableStateOf(Tab.HOME)
    var route by mutableStateOf<Route>(Route.Main)
        private set
    private val stack = mutableListOf<Route>()

    fun open(next: Route) {
        if (route == next) return
        stack += route
        route = next
    }

    /** True when the gesture was consumed here. */
    fun back(): Boolean {
        if (route == Route.Main) return false
        route = stack.removeLastOrNull() ?: Route.Main
        return true
    }
}

@Composable
private fun HydraAppContent(
    state: ScreenState,
    actions: AppActions = AppActions(),
    navigation: AppNavigation = remember { AppNavigation() },
    versionName: String = "",
    coreVersion: String = "",
) {
    val appearance = state.settings?.appearance ?: Appearance.SYSTEM
    val dark =
        when (appearance) {
            Appearance.SYSTEM -> isSystemInDarkTheme()
            Appearance.LIGHT -> false
            Appearance.DARK -> true
        }
    HydraTheme(dark = dark, platformColours = appearance == Appearance.SYSTEM) {
        val snackbar = remember { SnackbarHostState() }
        var dismissedUpdate by remember { mutableStateOf<String?>(null) }
        var postponed by remember { mutableStateOf(false) }
        var welcomeSeen by remember { mutableStateOf(false) }
        val onboardingStep =
            when {
                !state.legalAccepted && !welcomeSeen -> OnboardingStep.WELCOME
                !state.legalAccepted -> OnboardingStep.LEGAL
                else -> OnboardingStep.SUBSCRIPTION
            }
        if (!state.onboardingComplete && !postponed && navigation.route !is Route.Document) {
            OnboardingFlow(
                state = state,
                actions = actions,
                step = onboardingStep,
                onStep = { next -> if (next != OnboardingStep.WELCOME) welcomeSeen = true },
                onOpenTerms = { navigation.open(Route.Document(privacy = false)) },
                onOpenPrivacy = { navigation.open(Route.Document(privacy = true)) },
                onFinish = {
                    postponed = true
                    navigation.tab = Tab.HOME
                },
            )
            return@HydraTheme
        }
        val offered = state.update.availableReleaseTag ?: state.update.availableVersion
        if (offered != null && offered != dismissedUpdate && navigation.route != Route.Updates) {
            ConfirmDialog(
                title = stringResource(Res.string.update_available_title),
                body = stringResource(Res.string.update_available_body, state.update.availableVersion.orEmpty()),
                confirmLabel = stringResource(Res.string.update_open_settings),
                dismissLabel = stringResource(Res.string.update_later),
                onConfirm = {
                    dismissedUpdate = offered
                    navigation.open(Route.Updates)
                },
                onDismiss = { dismissedUpdate = offered },
            )
        }
        if (!state.storageRead && state.hasSources) {
            Column(
                verticalArrangement = Arrangement.spacedBy(UiTokens.spacing),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = UiTokens.spacing * 2, vertical = UiTokens.spacing * 2),
            ) {
                LoadingRows(3)
            }
            return@HydraTheme
        }

        NoticeHost(state, actions, snackbar)
        var addingSource by remember { mutableStateOf(false) }

        when (val route = navigation.route) {
            Route.Main -> {
                MainShell(state, actions, navigation, snackbar, versionName)
            }

            is Route.Document -> {
                Detail(
                    title = stringResource(if (route.privacy) Res.string.about_privacy else Res.string.about_terms),
                    navigation = navigation,
                    snackbar = snackbar,
                ) {
                    DocumentText(
                        stringResource(if (route.privacy) Res.string.legal_privacy_body else Res.string.legal_terms_body),
                    )
                }
            }

            Route.Sources -> {
                Detail(
                    title = stringResource(Res.string.sources_title),
                    navigation = navigation,
                    snackbar = snackbar,
                    actions = {
                        if (state.sources.size > 1) {
                            RefreshButton(
                                busy = state.busy.source,
                                contentDescription = stringResource(Res.string.sources_refresh_all),
                                onClick = { state.sources.forEach { actions.onRefreshSource(it.id) } },
                            )
                        }
                    },
                    floatingActionButton = {
                        if (state.sources.isNotEmpty()) {
                            ExtendedFloatingActionButton(
                                onClick = { addingSource = true },
                                icon = { Icon(HydraIcons.Add, contentDescription = null) },
                                text = { Text(stringResource(Res.string.action_add)) },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.tvFocusOutline(),
                            )
                        }
                    },
                ) {
                    SourcesScreen(
                        state = state,
                        actions = actions,
                        onOpenServers = {
                            navigation.back()
                            navigation.tab = Tab.SERVERS
                        },
                        adding = addingSource,
                        onOpenAdd = { addingSource = true },
                        onCloseAdd = { addingSource = false },
                        snackbar = snackbar,
                    )
                }
            }

            Route.Traffic -> {
                Detail(stringResource(Res.string.traffic_title), navigation, snackbar = snackbar) {
                    TrafficScreen(state)
                }
            }

            Route.Apps -> {
                Detail(stringResource(Res.string.apps_title), navigation, scrollable = false, snackbar = snackbar) {
                    AppsScreen(state, actions)
                }
            }

            Route.Routing -> {
                Detail(stringResource(Res.string.settings_routing), navigation, snackbar = snackbar) {
                    RoutingSettingsScreen(state, actions)
                }
            }

            Route.Dns -> {
                Detail(stringResource(Res.string.settings_dns), navigation, snackbar = snackbar) {
                    DnsSettingsScreen(state, actions)
                }
            }

            Route.Network -> {
                Detail(stringResource(Res.string.settings_network), navigation, snackbar = snackbar) {
                    NetworkSettingsScreen(state, actions)
                }
            }

            Route.Updates -> {
                Detail(stringResource(Res.string.settings_updates), navigation, snackbar = snackbar) {
                    UpdatesSettingsScreen(state, actions)
                }
            }

            Route.Diagnostics -> {
                Detail(stringResource(Res.string.diagnostics_title), navigation, snackbar = snackbar) {
                    DiagnosticsScreen(state, actions, onOpenJournal = { navigation.open(Route.Journal) })
                }
            }

            Route.Journal -> {
                Detail(
                    title = stringResource(Res.string.journal_title),
                    navigation = navigation,
                    scrollable = false,
                    snackbar = snackbar,
                    actions = {
                        IconButton(onClick = actions.onExportDiagnostics, modifier = Modifier.tvFocusOutline()) {
                            Icon(HydraIcons.Export, contentDescription = stringResource(Res.string.diagnostics_export))
                        }
                        IconButton(onClick = actions.onClearJournal, modifier = Modifier.tvFocusOutline()) {
                            Icon(HydraIcons.Delete, contentDescription = stringResource(Res.string.journal_clear))
                        }
                    },
                ) {
                    JournalScreen(state.diagnostics?.journal.orEmpty())
                }
            }

            Route.Appearance -> {
                Detail(stringResource(Res.string.settings_appearance), navigation, snackbar = snackbar) {
                    AppearanceScreen(state, actions)
                }
            }

            Route.About -> {
                Detail(stringResource(Res.string.settings_about), navigation, snackbar = snackbar) {
                    AboutScreen(
                        version = versionName,
                        coreVersion = coreVersion,
                        onOpenTerms = { navigation.open(Route.Document(privacy = false)) },
                        onOpenPrivacy = { navigation.open(Route.Document(privacy = true)) },
                        onOpenLink = actions.onOpenLink,
                    )
                }
            }
        }
    }
}

@Composable
private fun MainShell(
    state: ScreenState,
    actions: AppActions,
    navigation: AppNavigation,
    snackbar: SnackbarHostState,
    versionName: String = "",
) {
    val destinations =
        listOf(
            ShellDestination(stringResource(Res.string.nav_home), HydraIcons.Shield),
            ShellDestination(
                stringResource(Res.string.nav_servers),
                HydraIcons.Server,
                attention = state.sources.any { it.problem != null },
            ),
            ShellDestination(stringResource(Res.string.nav_settings), HydraIcons.Sliders),
        )
    AppShell(
        destinations = destinations,
        selected = navigation.tab.ordinal,
        onSelect = { navigation.tab = Tab.entries[it] },
        snackbarHostState = snackbar,
    ) { page, shell ->
        val tab = Tab.entries[page]
        key(tab) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(if (tab == Tab.SERVERS) Modifier else Modifier.verticalScroll(rememberScrollState())),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier =
                        (
                            if (shell.width == WindowClass.COMPACT) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier.widthIn(max = 720.dp).fillMaxWidth()
                            }
                        ).padding(
                            top = if (tab == Tab.SETTINGS) UiTokens.spacing else 0.dp,
                            bottom = when (tab) {
                                Tab.HOME -> shell.bottomPadding
                                Tab.SERVERS -> 0.dp
                                Tab.SETTINGS -> shell.bottomPadding + UiTokens.spacing * 4
                            },
                        ),
                ) {
                    when (tab) {
                        Tab.HOME -> {
                            HomeScreen(
                                state = state,
                                actions = actions,
                                onOpenServers = { navigation.tab = Tab.SERVERS },
                                onOpenTraffic = { navigation.open(Route.Traffic) },
                                onAddSource = { navigation.open(Route.Sources) },
                                onOpenSources = { navigation.open(Route.Sources) },
                                onOpenMode = { navigation.tab = Tab.SETTINGS },
                                width = shell.widthDp,
                                height = (shell.height - shell.bottomPadding).coerceAtLeast(0.dp),
                            )
                        }

                        Tab.SERVERS -> {
                            ServersScreen(
                                state = state,
                                actions = actions,
                                onOpenSources = { navigation.open(Route.Sources) },
                                contentPadding = PaddingValues(top = UiTokens.spacing, bottom = shell.bottomPadding + UiTokens.spacing * 3),
                            )
                        }

                        Tab.SETTINGS -> {
                            SettingsScreen(
                                state = state,
                                actions = actions,
                                versionName = versionName,
                                onOpenApps = { navigation.open(Route.Apps) },
                                onOpenRouting = { navigation.open(Route.Routing) },
                                onOpenDns = { navigation.open(Route.Dns) },
                                onOpenNetwork = { navigation.open(Route.Network) },
                                onOpenUpdates = { navigation.open(Route.Updates) },
                                onOpenDiagnostics = { navigation.open(Route.Diagnostics) },
                                onOpenAbout = { navigation.open(Route.About) },
                                onOpenAppearance = { navigation.open(Route.Appearance) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Detail(
    title: String,
    navigation: AppNavigation,
    scrollable: Boolean = true,
    snackbar: SnackbarHostState? = null,
    floatingActionButton: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) = DetailScreen(
    title = title,
    onBack = { navigation.back() },
    backLabel = stringResource(Res.string.action_back),
    snackbarHostState = snackbar,
    floatingActionButton = floatingActionButton,
    actions = actions,
) {
    if (scrollable) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { content() }
    } else {
        content()
    }
}

@Composable
private fun NoticeHost(
    state: ScreenState,
    actions: AppActions,
    snackbar: SnackbarHostState,
) {
    val notice = state.notice
    val text = notice?.let { noticeText(it) }
    LaunchedEffect(notice) {
        if (text != null) {
            snackbar.showSnackbar(text)
            actions.onNoticeShown()
        }
    }
}

@Composable
fun HydraApp(
    state: ScreenState,
    actions: AppActions = AppActions(),
    navigation: AppNavigation = remember { AppNavigation() },
    versionName: String = "",
    coreVersion: String = "",
) {
    val tv = state.settings?.let { it.tvModeOverride ?: it.tvDetected } == true
    TvPresentation(tv) { HydraAppContent(state, actions, navigation, versionName, coreVersion) }
}

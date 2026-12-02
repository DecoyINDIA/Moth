package com.moth.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moth.app.R
import kotlin.math.ceil

internal enum class MothRoute { TODAY, HISTORY, ACTIVITIES, SETTINGS, RECAP, DAILY_RECAP, PROFILE, VOICE, FEEDS, OVERLAY, CITY, PRIVACY, ACCESSIBILITY, HELP, ABOUT, LICENSES }

/** App UI entry point. All meaningful actions cross the typed callback boundary. */
@Composable
fun MothApp(state: MothUiState, onAction: (MothAction) -> Unit) {
    MothTheme(state.preferences.theme) {
        CompositionLocalProvider(
            LocalMothHaptics provides state.preferences.haptics,
            LocalMothReducedMotion provides state.preferences.reducedMotion,
        ) {
            when {
                state.isLoading -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        MothMark(size = 88.dp)
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        Text(stringResource(R.string.loading_label), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                state.settingsRecoveryRequired -> MothRecoveryScreen(state, onAction)
                !state.preferences.onboardingCompleted -> OnboardingScreen(state, onAction)
                else -> MothNavigation(state, onAction)
            }
        }
    }
}

@Composable
private fun MothNavigation(state: MothUiState, onAction: (MothAction) -> Unit) {
    val historyState = rememberSaveableStateHolder()
    var route by rememberSaveable { mutableStateOf(MothRoute.TODAY) }
    var backStack by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var selectedSession by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDayIso by rememberSaveable { mutableStateOf(DailyRecaps.todayKey()) }
    var pendingRecap by rememberSaveable { mutableStateOf(false) }
    var priorSession by rememberSaveable { mutableStateOf<String?>(null) }
    val rootRoutes = setOf(MothRoute.TODAY, MothRoute.HISTORY, MothRoute.ACTIVITIES, MothRoute.SETTINGS)
    val restricted = state.preferences.ageBand == AgeBand.UNDER_13
    val snackbarHost = remember { SnackbarHostState() }
    val touchFeedback = mothTouchFeedback()
    val routeOffset = with(LocalDensity.current) { 10.dp.roundToPx() }
    fun navigate(destination: MothRoute) {
        if (destination == route) return
        backStack = if (destination in rootRoutes) emptyList() else backStack + route.name
        route = destination
    }
    fun goBack() {
        route = backStack.lastOrNull()?.let(MothRoute::valueOf) ?: MothRoute.TODAY
        backStack = backStack.dropLast(1)
    }
    fun openSession(id: String) { selectedSession = id; navigate(MothRoute.RECAP) }
    fun openDay(isoDate: String) { selectedDayIso = isoDate; navigate(MothRoute.DAILY_RECAP) }
    LaunchedEffect(restricted) {
        if (restricted) {
            val allowed = setOf(MothRoute.TODAY, MothRoute.SETTINGS, MothRoute.PRIVACY, MothRoute.PROFILE, MothRoute.ABOUT, MothRoute.LICENSES)
            backStack = backStack.filter { MothRoute.valueOf(it) in allowed }
            if (route !in allowed) navigate(MothRoute.TODAY)
        }
    }
    LaunchedEffect(state.notice) {
        state.notice?.let { snackbarHost.showSnackbar(it, withDismissAction = true); onAction(MothAction.DismissNotice) }
    }
    LaunchedEffect(pendingRecap, state.timer.phase, state.sessions.firstOrNull()?.id) {
        if (pendingRecap && state.timer.phase == TimerPhase.IDLE) {
            state.sessions.maxByOrNull { it.startedAtEpochMillis }?.takeIf { it.id != priorSession }?.let { openSession(it.id) }
            pendingRecap = false
        }
    }
    BackHandler(enabled = route !in rootRoutes) { goBack() }
    BackHandler(enabled = route in rootRoutes && route != MothRoute.TODAY) { navigate(MothRoute.TODAY) }
    val mainTabs = if (restricted) listOf(MothRoute.TODAY, MothRoute.SETTINGS) else listOf(MothRoute.TODAY, MothRoute.HISTORY, MothRoute.ACTIVITIES, MothRoute.SETTINGS)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 66.dp).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (route !in rootRoutes) {
                    val back = stringResource(R.string.back_label)
                    IconButton(onClick = { touchFeedback(); goBack() }, modifier = Modifier.semantics { contentDescription = back }) { MothGlyph(Glyph.BACK) }
                    Text(routeTitle(route), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                } else {
                    val localLabel = stringResource(R.string.local_label)
                    val compactStatus = LocalDensity.current.fontScale >= 1.5f
                    MothMark(size = 34.dp)
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Box(Modifier.clearAndSetSemantics { if (compactStatus) contentDescription = localLabel }) {
                        MothGlyph(Glyph.PRIVACY, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!compactStatus) Text(localLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        bottomBar = {
            if (route in rootRoutes) Column {
                val selectTab: (MothRoute) -> Unit = { destination ->
                    if (destination != route) { touchFeedback(); navigate(destination) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (LocalDensity.current.fontScale >= 1.5f) {
                    LargeTextNavigation(mainTabs, route, selectTab)
                } else {
                    val colors = MaterialTheme.colorScheme
                    NavigationBar(containerColor = colors.surfaceContainerLow, tonalElevation = 0.dp) {
                        mainTabs.forEach { destination ->
                            NavigationBarItem(
                                selected = route == destination,
                                onClick = { selectTab(destination) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.onTertiary,
                                    selectedTextColor = colors.onSurface,
                                    indicatorColor = colors.tertiary,
                                    unselectedIconColor = colors.onSurfaceVariant,
                                    unselectedTextColor = colors.onSurfaceVariant,
                                ),
                                icon = { MothGlyph(routeGlyph(destination), tint = LocalContentColor.current) },
                                label = { Text(routeTitle(destination)) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            @Composable fun RouteContent(target: MothRoute) {
                when (target) {
                    MothRoute.TODAY -> TodayScreen(state, onAction = { action ->
                        if (action == MothAction.FinishTimer) { priorSession = state.sessions.maxByOrNull { it.startedAtEpochMillis }?.id; pendingRecap = true }
                        onAction(action)
                    }, navigate = ::navigate, openSession = ::openSession, openDay = ::openDay)
                    MothRoute.HISTORY -> historyState.SaveableStateProvider(MothRoute.HISTORY.name) {
                        HistoryScreen(state, openSession = ::openSession, goToday = { navigate(MothRoute.TODAY) }, openDay = ::openDay)
                    }
                    MothRoute.ACTIVITIES -> ActivitiesScreen(state, onAction)
                    MothRoute.SETTINGS -> SettingsScreen(state, ::navigate)
                    MothRoute.RECAP -> RecapScreen(state.sessions.firstOrNull { it.id == selectedSession }, state.activities, onAction, { navigate(MothRoute.ACTIVITIES) }, preferences = state.preferences, onDeleted = ::goBack)
                    MothRoute.DAILY_RECAP -> DailyRecapScreen(selectedDayIso, state.sessions, state.activities, ::openSession) { navigate(MothRoute.ACTIVITIES) }
                    MothRoute.PROFILE -> MothPage { AgeRegionContent(state.preferences, onAction) }
                    MothRoute.VOICE -> MothPage { VoiceContent(state.preferences, onAction) }
                    MothRoute.FEEDS -> FeedsScreen(state, onAction)
                    MothRoute.OVERLAY -> OverlayScreen(state, onAction)
                    MothRoute.CITY -> ComparisonScreen(state, onAction)
                    MothRoute.PRIVACY -> PrivacyScreen(state, onAction)
                    MothRoute.ACCESSIBILITY -> AccessibilityScreen(state, onAction)
                    MothRoute.HELP -> HelpScreen(state, onAction)
                    MothRoute.ABOUT -> AboutScreen(state, openNotices = { navigate(MothRoute.LICENSES) })
                    MothRoute.LICENSES -> NoticesScreen(state, onAction)
                }
            }
            if (state.preferences.reducedMotion) RouteContent(route)
            else AnimatedContent(
                targetState = route,
                transitionSpec = {
                    (fadeIn(tween(190)) + slideInVertically(tween(190)) { routeOffset }) togetherWith fadeOut(tween(90))
                },
                label = "Moth navigation",
            ) { RouteContent(it) }
        }
    }
}

/** Large text gets full labels in measured columns, with no change to the user's text scale. */
@Composable
private fun LargeTextNavigation(tabs: List<MothRoute>, selected: MothRoute, onSelect: (MothRoute) -> Unit) {
    val labels = tabs.associateWith { routeTitle(it) }
    val measurer = rememberTextMeasurer()
    val labelStyle = LocalTextStyle.current.merge(MaterialTheme.typography.labelLarge).copy(textAlign = TextAlign.Center)
    val labelLayouts = labels.mapValues { (_, label) ->
        measurer.measure(AnnotatedString(label), style = labelStyle, softWrap = false, maxLines = 1)
    }
    // Use whole font-metric pixels for column selection and line-height reservation
    // without reducing the user's text scale.
    val labelWidthsPx = labelLayouts.mapValues { (_, layout) -> ceil(layout.multiParagraph.maxIntrinsicWidth).toInt() }
    val labelHeightPx = labelLayouts.values.maxOf { ceil(it.multiParagraph.height).toInt() }
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).navigationBarsPadding().padding(8.dp).selectableGroup()) {
        val rowGapPx = with(density) { 8.dp.roundToPx() }
        val cellPaddingPx = with(density) { 12.dp.roundToPx() }
        val twoColumnLabelWidthPx = (constraints.maxWidth - rowGapPx) / 2 - 2 * cellPaddingPx
        val twoColumnsFit = twoColumnLabelWidthPx >= labelWidthsPx.values.max()
        val columns = if (twoColumnsFit) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { destination ->
                        val active = destination == selected
                        val background = if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerLow
                        val foreground = if (active) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        Column(
                            modifier = Modifier.weight(1f).heightIn(min = 76.dp).clip(RoundedCornerShape(16.dp)).background(background)
                                .selectable(selected = active, role = Role.Tab, onClick = { onSelect(destination) })
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        ) {
                            MothGlyph(routeGlyph(destination), tint = foreground)
                            Text(
                                labels.getValue(destination), style = labelStyle, color = foreground,
                                // Keep centered drawing and text semantics under the same bounded width.
                                modifier = Modifier.fillMaxWidth()
                                    .heightIn(min = with(density) { labelHeightPx.toDp() }),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun routeGlyph(route: MothRoute): Glyph = when (route) {
    MothRoute.TODAY -> Glyph.TODAY
    MothRoute.HISTORY -> Glyph.HISTORY
    MothRoute.ACTIVITIES -> Glyph.ACTIVITIES
    else -> Glyph.SETTINGS
}

@Composable
private fun routeTitle(route: MothRoute): String = stringResource(when (route) {
    MothRoute.TODAY -> R.string.today_tab; MothRoute.HISTORY -> R.string.history_tab
    MothRoute.ACTIVITIES -> R.string.activities_tab; MothRoute.SETTINGS -> R.string.settings_tab
    MothRoute.RECAP -> R.string.recap_title; MothRoute.DAILY_RECAP -> R.string.daily_recap_title
    MothRoute.PROFILE -> R.string.age_region_title
    MothRoute.VOICE -> R.string.voice_settings; MothRoute.FEEDS -> R.string.supported_feeds
    MothRoute.OVERLAY -> R.string.floating_bar; MothRoute.CITY -> R.string.city_comparison
    MothRoute.PRIVACY -> R.string.privacy_read; MothRoute.ACCESSIBILITY -> R.string.accessibility_title
    MothRoute.HELP -> R.string.troubleshooting_title; MothRoute.ABOUT -> R.string.settings_product
    MothRoute.LICENSES -> R.string.about_licenses
})

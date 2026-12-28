package com.duxtami.rapleify.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.duxtami.rapleify.data.model.NavBarStyle
import com.duxtami.rapleify.ui.components.TechnicalLimitationSheet
import com.duxtami.rapleify.ui.glass.GlassNavItem
import com.duxtami.rapleify.ui.glass.LocalAppBackdrop
import com.duxtami.rapleify.ui.glass.LocalGlassEffectConfig
import com.duxtami.rapleify.ui.glass.RapleifyGlassNavBar
import com.duxtami.rapleify.ui.glass.backdrop.backdrops.layerBackdrop
import com.duxtami.rapleify.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.duxtami.rapleify.ui.glass.isGlassAllowed
import com.duxtami.rapleify.ui.glass.rememberRapleifyGlassConfig
import com.duxtami.rapleify.ui.screens.CustomizeScreen
import com.duxtami.rapleify.ui.screens.HomeScreen
import com.duxtami.rapleify.ui.screens.SettingsScreen
import com.duxtami.rapleify.ui.screens.ShizukuScreen
import com.duxtami.rapleify.ui.theme.TabSymbol
import com.duxtami.rapleify.ui.theme.AppSymbol
import com.duxtami.rapleify.viewmodel.RapleifyUiState
import com.duxtami.rapleify.viewmodel.RapleifyViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val ROUTE_SETTINGS = "settings"

private enum class RapleifyTab(
    val route: String,
    val label: String,
    val selectedIcon: AppSymbol,
    val unselectedIcon: AppSymbol
) {
    HOME("home", "Home", AppSymbol.Home, AppSymbol.HomeOutline),
    CUSTOMIZE("customize", "Customize", AppSymbol.Tune, AppSymbol.TuneOutline),
    SHIZUKU("shizuku", "Shizuku", AppSymbol.Security, AppSymbol.SecurityOutline)
}

@Composable
fun RapleifyApp(
    state: RapleifyUiState,
    viewModel: RapleifyViewModel,
    onRequestPhonePermission: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != ROUTE_SETTINGS
    val selectedTabIndex = remember(currentRoute) {
        RapleifyTab.entries.indexOfFirst { it.route == currentRoute }.takeIf { it >= 0 } ?: 0
    }
    val navItems = remember {
        RapleifyTab.entries.map { tab ->
            GlassNavItem(
                route = tab.route,
                label = tab.label,
                selectedIcon = tab.selectedIcon,
                unselectedIcon = tab.unselectedIcon
            )
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val appBackdrop = rememberLayerBackdrop()
    val glassConfig = rememberRapleifyGlassConfig()
    val useGlassBackdrop = isGlassAllowed()

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateToTab: (RapleifyTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSettings: () -> Unit = {
        navController.navigate(ROUTE_SETTINGS) {
            launchSingleTop = true
        }
    }

    val isGlassNav = state.prefs.navBarStyle == NavBarStyle.LIQUID_GLASS

    val navContent: @Composable (Modifier) -> Unit = { navModifier ->
        NavHost(
            navController = navController,
            startDestination = RapleifyTab.HOME.route,
            modifier = navModifier,
            enterTransition = {
                if (targetState.destination.route == ROUTE_SETTINGS) {
                    slideIntoContainer(SlideDirection.Start, tween(330))
                } else fadeIn(tween(180))
            },
            exitTransition = {
                if (targetState.destination.route == ROUTE_SETTINGS) {
                    slideOutOfContainer(SlideDirection.Start, tween(330)) { it / 4 } + fadeOut(tween(300))
                } else fadeOut(tween(120))
            },
            popEnterTransition = {
                if (initialState.destination.route == ROUTE_SETTINGS) {
                    slideIntoContainer(SlideDirection.End, tween(300)) { it / 4 } + fadeIn(tween(240))
                } else fadeIn(tween(180))
            },
            popExitTransition = {
                if (initialState.destination.route == ROUTE_SETTINGS) {
                    slideOutOfContainer(SlideDirection.End, tween(300))
                } else fadeOut(tween(120))
            }
        ) {
            composable(RapleifyTab.HOME.route) {
                HomeScreen(
                    state = state,
                    onOpenSettings = openSettings,
                    onRequestShizukuPermission = viewModel::requestShizukuPermission,
                    onRequestPhonePermission = onRequestPhonePermission,
                    onApplyMode = viewModel::applyNetworkMode,
                    onNavigateToCustomize = { navigateToTab(RapleifyTab.CUSTOMIZE) },
                    onNavigateToShizuku = { navigateToTab(RapleifyTab.SHIZUKU) }
                )
            }

            composable(RapleifyTab.CUSTOMIZE.route) {
                CustomizeScreen(
                    state = state,
                    onOpenSettings = openSettings,
                    onSelectSubId = viewModel::selectSubId,
                    onApplyMode = viewModel::applyNetworkMode,
                    onToggleHideLtePlus = viewModel::toggleHideLtePlus,
                    onToggleHideDataRatWhenOff = viewModel::toggleHideDataRatWhenOff,
                    onApplyCarrierName = viewModel::applyCarrierName,
                    onResetCarrierName = viewModel::resetCarrierName,
                    onToggleStatusBarIcon = viewModel::toggleStatusBarIcon,
                    onShowAllIcons = viewModel::showAllStatusBarIcons,
                    onToggleBatteryPercent = viewModel::toggleBatteryPercent,
                    onToggleClockSeconds = viewModel::toggleClockSeconds,
                    onSetFontWeight = viewModel::setFontWeightPreset,
                    onSetFontScale = viewModel::setFontScalePreset,
                    onResetTextStyle = viewModel::resetTextStyle,
                    onRestoreDefaults = viewModel::restoreDefaults,
                    onOpenLimitationSheet = viewModel::openLimitationSheet
                )
            }

            composable(RapleifyTab.SHIZUKU.route) {
                ShizukuScreen(
                    state = state,
                    onOpenSettings = openSettings,
                    onRefresh = viewModel::refreshAll,
                    onRequestPermission = viewModel::requestShizukuPermission,
                    onReconnect = viewModel::reconnectShizuku,
                    onOpenShizuku = {
                        val intent = viewModel.getShizukuLaunchIntent()
                        if (intent != null) {
                            runCatching {
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        } else {
                            viewModel.refreshAll()
                        }
                    },
                    onCollectDiagnostics = viewModel::collectDiagnostics,
                    onNotify = { msg ->
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetNavBarStyle = viewModel::setNavBarStyle,
                    onSetIconStyle = viewModel::setIconStyle,
                    onSetAppFont = viewModel::setAppFont,
                    onImportFont = viewModel::importFont,
                    onRemoveFont = viewModel::removeFont,
                    onOpenLimitationSheet = viewModel::openLimitationSheet
                )
            }
        }
    }

    if (isGlassNav) {
        CompositionLocalProvider(
            LocalAppBackdrop provides appBackdrop,
            LocalGlassEffectConfig provides glassConfig
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Content layer recorded into appBackdrop so the floating glass nav bar
                // blurs and refracts scrolling cards in real time.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .then(
                            if (useGlassBackdrop && showBottomBar) {
                                Modifier.layerBackdrop(appBackdrop)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    navContent(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    )
                }

                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    RapleifyGlassNavBar(
                        items = navItems,
                        selectedIndex = selectedTabIndex,
                        onItemSelected = { index ->
                            RapleifyTab.entries.getOrNull(index)?.let(navigateToTab)
                        }
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (showBottomBar) 100.dp else 16.dp
                        )
                )
            }
        }
    } else {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        RapleifyTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    TabSymbol(
                                        symbol = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            navContent(Modifier.padding(innerPadding))
        }
    }

    if (state.showLimitationSheet) {
        TechnicalLimitationSheet(onDismiss = viewModel::dismissLimitationSheet)
    }
}

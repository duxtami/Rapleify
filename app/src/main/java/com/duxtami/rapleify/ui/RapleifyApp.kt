package com.duxtami.rapleify.ui

import android.content.Intent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.duxtami.rapleify.ui.components.TechnicalLimitationSheet
import com.duxtami.rapleify.ui.screens.AboutScreen
import com.duxtami.rapleify.ui.screens.CustomizeScreen
import com.duxtami.rapleify.ui.screens.HomeScreen
import com.duxtami.rapleify.ui.screens.ShizukuScreen
import com.duxtami.rapleify.viewmodel.RapleifyUiState
import com.duxtami.rapleify.viewmodel.RapleifyViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private enum class RapleifyDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    CUSTOMIZE("customize", "Customize", Icons.Rounded.Tune, Icons.Outlined.Tune),
    SHIZUKU("shizuku", "Shizuku", Icons.Rounded.Security, Icons.Outlined.Security),
    ABOUT("about", "About", Icons.Rounded.Info, Icons.Outlined.Info)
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateTo: (RapleifyDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                RapleifyDestination.entries.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTo(dest) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        icon = {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label
                            )
                        },
                        label = {
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RapleifyDestination.HOME.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(120)) }
        ) {
            composable(RapleifyDestination.HOME.route) {
                HomeScreen(
                    state = state,
                    onRefresh = viewModel::refreshAll,
                    onRequestShizukuPermission = viewModel::requestShizukuPermission,
                    onRequestPhonePermission = onRequestPhonePermission,
                    onApplyMode = viewModel::applyNetworkMode,
                    onOpenLimitationSheet = viewModel::openLimitationSheet,
                    onNavigateToCustomize = { navigateTo(RapleifyDestination.CUSTOMIZE) },
                    onNavigateToShizuku = { navigateTo(RapleifyDestination.SHIZUKU) }
                )
            }

            composable(RapleifyDestination.CUSTOMIZE.route) {
                CustomizeScreen(
                    state = state,
                    onSelectSubId = viewModel::selectSubId,
                    onApplyMode = viewModel::applyNetworkMode,
                    onToggleHideLtePlus = viewModel::toggleHideLtePlus,
                    onToggleHideDataRatWhenOff = viewModel::toggleHideDataRatWhenOff,
                    onRestoreDefaults = viewModel::restoreDefaults,
                    onOpenLimitationSheet = viewModel::openLimitationSheet
                )
            }

            composable(RapleifyDestination.SHIZUKU.route) {
                ShizukuScreen(
                    state = state,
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

            composable(RapleifyDestination.ABOUT.route) {
                AboutScreen(
                    state = state,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetDynamicColor = viewModel::setDynamicColor,
                    onOpenLimitationSheet = viewModel::openLimitationSheet
                )
            }
        }
    }

    if (state.showLimitationSheet) {
        TechnicalLimitationSheet(onDismiss = viewModel::dismissLimitationSheet)
    }
}

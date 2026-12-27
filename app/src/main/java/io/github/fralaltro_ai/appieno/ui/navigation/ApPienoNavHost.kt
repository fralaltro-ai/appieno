package io.github.fralaltro_ai.appieno.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.ui.explore.ExploreScreen
import io.github.fralaltro_ai.appieno.ui.explore.ExploreViewModel
import io.github.fralaltro_ai.appieno.ui.favorites.FavoritesScreen
import io.github.fralaltro_ai.appieno.ui.onboarding.OnboardingScreen
import io.github.fralaltro_ai.appieno.ui.settings.AboutLegalScreen
import io.github.fralaltro_ai.appieno.ui.settings.SettingsScreen
import kotlinx.coroutines.launch

private enum class TopRoute(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    EXPLORE("explore", R.string.tab_explore, Icons.Outlined.Place, Icons.Filled.Place),
    FAVORITES("favorites", R.string.favorites, Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
    SETTINGS("settings", R.string.settings, Icons.Outlined.Settings, Icons.Filled.Settings)
}

private const val ROUTE_ABOUT_LEGAL = "about_legal"

@Composable
fun ApPienoNavHost(container: AppContainer) {
    val prefs by container.preferencesRepository.preferences.collectAsState(initial = null)
    val scope = rememberCoroutineScope()

    val loadedPrefs = prefs ?: return

    if (!loadedPrefs.onboardingCompleted) {
        OnboardingScreen(
            onComplete = { primary, secondary ->
                scope.launch { container.preferencesRepository.completeOnboarding(primary, secondary) }
            },
            onSkip = {
                scope.launch {
                    container.preferencesRepository.completeOnboarding(FuelCategory.GPL, FuelCategory.BENZINA)
                }
            }
        )
        return
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val exploreViewModel: ExploreViewModel = viewModel(
        factory = ExploreViewModel.Factory(container)
    )
    val exploreState by exploreViewModel.uiState.collectAsState()

    val showBottomBar = currentRoute in TopRoute.entries.map { it.route }

    val openTab = { tab: TopRoute ->
        navController.navigate(tab.route) {
            popUpTo(TopRoute.EXPLORE.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        bottomBar = {
            if (showBottomBar) {
                ShortNavigationBar {
                    TopRoute.entries.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        ShortNavigationBarItem(
                            selected = isSelected,
                            onClick = { if (!isSelected) openTab(tab) },
                            icon = { Icon(if (isSelected) tab.selectedIcon else tab.icon, contentDescription = null) },
                            label = {
                                Text(stringResource(tab.label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        // The map alone goes under the status bar.
        val direction = LocalLayoutDirection.current
        val belowStatusBar = Modifier.padding(top = innerPadding.calculateTopPadding())
        NavHost(
            navController = navController,
            startDestination = TopRoute.EXPLORE.route,
            modifier = Modifier.padding(
                start = innerPadding.calculateStartPadding(direction),
                end = innerPadding.calculateEndPadding(direction),
                bottom = innerPadding.calculateBottomPadding()
            )
        ) {
            composable(TopRoute.EXPLORE.route) {
                ExploreScreen(
                    state = exploreState,
                    viewModel = exploreViewModel,
                    hasLocationPermission = container.locationProvider::hasLocationPermission
                )
            }
            composable(TopRoute.FAVORITES.route) {
                FavoritesScreen(
                    container = container,
                    onExplore = { openTab(TopRoute.EXPLORE) },
                    modifier = belowStatusBar
                )
            }
            composable(TopRoute.SETTINGS.route) {
                SettingsScreen(
                    container = container,
                    onManualSync = { exploreViewModel.triggerSync(force = true) },
                    isSyncing = exploreState.isSyncing,
                    onOpenAboutLegal = { navController.navigate(ROUTE_ABOUT_LEGAL) },
                    modifier = belowStatusBar
                )
            }
            composable(ROUTE_ABOUT_LEGAL) {
                AboutLegalScreen(onBack = { navController.popBackStack() }, modifier = belowStatusBar)
            }
        }
    }
}

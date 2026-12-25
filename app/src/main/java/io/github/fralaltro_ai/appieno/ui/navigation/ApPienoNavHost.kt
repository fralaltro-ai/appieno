package io.github.fralaltro_ai.appieno.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.ui.explore.ExploreScreen
import io.github.fralaltro_ai.appieno.ui.explore.ExploreViewModel
import io.github.fralaltro_ai.appieno.ui.favorites.FavoritesScreen
import io.github.fralaltro_ai.appieno.ui.onboarding.OnboardingScreen
import io.github.fralaltro_ai.appieno.ui.settings.AboutLegalScreen
import io.github.fralaltro_ai.appieno.ui.settings.SettingsScreen
import kotlinx.coroutines.launch

private enum class TopRoute(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    EXPLORE("explore", R.string.tab_explore, Icons.Outlined.Place),
    FAVORITES("favorites", R.string.favorites, Icons.Outlined.FavoriteBorder),
    SETTINGS("settings", R.string.settings, Icons.Outlined.Settings)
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

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopRoute.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        popUpTo(TopRoute.EXPLORE.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = {
                                Text(stringResource(tab.label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopRoute.EXPLORE.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopRoute.EXPLORE.route) {
                ExploreScreen(
                    state = exploreState,
                    viewModel = exploreViewModel,
                    hasLocationPermission = container.locationProvider::hasLocationPermission
                )
            }
            composable(TopRoute.FAVORITES.route) {
                FavoritesScreen(container = container)
            }
            composable(TopRoute.SETTINGS.route) {
                SettingsScreen(
                    container = container,
                    onManualSync = { exploreViewModel.triggerSync(force = true) },
                    isSyncing = exploreState.isSyncing,
                    onOpenAboutLegal = { navController.navigate(ROUTE_ABOUT_LEGAL) }
                )
            }
            composable(ROUTE_ABOUT_LEGAL) {
                AboutLegalScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

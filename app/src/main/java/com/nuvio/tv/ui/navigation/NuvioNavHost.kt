package com.nuvio.tv.ui.navigation

import com.nuvio.tv.ui.components.PlaybackAvailabilityProvider
import com.nuvio.tv.LocalRootContentInset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.nuvio.tv.core.player.LocalBackgroundTrailerController
import com.nuvio.tv.ui.components.BackgroundTrailerLayer
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder

import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.ui.screens.settings.AboutScreen
import com.nuvio.tv.ui.screens.settings.LicensesAttributionsScreen
import com.nuvio.tv.ui.screens.settings.SettingsScreen
import com.nuvio.tv.ui.screens.settings.SupportersContributorsScreen
import com.nuvio.tv.ui.screens.account.AuthQrSignInScreen
import com.nuvio.tv.ui.screens.profile.ProfileSelectionMode
import com.nuvio.tv.ui.screens.profile.ProfileSelectionScreen

@Composable
fun NuvioNavHost(
    navController: NavHostController,
    startDestination: String = Screen.Sports.route,
    hideBuiltInHeaders: Boolean = false,
    discoverIsRoot: Boolean = false
) {
    PlaybackAvailabilityProvider {
        // The NavController keeps its back stack ViewModels in the store of the owner it is
        // composed under, so use the session store when MainActivity provides one.
        val navViewModelStoreOwner = LocalNavViewModelStoreOwner.current
            ?: checkNotNull(LocalViewModelStoreOwner.current)
        CompositionLocalProvider(LocalViewModelStoreOwner provides navViewModelStoreOwner) {
            Box(modifier = Modifier.fillMaxSize()) {
                LocalBackgroundTrailerController.current?.let { controller ->
                    BackgroundTrailerLayer(controller = controller)
                }
                PlaybackNavHost(navController, startDestination, hideBuiltInHeaders, discoverIsRoot)
            }
        }
    }
    // Live TV fork: Nuvio account sync: starts when the app opens, and asks its one-time questions.
    com.nuvio.tv.livetv.sync.CloudSyncHost()
    // Live TV fork: "Loading channels… / Importing movies…" pill while things download.
    com.nuvio.tv.livetv.ui.LiveTvLoadingHost(navController)
    // Live TV fork: pinned game scoreboards in the corner while something plays.
    com.nuvio.tv.livetv.sports.SportsPinsHost(navController)
}

// Root destinations carry the legacy sidebar inset themselves so the NavHost container
// keeps a constant width while navigating between root and non-root routes.
private fun NavGraphBuilder.rootComposable(
    route: String,
    withInset: Boolean = true,
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(route) { backStackEntry ->
        val inset = if (withInset) LocalRootContentInset.current else 0.dp
        Box(modifier = Modifier.padding(start = inset)) {
            content(backStackEntry)
        }
    }
}

private fun NavGraphBuilder.forkPageComposable(
    route: String,
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(route) { backStackEntry ->
        val liveTvFullscreen = if (route == Screen.LiveTv.route) {
            val active by com.nuvio.tv.livetv.ui.LiveTvFullscreen.active.collectAsState()
            active || com.nuvio.tv.livetv.ui.LiveTvFullscreen.pending
        } else false
        // Full screen must fill its first frame, without waiting for the sidebar inset animation.
        val inset = if (liveTvFullscreen) 0.dp else com.nuvio.tv.LocalForkPageInset.current
        Box(modifier = Modifier.padding(start = inset)) {
            content(backStackEntry)
        }
    }
}

@Composable
private fun PlaybackNavHost(
    navController: NavHostController,
    startDestination: String,
    hideBuiltInHeaders: Boolean,
    discoverIsRoot: Boolean
) {
    // Live TV fork: every new-look page lines its top bar up with the floating navigation pill the same way.
    androidx.compose.runtime.SideEffect { com.nuvio.tv.livetv.mui.MuiChrome.reserveNavPill = hideBuiltInHeaders }
    val lowMemory = com.nuvio.tv.ui.screens.settings.MemoryBudget.isLowRamTier
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { if (lowMemory) EnterTransition.None else fadeIn(tween(140)) },
        exitTransition = { if (lowMemory) ExitTransition.None else fadeOut(tween(140)) }
    ) {
        forkPageComposable(Screen.LiveTv.route) { entry ->
            val currentEntry by navController.currentBackStackEntryAsState()
            com.nuvio.tv.livetv.ui.LiveTvGuideScreen(
                isCurrentDestination = currentEntry == entry,
                // Only these sit on top of the guide and come back to it; anywhere else counts as leaving Live TV.
                leftLiveTv = {
                    navController.currentDestination?.route !in setOf(
                        Screen.LiveTvPlayer.route, Screen.LiveTvSettings.route, Screen.Recordings.route,
                        Screen.LiveTvMultiview.route, Screen.SportsMultiview.route, Screen.Search.route
                    )
                },
                onOpenFullscreen = {
                    navController.navigate(Screen.LiveTvPlayer.route) { launchSingleTop = true }
                },
                onOpenSettings = { navController.navigate(Screen.LiveTvSettings.route) },
                onReturnToSports = {
                    navController.navigate(Screen.Sports.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                // Full screen, the Games list: the game you're watching on its Sports page (the
                // picture carries on in the page's window); Back there goes back to full screen.
                onOpenSportsGame = { id ->
                    com.nuvio.tv.livetv.sports.SportsLaunch.openEvent(
                        id, com.nuvio.tv.livetv.sports.SportsLaunch.Origin(com.nuvio.tv.livetv.sports.SportsLaunch.LIVE_FULLSCREEN, "Live TV")
                    )
                    navController.navigate(Screen.Sports.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                // A recording played full screen: Back goes to the screen it was picked on.
                onReturnTo = { route ->
                    if (!navController.popBackStack(route, inclusive = false)) {
                        navController.navigate(route) { launchSingleTop = true }
                    }
                }
            )
        }

        forkPageComposable(Screen.Sports.route) { sportsEntry ->
            // A Sports page that isn't the one on screen (left behind by a page switch that got
            // cut short) stays drawn and working out of sight, a second copy alongside the real one,
            // until Sports is picked again. Once it's been off screen longer than a page fade, it's
            // closed (its lists, video window and timers with it).
            val currentEntry by navController.currentBackStackEntryAsState()
            val onScreen = currentEntry?.id == sportsEntry.id
            var sportsShown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
            androidx.compose.runtime.LaunchedEffect(onScreen) {
                if (onScreen) sportsShown = true
                else {
                    kotlinx.coroutines.delay(1_500)
                    if (sportsShown) com.nuvio.tv.livetv.model.LiveTvLoadReport.add("Sports: an extra copy of the page was left open off screen; closed it")
                    sportsShown = false
                }
            }
            // Live TV fork: the Sports page (scores, schedules, which of your channels show each game).
            if (sportsShown) com.nuvio.tv.livetv.ui.ModernGuideTheme { com.nuvio.tv.livetv.sports.SportsScreen(
                onOpenLive = { com.nuvio.tv.livetv.sports.openLiveTvFullscreen(navController) },
                // Back on a game opened from another page: that page again, as it was (like
                // picking it in the side menu).
                onReturnTo = { route ->
                    if (route == com.nuvio.tv.livetv.sports.SportsLaunch.LIVE_FULLSCREEN) {
                        // Opened from full screen (the Games list): back to full screen.
                        com.nuvio.tv.livetv.sports.openLiveTvFullscreen(navController)
                    } else runCatching {
                        navController.navigate(route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            ) }
        }

        composable(Screen.LiveTvPlayer.route) {
            // Live TV fork: full screen now happens inside the guide (one video view that just
            // grows), so this route hands over to the guide in full screen.
            androidx.compose.runtime.LaunchedEffect(Unit) {
                com.nuvio.tv.livetv.ui.LiveTvFullscreen.request()
                if (!navController.popBackStack(Screen.LiveTv.route, inclusive = false)) {
                    navController.navigate(Screen.LiveTv.route) {
                        popUpTo(Screen.LiveTvPlayer.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }

        composable(Screen.LiveTvSettings.route) {
            com.nuvio.tv.ui.screens.settings.LiveTvSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenSharing = {
                    com.nuvio.tv.settings.sharing.SharingLaunch.pending.value = com.nuvio.tv.settings.sharing.SharingLaunch.Mode.SYNC
                    navController.navigate(Screen.Settings.route) { launchSingleTop = true }
                }
            )
        }

        rootComposable(Screen.Settings.route) {
            SettingsScreen(
                showBuiltInHeader = !hideBuiltInHeaders,
                onNavigateToLiveTv = { navController.navigate(Screen.LiveTvSettings.route) },
                onNavigateToSportsTeams = {
                    com.nuvio.tv.livetv.sports.SportsLaunch.openPicker()
                    navController.navigate(Screen.Sports.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToAddons = {},
                onNavigateToPlugins = {},
                onNavigateToHomeRows = {},
                onNavigateToAuthQrSignIn = { navController.navigate(Screen.AuthQrSignIn.route) },
                onNavigateToManageProfiles = { navController.navigate(Screen.ManageProfiles.route) },
                onNavigateToSupportersContributors = {
                    navController.navigate(Screen.SupportersContributors.route)
                },
                onNavigateToLicensesAttributions = {
                    navController.navigate(Screen.LicensesAttributions.route)
                },
                onNavigateToWatchParty = {}
            )
        }

        composable(Screen.ManageProfiles.route) {
            ProfileSelectionScreen(
                onProfileSelected = {},
                screenMode = ProfileSelectionMode.Management,
                onBackPress = { navController.popBackStack() }
            )
        }

        composable(Screen.About.route) {
            AboutScreen(
                onBackPress = { navController.popBackStack() },
                onNavigateToSupportersContributors = {
                    navController.navigate(Screen.SupportersContributors.route)
                },
                onNavigateToLicensesAttributions = {
                    navController.navigate(Screen.LicensesAttributions.route)
                }
            )
        }

        if (AppFeaturePolicy.supportNuvioEnabled) {
            composable(Screen.SupportersContributors.route) {
                SupportersContributorsScreen(
                    onBackPress = { navController.popBackStack() }
                )
            }
        }

        composable(Screen.LicensesAttributions.route) {
            LicensesAttributionsScreen(
                onBackPress = { navController.popBackStack() }
            )
        }

        composable(Screen.Account.route) {
            AuthQrSignInScreen(
                onBackPress = { navController.popBackStack() }
            )
        }

        composable(Screen.AuthSignIn.route) {
            AuthQrSignInScreen(
                onBackPress = { navController.popBackStack() }
            )
        }

        composable(Screen.AuthQrSignIn.route) {
            AuthQrSignInScreen(
                onBackPress = { navController.popBackStack() }
            )
        }
    }
}

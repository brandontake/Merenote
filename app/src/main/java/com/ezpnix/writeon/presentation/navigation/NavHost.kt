package com.ezpnix.writeon.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.ezpnix.writeon.presentation.components.AppSnackbarController
import com.ezpnix.writeon.presentation.components.AppSnackbarHost
import com.ezpnix.writeon.presentation.components.LocalAppSnackbar
import com.ezpnix.writeon.domain.model.Attachment
import com.ezpnix.writeon.presentation.screens.edit.EditNoteView
import com.ezpnix.writeon.presentation.screens.home.HomeView
import com.ezpnix.writeon.presentation.screens.library.LibraryScreen
import com.ezpnix.writeon.presentation.screens.settings.model.SettingsViewModel
import com.ezpnix.writeon.presentation.screens.terms.TermsScreen

private const val NEW_NOTE_REVEAL = "newNoteRevealId"

@Composable
fun AppNavHost(
    settingsViewModel: SettingsViewModel,
    navController: NavHostController = rememberNavController(),
    startDestination: String
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val snackbar = remember(snackbarHostState, snackbarScope) {
        AppSnackbarController(snackbarHostState, snackbarScope)
    }
    CompositionLocalProvider(LocalAppSnackbar provides snackbar) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(navController, startDestination = startDestination) {
                animatedComposable(NavRoutes.Home.route) { homeEntry ->
                    val savedState = homeEntry.savedStateHandle
                    val revealId by remember(homeEntry) {
                        savedState.getStateFlow<Int?>(NEW_NOTE_REVEAL, null)
                    }.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
                    HomeView(
                        onSettingsClicked = { navController.navigate(NavRoutes.Settings.route) },
                        onNoteClicked = { id, encrypted -> navController.navigate(NavRoutes.Edit.createRoute(id, encrypted)) },
                        settingsModel = settingsViewModel,
                        navController = navController,
                        revealNoteId = revealId,
                        onNoteRevealed = { revealedId ->
                            if (savedState.get<Int>(NEW_NOTE_REVEAL) == revealedId) {
                                savedState.set<Int?>(NEW_NOTE_REVEAL, null)
                            }
                        }
                    )
                }

                animatedComposable(NavRoutes.Terms.route) {
                    TermsScreen(
                        settingsViewModel = settingsViewModel,
                        navController = navController
                    )
                }

                animatedComposable(NavRoutes.Edit.route) { backStackEntry ->
                    // REG-02: every Edit destination resolves its own route argument. The launch
                    // intent's noteId is only used for the start destination (which encodes it in
                    // this same route), so opening another note later cannot keep loading the
                    // notification's note.
                    val id = editRouteNoteId(backStackEntry.arguments?.getString("id"))
                    val encrypted = backStackEntry.arguments?.getString("encrypted").toBoolean()
                    EditNoteView(
                        settingsViewModel = settingsViewModel,
                        id = id,
                        encrypted = encrypted,
                    ) { savedId ->
                        // An awaited save can finish after a notification pushes another editor.
                        if (navController.currentBackStackEntry != backStackEntry) return@EditNoteView false
                        if (savedId != null) {
                            val home = try {
                                navController.getBackStackEntry(NavRoutes.Home.route)
                            } catch (_: IllegalArgumentException) {
                                null
                            }
                            if (home != null) {
                                home.savedStateHandle[NEW_NOTE_REVEAL] = savedId
                                return@EditNoteView navController.popBackStack(NavRoutes.Home.route, inclusive = false)
                            }
                        } else if (navController.previousBackStackEntry != null && navController.popBackStack()) {
                            return@EditNoteView true
                        }

                        // Share, shortcut, and notification launches can have no Home entry.
                        navController.navigate(NavRoutes.Home.route) {
                            popUpTo(navController.graph.id)
                            launchSingleTop = true
                        }
                        if (savedId != null) {
                            navController.getBackStackEntry(NavRoutes.Home.route)
                                .savedStateHandle[NEW_NOTE_REVEAL] = savedId
                        }
                        true
                    }
                }

                animatedComposable(NavRoutes.Library.route) { backStackEntry ->
                    LibraryScreen(
                        settingsViewModel = settingsViewModel,
                        navController = navController,
                        type = backStackEntry.arguments?.getString(NavRoutes.Library.ARG_TYPE)
                            ?: Attachment.TYPE_IMAGE
                    )
                }

                settingScreens.forEach { (route, screen) ->
                    if (route == NavRoutes.Settings.route) {
                        slideInComposable(route) {
                            screen(settingsViewModel, navController)
                        }
                    } else {
                        animatedComposable(route) {
                            screen(settingsViewModel, navController)
                        }
                    }
                }
            }
            AppSnackbarHost(
                controller = snackbar,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

/**
 * REG-02: the note id a filled Edit route carries.
 *
 * The route is the only source of the destination's id. Keeping the parse here makes the
 * "notification cold start must not leak into later editors" rule testable without a
 * NavController: `edit/7/false` always resolves 7, regardless of which note launched the app.
 */
internal fun editRouteNoteId(idArgument: String?): Int = idArgument?.toIntOrNull() ?: 0

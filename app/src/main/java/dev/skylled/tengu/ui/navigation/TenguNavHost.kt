package dev.skylled.tengu.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.skylled.tengu.ui.addrepo.AddRepoScreen
import dev.skylled.tengu.ui.browser.BrowserScreen
import dev.skylled.tengu.ui.editor.EditorScreen
import dev.skylled.tengu.ui.repolist.RepoListScreen
import dev.skylled.tengu.ui.settings.SettingsScreen
import dev.skylled.tengu.ui.viewer.ViewerScreen

/**
 * Single-Activity navigation graph. ViewModels read [Routes.ARG_REPO_ID] /
 * [Routes.ARG_PATH] from their SavedStateHandle, so screens here only receive
 * navigation callbacks.
 */
@Composable
fun TenguNavHost(
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = Routes.REPO_LIST,
    ) {
        composable(Routes.REPO_LIST) {
            RepoListScreen(
                onAddRepo = { navController.navigate(Routes.ADD_REPO) },
                onOpenRepo = { repoId -> navController.navigate(Routes.browser(repoId)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.ADD_REPO) {
            AddRepoScreen(
                onBack = { navController.popBackStack() },
                onCloned = { repoId ->
                    navController.navigate(Routes.browser(repoId)) {
                        // Drop the add-repo screen from the back stack.
                        popUpTo(Routes.ADD_REPO) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.BROWSER_PATTERN,
            arguments = listOf(
                navArgument(Routes.ARG_REPO_ID) { type = NavType.StringType },
                navArgument(Routes.ARG_PATH) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val repoId = entry.arguments?.getString(Routes.ARG_REPO_ID).orEmpty()
            BrowserScreen(
                onBack = { navController.popBackStack() },
                onOpenFolder = { path -> navController.navigate(Routes.browser(repoId, path)) },
                onOpenEditor = { path, isNew ->
                    navController.navigate(Routes.editor(repoId, path, isNew))
                },
                onOpenViewer = { path -> navController.navigate(Routes.viewer(repoId, path)) },
            )
        }

        composable(
            route = Routes.EDITOR_PATTERN,
            arguments = listOf(
                navArgument(Routes.ARG_REPO_ID) { type = NavType.StringType },
                navArgument(Routes.ARG_PATH) { type = NavType.StringType },
                navArgument(Routes.ARG_IS_NEW) {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) {
            EditorScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.VIEWER_PATTERN,
            arguments = listOf(
                navArgument(Routes.ARG_REPO_ID) { type = NavType.StringType },
                navArgument(Routes.ARG_PATH) { type = NavType.StringType },
            ),
        ) {
            ViewerScreen(onBack = { navController.popBackStack() })
        }
    }
}

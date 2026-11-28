package com.shenlong.galeria.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shenlong.galeria.GalleryViewModel
import com.shenlong.galeria.R
import com.shenlong.galeria.data.SOURCE_TRASH
import androidx.compose.material3.Text

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val TRASH = "trash"
    const val COLLECTION = "collection/{src}"
    const val VIEWER = "viewer/{src}/{key}"

    fun collection(src: String) = "collection/$src"
    fun viewer(src: String, key: String) = "viewer/$src/$key"
}

@Composable
fun AppNavigation(vm: GalleryViewModel) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            HomeScreen(
                vm = vm,
                onOpenAlbum = { nav.navigate(Routes.collection(it)) },
                onOpenMedia = { src, key -> nav.navigate(Routes.viewer(src, key)) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onTrash = { nav.navigate(Routes.TRASH) },
            )
        }

        composable(
            route = Routes.COLLECTION,
            arguments = listOf(navArgument("src") { type = NavType.StringType }),
        ) { entry ->
            val src = entry.arguments?.getString("src").orEmpty()
            val unnamed = stringResource(R.string.unnamed_album)
            val title = vm.albumName(src).ifBlank { unnamed }
            MediaGridScreen(
                vm = vm,
                source = src,
                title = { Text(title, maxLines = 1) },
                onBack = { nav.popBackStack() },
                onOpenMedia = { s, key -> nav.navigate(Routes.viewer(s, key)) },
            )
        }

        composable(
            route = Routes.VIEWER,
            arguments = listOf(
                navArgument("src") { type = NavType.StringType },
                navArgument("key") { type = NavType.StringType },
            ),
        ) { entry ->
            val src = entry.arguments?.getString("src").orEmpty()
            val key = entry.arguments?.getString("key").orEmpty()
            // Se recalcula si cambia la biblioteca (p. ej. tras borrar), pero no al marcar favoritos.
            val inTrash = src == SOURCE_TRASH
            val items = remember(src, vm.media, vm.trashed) { vm.itemsFor(src) }
            ViewerScreen(
                vm = vm,
                items = items,
                startKey = key,
                canModify = !inTrash,
                onBack = { nav.popBackStack() },
            )
        }

        composable(Routes.TRASH) {
            TrashScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenMedia = { s, key -> nav.navigate(Routes.viewer(s, key)) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(vm = vm, onBack = { nav.popBackStack() })
        }
    }
}

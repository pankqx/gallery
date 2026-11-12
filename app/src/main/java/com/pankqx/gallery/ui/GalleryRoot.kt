package com.pankqx.gallery.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pankqx.gallery.ui.components.LocalNavAnimScope
import com.pankqx.gallery.ui.components.LocalSharedScope
import com.pankqx.gallery.ui.screens.AlbumDetailScreen
import com.pankqx.gallery.ui.screens.HomeScreen
import com.pankqx.gallery.ui.screens.LoadingScreen
import com.pankqx.gallery.ui.screens.PermissionScreen
import com.pankqx.gallery.ui.screens.ViewerScreen

@Composable
fun GalleryRoot(vm: MainViewModel = viewModel()) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onResume() }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = vm.phase,
            transitionSpec = {
                (fadeIn(tween(450)) + scaleIn(tween(450), initialScale = 0.97f)) togetherWith
                    fadeOut(tween(300))
            },
            label = "phase",
        ) { phase ->
            when (phase) {
                Phase.Loading -> LoadingScreen(vm.foundCount)
                Phase.NeedsPermission -> PermissionScreen(vm)
                Phase.Ready -> GalleryNav(vm)
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun GalleryNav(vm: MainViewModel) {
    val nav = rememberNavController()
    fun openViewer(items: List<com.pankqx.gallery.data.MediaItem>, index: Int) {
        if (nav.currentDestination?.route == "viewer") return
        vm.openViewer(items, index)
        nav.navigate("viewer") { launchSingleTop = true }
    }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedScope provides this) {
            NavHost(
                navController = nav,
                startDestination = "home",
                enterTransition = { fadeIn(tween(320)) },
                exitTransition = { fadeOut(tween(320)) },
                popEnterTransition = { fadeIn(tween(320)) },
                popExitTransition = { fadeOut(tween(320)) },
            ) {
                composable("home") {
                    CompositionLocalProvider(LocalNavAnimScope provides this) {
                        HomeScreen(
                            vm = vm,
                            onOpenViewer = ::openViewer,
                            onOpenAlbum = { id -> nav.navigate("album/$id") { launchSingleTop = true } },
                        )
                    }
                }
                composable(
                    "album/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    CompositionLocalProvider(LocalNavAnimScope provides this) {
                        AlbumDetailScreen(
                            vm = vm,
                            albumId = id,
                            onBack = { if (nav.previousBackStackEntry != null) nav.popBackStack() },
                            onOpenViewer = ::openViewer,
                        )
                    }
                }
                composable("viewer") {
                    CompositionLocalProvider(LocalNavAnimScope provides this) {
                        ViewerScreen(vm = vm, onBack = { if (nav.previousBackStackEntry != null) nav.popBackStack() })
                    }
                }
            }
        }
    }
}

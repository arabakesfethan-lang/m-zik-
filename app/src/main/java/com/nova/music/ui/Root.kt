package com.nova.music.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.navArgument
import com.nova.music.ui.theme.NovaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Ana Sayfa", Icons.Rounded.Home),
    Tab("songs", "Müzikler", Icons.Rounded.LibraryMusic),
    Tab("albums", "Albümler", Icons.Rounded.Album),
    Tab("settings", "Ayarlar", Icons.Rounded.Settings)
)

@Composable
fun NovaRoot() {
    val vm: MainViewModel = viewModel()
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    Crossfade(targetState = showSplash, label = "splash") { splash ->
        if (splash) SplashScreen { showSplash = false } else MainScaffold(vm)
    }
}

@Composable
private fun SplashScreen(onDone: () -> Unit) {
    val scale = remember { Animatable(0.6f) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        launch { fade.animateTo(1f, tween(700)) }
        delay(1500)
        onDone()
    }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF14102B), NovaColors.Bg))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = fade.value
            }
        ) {
            NovaLogo(96.dp)
            Spacer(Modifier.height(22.dp))
            Text("NOVA MUSIC", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
            Spacer(Modifier.height(6.dp))
            Text("Kişisel müzik kütüphanen", color = NovaColors.TextSec)
        }
    }
}

@Composable
private fun MainScaffold(vm: MainViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isTab = tabs.any { it.route == route }
    val showMini = isTab || route == "album/{id}"
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        vm.player.messages.collect { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(it) }
    }

    fun goTab(r: String) {
        nav.navigate(r) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = NovaColors.Bg,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showMini) {
                Column(if (isTab) Modifier else Modifier.navigationBarsPadding()) {
                    MiniPlayer(vm.player) { nav.navigate("player") { launchSingleTop = true } }
                    if (isTab) {
                        NavigationBar(containerColor = NovaColors.Bg2) {
                            tabs.forEach { t ->
                                NavigationBarItem(
                                    selected = route == t.route,
                                    onClick = { goTab(t.route) },
                                    icon = { Icon(t.icon, t.label) },
                                    label = { Text(t.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NovaColors.Accent,
                                        selectedTextColor = NovaColors.Accent,
                                        indicatorColor = Color(0xFF2A2347),
                                        unselectedIconColor = NovaColors.TextSec,
                                        unselectedTextColor = NovaColors.TextSec
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { pad ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(pad),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(120)) }
        ) {
            composable("home") {
                HomeScreen(vm, onNavTab = { goTab(it) }, onOpenAlbum = { nav.navigate("album/$it") })
            }
            composable("songs") { SongsScreen(vm) }
            composable("albums") {
                AlbumsScreen(vm, onOpen = { nav.navigate("album/$it") }, onNew = { nav.navigate("albumEdit/-1") })
            }
            composable("settings") { SettingsScreen(vm) }
            composable("album/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments?.getLong("id") ?: -1L
                AlbumDetailScreen(vm, id, onBack = { nav.popBackStack() }, onEdit = { nav.navigate("albumEdit/$id") })
            }
            composable("albumEdit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments?.getLong("id") ?: -1L
                AlbumEditorScreen(vm, id, onClose = { nav.popBackStack() })
            }
            composable(
                "player",
                enterTransition = { slideInVertically(tween(320)) { it } },
                exitTransition = { fadeOut(tween(120)) },
                popEnterTransition = { fadeIn(tween(200)) },
                popExitTransition = { slideOutVertically(tween(280)) { it } }
            ) {
                PlayerScreen(vm.player, onClose = { nav.popBackStack() })
            }
        }
    }
}

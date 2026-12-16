package com.donghive.stream

import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private const val B64 = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
private fun enc(u: String) = Base64.encodeToString(u.toByteArray(), B64)
private fun dec(s: String?) = String(Base64.decode(s.orEmpty(), B64))

@Composable
fun App() {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        Tab("home", "Beranda", Icons.Filled.Home),
        Tab("browse", "Jelajahi", Icons.AutoMirrored.Filled.List),
        Tab("search", "Cari", Icons.Filled.Search),
    )
    val open: (String) -> Unit = { url ->
        nav.navigate(if (url.contains("-episode-")) "player/${enc(url)}" else "detail/${enc(url)}")
    }
    val goTab: (String) -> Unit = { r ->
        nav.navigate(r) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(nav, startDestination = "home", modifier = Modifier.fillMaxSize()) {
            composable("home") { HomeScreen(open, onSearch = { goTab("search") }) }
            composable("browse") { BrowseScreen(open) }
            composable("search") { SearchScreen(open) }
            composable("detail/{u}") { e ->
                DetailScreen(
                    url = dec(e.arguments?.getString("u")),
                    onBack = { nav.popBackStack() },
                    onPlay = { nav.navigate("player/${enc(it)}") },
                )
            }
            composable("player/{u}") { e ->
                PlayerScreen(
                    url = dec(e.arguments?.getString("u")),
                    onBack = { nav.popBackStack() },
                    onEpisode = { u ->
                        nav.navigate("player/${enc(u)}") { popUpTo("player/{u}") { inclusive = true } }
                    },
                    onSeries = { u -> nav.navigate("detail/${enc(u)}") },
                )
            }
        }
        AnimatedVisibility(
            visible = tabs.any { it.route == route },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            FloatingNav(tabs, route, goTab)
        }
    }
}

package com.donghive.stream

import android.util.Base64
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private class Tab(val route: String, val label: String, val icon: ImageVector)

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

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, null) },
                            label = { Text(t.label) },
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") { HomeScreen(open) }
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
    }
}

package com.levelup2027.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.levelup2027.BuildConfig
import com.levelup2027.R

private enum class Tab(
    val route: String,
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
    @StringRes val placeholder: Int,
) {
    Today("today", R.string.tab_today, R.drawable.ic_tab_today, R.string.placeholder_today),
    Train("train", R.string.tab_train, R.drawable.ic_tab_train, R.string.placeholder_train),
    Progress("progress", R.string.tab_progress, R.drawable.ic_tab_progress, R.string.placeholder_progress),
    Quests("quests", R.string.tab_quests, R.drawable.ic_tab_quests, R.string.placeholder_quests),
    More("more", R.string.tab_more, R.drawable.ic_tab_more, R.string.placeholder_more),
}

@Composable
fun LevelUpApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Tab.Today.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.title)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Today.route,
            modifier = Modifier.padding(padding),
        ) {
            Tab.entries.forEach { tab ->
                composable(tab.route) {
                    PlaceholderScreen(
                        title = stringResource(tab.title),
                        message = stringResource(tab.placeholder),
                        footer = if (tab == Tab.More) {
                            stringResource(R.string.version_label, BuildConfig.VERSION_NAME)
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

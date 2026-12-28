package com.levelup2027.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.levelup2027.LevelUpApplication
import com.levelup2027.R
import com.levelup2027.ui.more.MoreScreen
import com.levelup2027.ui.progress.ProgressScreen
import com.levelup2027.ui.quests.QuestsScreen
import com.levelup2027.ui.today.TodayScreen
import com.levelup2027.ui.train.TrainScreen

private enum class Tab(
    val route: String,
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
) {
    Today("today", R.string.tab_today, R.drawable.ic_tab_today),
    Train("train", R.string.tab_train, R.drawable.ic_tab_train),
    Progress("progress", R.string.tab_progress, R.drawable.ic_tab_progress),
    Quests("quests", R.string.tab_quests, R.drawable.ic_tab_quests),
    More("more", R.string.tab_more, R.drawable.ic_tab_more),
}

@Composable
fun LevelUpApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Tab.Today.route

    val container = (LocalContext.current.applicationContext as LevelUpApplication).container
    val snackbar = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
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
                        label = {
                            Text(
                                stringResource(tab.title),
                                fontWeight = if (currentRoute == tab.route) FontWeight.ExtraBold else FontWeight.Medium,
                            )
                        },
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
                    when (tab) {
                        Tab.Today -> TodayScreen(container, snackbar)
                        Tab.Train -> TrainScreen(container, snackbar)
                        Tab.More -> MoreScreen(container, snackbar)
                        Tab.Progress -> ProgressScreen(container, snackbar)
                        Tab.Quests -> QuestsScreen(container, snackbar)
                    }
                }
            }
        }
    }
    CelebrationHost(container)
}

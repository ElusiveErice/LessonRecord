package com.ark.lessonrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ark.lessonrecord.ui.navigation.BottomNavItem
import com.ark.lessonrecord.ui.navigation.Route
import com.ark.lessonrecord.ui.pages.LessonRecordListPage
import com.ark.lessonrecord.ui.pages.ManagePage
import com.ark.lessonrecord.ui.pages.PaymentRecordListPage
import com.ark.lessonrecord.ui.theme.LessonRecordTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LessonRecordTheme {
                val navController = rememberNavController()
                MainScaffold(navController = navController)
            }
        }
    }
}

@Composable
fun MainScaffold(navController: NavHostController) {
    val bottomItems = listOf(
        BottomNavItem(
            route = Route.LessonRecordList.route,
            label = "上课记录",
            icon = Icons.Outlined.List,
            selectedIcon = Icons.Filled.List
        ),
        BottomNavItem(
            route = Route.PaymentRecordList.route,
            label = "缴费记录",
            icon = Icons.Outlined.Star,
            selectedIcon = Icons.Filled.Star
        ),
        BottomNavItem(
            route = Route.Manage.route,
            label = "学生/教师管理",
            icon = Icons.Outlined.Person,
            selectedIcon = Icons.Filled.Person
        )
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                bottomItems.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                if (selected) item.selectedIcon else item.icon,
                                contentDescription = item.label
                            )
                        },
                        label = { androidx.compose.material3.Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.LessonRecordList.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Route.LessonRecordList.route) {
                LessonRecordListPage(navController)
            }
            composable(Route.PaymentRecordList.route) {
                PaymentRecordListPage(navController)
            }
            composable(Route.Manage.route) {
                ManagePage(navController)
            }
        }
    }
}
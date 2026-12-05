package com.ark.lessonrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Star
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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ark.lessonrecord.ui.navigation.BottomNavItem
import com.ark.lessonrecord.ui.navigation.Route
import com.ark.lessonrecord.ui.navigation.Route.LessonRecordAdd
import com.ark.lessonrecord.ui.screens.lesson.AddLessonRecordScreen
import com.ark.lessonrecord.ui.screens.lesson.EditLessonRecordScreen
import com.ark.lessonrecord.ui.screens.lesson.LessonRecordListScreen
import com.ark.lessonrecord.ui.screens.manage.ManageScreen
import com.ark.lessonrecord.ui.screens.payment.AddPaymentRecordScreen
import com.ark.lessonrecord.ui.screens.payment.PaymentRecordScreen
import com.ark.lessonrecord.ui.theme.LessonRecordTheme
import com.ark.lessonrecord.ui.theme.PaymentTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val rootNavController = rememberNavController()
            LessonRecordTheme {
                // 外层根导航
                NavHost(
                    navController = rootNavController,
                    startDestination = "main_graph"
                ) {
                    // 节点1：主界面，包含底部导航栏的Scaffold
                    composable("main_graph") {
                        MainScaffold(
                            rootNavController = rootNavController
                        )
                    }

                    // 节点2：编辑上课记录【独立页面，无底部导航栏】
                    composable(
                        route = Route.LessonRecordEdit.route,
                        arguments = listOf(
                            navArgument("lessonId") {
                                type = NavType.LongType
                            }
                        )
                    ) { backStackEntry ->
                        val lessonId =
                            backStackEntry.arguments?.getLong("lessonId") ?: return@composable
                        EditLessonRecordScreen(
                            lessonRecordId = lessonId,
                            onBack = {
                                rootNavController.popBackStack()
                            }
                        )
                    }

                    composable(
                        route = Route.LessonRecordAdd.route,
                    ) { backStackEntry ->
                        AddLessonRecordScreen(
                            onBack = {
                                rootNavController.popBackStack()
                            }
                        )
                    }

                    // 节点3：新增缴费记录【独立页面，无底部导航栏】
                    composable(
                        route = Route.PaymentRecordAdd.route,
                    ) {
                        PaymentTheme {
                            AddPaymentRecordScreen(
                                onBack = {
                                    rootNavController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 包含底部导航的主脚手架，内部再放子NavHost，只渲染3个Tab页面
 */
@Composable
fun MainScaffold(rootNavController: NavHostController) {
    val tabNavController = rememberNavController()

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
                val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                bottomItems.forEach { item ->
                    val selected =
                        currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            tabNavController.navigate(item.route) {
                                popUpTo(tabNavController.graph.findStartDestination().id) {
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
        // Tab页面的子NavHost
        NavHost(
            navController = tabNavController,
            startDestination = Route.LessonRecordList.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Route.LessonRecordList.route) {
                LessonRecordListScreen(
                    navigateToEditLesson = { lessonId ->
                        rootNavController.navigate(Route.lessonEdit(lessonId))
                    },
                    navigateToAddLesson = { rootNavController.navigate(LessonRecordAdd.route) }

                )
            }
            composable(Route.PaymentRecordList.route) {
                // 缴费页套一层收款风格局部主题，不影响主页与管理页
                PaymentTheme {
                    PaymentRecordScreen(
                        navigateToAddPayment = {
                            rootNavController.navigate(Route.PaymentRecordAdd.route)
                        }
                    )
                }
            }
            composable(Route.Manage.route) {
                ManageScreen(tabNavController)
            }
        }
    }
}
package com.ark.lessonrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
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
import com.ark.lessonrecord.ui.screens.lesson.LessonRecordFormScreen
import com.ark.lessonrecord.ui.screens.lesson.LessonRecordListScreen
import com.ark.lessonrecord.ui.screens.student.StudentDetailScreen
import com.ark.lessonrecord.ui.screens.student.StudentFormScreen
import com.ark.lessonrecord.ui.screens.student.StudentManageScreen
import com.ark.lessonrecord.ui.screens.student.StudentTrashScreen
import com.ark.lessonrecord.ui.screens.teacher.TeacherDetailScreen
import com.ark.lessonrecord.ui.screens.teacher.TeacherFormScreen
import com.ark.lessonrecord.ui.screens.teacher.TeacherManageScreen
import com.ark.lessonrecord.ui.screens.teacher.TeacherTrashScreen
import com.ark.lessonrecord.ui.screens.payment.PaymentFormScreen
import com.ark.lessonrecord.ui.screens.payment.PaymentRecordScreen
import com.ark.lessonrecord.ui.screens.export.ExportScreen
import com.ark.lessonrecord.ui.screens.backup.BackupScreen
import com.ark.lessonrecord.ui.screens.reminder.ReminderScreen
import com.ark.lessonrecord.ui.screens.settings.SettingsScreen
import com.ark.lessonrecord.ui.screens.statistics.StatisticsScreen
import com.ark.lessonrecord.ui.theme.HomeAccent
import com.ark.lessonrecord.ui.theme.LessonRecordTheme
import com.ark.lessonrecord.ui.theme.PaymentAccent
import com.ark.lessonrecord.ui.theme.PaymentTheme
import com.ark.lessonrecord.ui.theme.SettingsAccent
import com.ark.lessonrecord.ui.theme.SettingsTheme
import com.ark.lessonrecord.ui.theme.barBackgroundColor
import com.ark.lessonrecord.ui.theme.barContentColor
import com.ark.lessonrecord.utils.AppPrefs
import androidx.compose.runtime.collectAsState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val rootNavController = rememberNavController()
            // 深色模式由设置页控制，跟随系统或强制深色
            val container = rememberAppContainer()
            val darkMode by container.darkMode.collectAsState()
            val darkTheme = when (darkMode) {
                AppPrefs.DARK_MODE_DARK -> true
                else -> isSystemInDarkTheme()
            }
            LessonRecordTheme(darkTheme = darkTheme) {
                // 外层根导航：一级页面带底部导航，二级页面全屏
                NavHost(
                    navController = rootNavController,
                    startDestination = "main_graph"
                ) {
                    // 节点1：主界面，包含底部导航栏的Scaffold
                    composable("main_graph") {
                        MainScaffold(rootNavController = rootNavController)
                    }

                    // 节点2：编辑上课记录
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
                        LessonRecordFormScreen(
                            lessonId = lessonId,
                            onBack = { rootNavController.popBackStack() }
                        )
                    }

                    // 节点3：新增上课记录
                    composable(Route.LessonRecordAdd.route) {
                        LessonRecordFormScreen(
                            onBack = { rootNavController.popBackStack() }
                        )
                    }

                    // 节点4：新增缴费记录
                    composable(Route.PaymentRecordAdd.route) {
                        // 缴费相关页面统一套收款风格局部主题
                        PaymentTheme {
                            PaymentFormScreen(
                                onBack = { rootNavController.popBackStack() }
                            )
                        }
                    }

                    // 节点4-2：编辑缴费记录
                    composable(
                        route = Route.PaymentRecordEdit.route,
                        arguments = listOf(
                            navArgument("paymentId") {
                                type = NavType.LongType
                            }
                        )
                    ) { backStackEntry ->
                        val paymentId =
                            backStackEntry.arguments?.getLong("paymentId") ?: return@composable
                        PaymentTheme {
                            PaymentFormScreen(
                                onBack = { rootNavController.popBackStack() },
                                paymentId = paymentId
                            )
                        }
                    }

                    // 节点5：学生详情
                    composable(
                        route = Route.StudentDetail.route,
                        arguments = listOf(
                            navArgument("studentId") {
                                type = NavType.LongType
                            }
                        )
                    ) { backStackEntry ->
                        val studentId =
                            backStackEntry.arguments?.getLong("studentId") ?: return@composable
                        StudentDetailScreen(
                            studentId = studentId,
                            onBack = { rootNavController.popBackStack() },
                            onEdit = { id -> rootNavController.navigate(Route.studentEdit(id)) },
                            onEditLesson = { lessonId ->
                                rootNavController.navigate(Route.lessonEdit(lessonId))
                            },
                            onEditPayment = { pid ->
                                rootNavController.navigate(Route.paymentEdit(pid))
                            }
                        )
                    }

                    // 节点6：学生管理
                    composable(Route.StudentManage.route) {
                        StudentManageScreen(
                            onBack = { rootNavController.popBackStack() },
                            onStudentClick = { studentId ->
                                rootNavController.navigate(Route.studentDetail(studentId))
                            },
                            onAddStudent = {
                                rootNavController.navigate(Route.StudentAdd.route)
                            },
                            onOpenTrash = {
                                rootNavController.navigate(Route.StudentTrash.route)
                            }
                        )
                    }

                    // 节点6-2：学生回收站
                    composable(Route.StudentTrash.route) {
                        StudentTrashScreen(
                            onBack = { rootNavController.popBackStack() }
                        )
                    }

                    // 节点7：新增学生
                    composable(Route.StudentAdd.route) {
                        StudentFormScreen(
                            onBack = { rootNavController.popBackStack() }
                        )
                    }

                    // 节点7-2：编辑学生
                    composable(
                        route = Route.StudentEdit.route,
                        arguments = listOf(
                            navArgument("studentId") {
                                type = NavType.LongType
                            }
                        )
                    ) { backStackEntry ->
                        val studentId =
                            backStackEntry.arguments?.getLong("studentId") ?: return@composable
                        StudentFormScreen(
                            onBack = { rootNavController.popBackStack() },
                            studentId = studentId
                        )
                    }

                    // 节点8：教师管理
                    composable(Route.TeacherManage.route) {
                        TeacherManageScreen(
                            onBack = { rootNavController.popBackStack() },
                            onTeacherClick = { teacherId ->
                                rootNavController.navigate(Route.teacherDetail(teacherId))
                            },
                            onAddTeacher = {
                                rootNavController.navigate(Route.TeacherAdd.route)
                            },
                            onOpenTrash = {
                                rootNavController.navigate(Route.TeacherTrash.route)
                            }
                        )
                    }

                    // 节点8-1：教师回收站
                    composable(Route.TeacherTrash.route) {
                        TeacherTrashScreen(
                            onBack = { rootNavController.popBackStack() }
                        )
                    }

                    // 节点8-2：教师详情
                    composable(
                        route = Route.TeacherDetail.route,
                        arguments = listOf(
                            navArgument("teacherId") {
                                type = NavType.LongType
                            }
                        )
                    ) { backStackEntry ->
                        val teacherId =
                            backStackEntry.arguments?.getLong("teacherId") ?: return@composable
                        TeacherDetailScreen(
                            teacherId = teacherId,
                            onBack = { rootNavController.popBackStack() },
                            onEdit = { id -> rootNavController.navigate(Route.teacherEdit(id)) },
                            onEditLesson = { lessonId ->
                                rootNavController.navigate(Route.lessonEdit(lessonId))
                            }
                        )
                    }

                    // 节点9：新增教师
                    composable(Route.TeacherAdd.route) {
                        TeacherFormScreen(
                            onBack = { rootNavController.popBackStack() }
                        )
                    }

                    // 节点9-2：编辑教师
                    composable(
                        route = Route.TeacherEdit.route,
                        arguments = listOf(
                            navArgument("teacherId") {
                                type = NavType.LongType
                            }
                        )
                    ) { backStackEntry ->
                        val teacherId =
                            backStackEntry.arguments?.getLong("teacherId") ?: return@composable
                        TeacherFormScreen(
                            onBack = { rootNavController.popBackStack() },
                            teacherId = teacherId
                        )
                    }

                    // 节点10：统计数据
                    composable(Route.Statistics.route) {
                        SettingsTheme {
                            StatisticsScreen(
                                onBack = { rootNavController.popBackStack() }
                            )
                        }
                    }

                    // 节点11：导出数据
                    composable(Route.Export.route) {
                        ExportScreen(
                            onBack = { rootNavController.popBackStack() }
                        )
                    }

                    // 节点12：提醒事项
                    composable(Route.Reminder.route) {
                        SettingsTheme {
                            ReminderScreen(
                                onBack = { rootNavController.popBackStack() },
                                onOpenStudent = { studentId ->
                                    rootNavController.navigate(Route.studentDetail(studentId))
                                }
                            )
                        }
                    }

                    // 节点13：备份与恢复
                    composable(Route.Backup.route) {
                        SettingsTheme {
                            BackupScreen(
                                onBack = { rootNavController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 包含底部导航的主脚手架，内部再放子NavHost，只渲染3个一级Tab页面
 */
@Composable
fun MainScaffold(rootNavController: NavHostController) {
    val tabNavController = rememberNavController()

    val lessonIcon = ImageVector.vectorResource(R.drawable.ic_lesson_record)
    val paymentIcon = ImageVector.vectorResource(R.drawable.ic_payment_record)

    val bottomItems = listOf(
        BottomNavItem(
            route = Route.LessonRecordList.route,
            label = "上课记录",
            icon = lessonIcon,
            selectedIcon = lessonIcon
        ),
        BottomNavItem(
            route = Route.PaymentRecordList.route,
            label = "缴费记录",
            icon = paymentIcon,
            selectedIcon = paymentIcon
        ),
        BottomNavItem(
            route = Route.Settings.route,
            label = "设置",
            icon = Icons.Outlined.Settings,
            selectedIcon = Icons.Filled.Settings
        )
    )

    Scaffold(
        // 外层只负责底部导航，上下系统栏内边距交给各页面自己的顶栏处理，
        // 否则顶栏会把状态栏内边距吃两遍，比二级页面高出一截
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // 底栏：白偏灰 + 顶部一层轻投影，和内容区拉开层级
            Surface(
                color = barBackgroundColor(),
                contentColor = barContentColor(),
                shadowElevation = 3.dp
            ) {
                Column {
                    // 顶部一条极淡分割线，和顶栏的分割线呼应
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    NavigationBar(
                        containerColor = Color.Transparent,
                        contentColor = barContentColor()
                    ) {
                        val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination

                        // 三个页面的选中色各自不同，从底栏就能看出当前在哪一页
                        val accent = when (currentDestination?.route) {
                            Route.PaymentRecordList.route -> PaymentAccent
                            Route.Settings.route -> SettingsAccent
                            else -> HomeAccent
                        }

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
                                        imageVector = if (selected) item.selectedIcon else item.icon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = accent,
                                    indicatorColor = accent.copy(alpha = 0.12f),
                                    unselectedIconColor = barContentColor().copy(alpha = 0.6f),
                                    unselectedTextColor = barContentColor().copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // 只取底栏高度；并把这段内边距标记为已消费，
        // 避免子页面的 Scaffold 再把系统导航栏内边距加一遍
        val bottomBarPadding = innerPadding.calculateBottomPadding()
        // Tab页面的子NavHost
        NavHost(
            navController = tabNavController,
            startDestination = Route.LessonRecordList.route,
            modifier = Modifier
                .padding(bottom = bottomBarPadding)
                .consumeWindowInsets(PaddingValues(bottom = bottomBarPadding))
        ) {
            composable(Route.LessonRecordList.route) {
                LessonRecordListScreen(
                    navigateToEditLesson = { lessonId ->
                        rootNavController.navigate(Route.lessonEdit(lessonId))
                    },
                    navigateToAddLesson = {
                        rootNavController.navigate(Route.LessonRecordAdd.route)
                    }
                )
            }
            composable(Route.PaymentRecordList.route) {
                // 缴费页套一层收款风格局部主题，不影响主页与设置页
                PaymentTheme {
                    PaymentRecordScreen(
                        navigateToAddPayment = {
                            rootNavController.navigate(Route.PaymentRecordAdd.route)
                        },
                        navigateToEditPayment = { paymentId ->
                            rootNavController.navigate(Route.paymentEdit(paymentId))
                        }
                    )
                }
            }
            composable(Route.Settings.route) {
                // 设置页用中性石墨色
                SettingsTheme {
                    SettingsScreen(
                        onStudentManage = {
                            rootNavController.navigate(Route.StudentManage.route)
                        },
                        onTeacherManage = {
                            rootNavController.navigate(Route.TeacherManage.route)
                        },
                        onStatistics = {
                            rootNavController.navigate(Route.Statistics.route)
                        },
                        onExport = {
                            rootNavController.navigate(Route.Export.route)
                        },
                        onReminder = {
                            rootNavController.navigate(Route.Reminder.route)
                        },
                        onBackup = {
                            rootNavController.navigate(Route.Backup.route)
                        }
                    )
                }
            }
        }
    }
}
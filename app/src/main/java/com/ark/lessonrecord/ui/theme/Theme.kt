package com.ark.lessonrecord.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

// ========== 全局配色 ==========
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00668A),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF4D626E),
    tertiary = Color(0xFF799FA9),
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF76A8F3),
    onPrimaryContainer = Color(0xFF000000),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF72D1FF),
    onPrimary = Color(0xFF000000),
    secondary = Color(0xFFB2C9D7),
    tertiary = Color(0xFFC0C4DD),
    background = Color(0xFF101417),
    surface = Color(0xFF181C20),
    primaryContainer = Color(0xFF76A8F3),
    onPrimaryContainer = Color(0xFF000000),
)

// ========== 学生局部主题：只替换 secondaryContainer 为浅蓝色 ==========
private fun createStudentLightScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        secondaryContainer = Color(0xFFE6F4FF),
        onSecondaryContainer = Color(0xFF002F5F)
    )
}

private fun createStudentDarkScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        secondaryContainer = Color(0xFF00477D),
        onSecondaryContainer = Color(0xFFD1E8FF)
    )
}

// ========== 教师局部主题：只替换 tertiaryContainer 为浅红色 ==========
private fun createTeacherLightScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        tertiaryContainer = Color(0xFFFFECEC),
        onTertiaryContainer = Color(0xFF660000)
    )
}

private fun createTeacherDarkScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        tertiaryContainer = Color(0xFF8C1D1D),
        onTertiaryContainer = Color(0xFFFFD8D8)
    )
}

/**
 * 判断当前外层主题是不是暗色
 * 直接看背景色亮度，比再调一次 isSystemInDarkTheme() 更可靠：
 * 外层可能被显式指定了 darkTheme，也可能走了系统取色
 */
private fun ColorScheme.isDarkScheme(): Boolean = background.luminance() < 0.5f

@Composable
fun StudentTheme(
    content: @Composable () -> Unit
) {
    // 继承外层全局配色，只改需要的两个容器色
    val globalScheme = MaterialTheme.colorScheme
    val localScheme = if (globalScheme.isDarkScheme()) {
        createStudentDarkScheme(globalScheme)
    } else {
        createStudentLightScheme(globalScheme)
    }

    MaterialTheme(
        colorScheme = localScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

@Composable
fun TeacherTheme(
    content: @Composable () -> Unit
) {
    val globalScheme = MaterialTheme.colorScheme
    val localScheme = if (globalScheme.isDarkScheme()) {
        createTeacherDarkScheme(globalScheme)
    } else {
        createTeacherLightScheme(globalScheme)
    }

    MaterialTheme(
        colorScheme = localScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

/**
 * 全局主题
 * @param darkTheme 是否暗色，默认跟随系统
 * @param dynamicColor 是否使用系统取色（Android 12+）。
 * 默认关闭，否则下面自定义的整套配色在 Android 12 及以上完全不会生效
 */
@Composable
fun LessonRecordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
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
import androidx.compose.ui.platform.LocalContext

// ========== 全局配色（你的原有，不动） ==========
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00668A),
    onPrimary = Color.Red,
    secondary = Color(0xFF4D626E),
    tertiary = Color(0xFF799FA9),
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF76A8F3),
    onPrimaryContainer = Color(0xFF000000),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF72D1FF),
    secondary = Color(0xFFB2C9D7),
    tertiary = Color(0xFFC0C4DD),
    background = Color(0xFF101417),
    surface = Color(0xFF181C20),
    primaryContainer = Color(0xFF76A8F3),
    onPrimaryContainer = Color(0xFF000000),
)

// ========== 学生局部主题：替换 secondaryContainer / onSecondaryContainer 为浅蓝色 ==========
private fun createStudentLightScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        secondaryContainer = Color(0xFFE6F4FF),
        onSecondaryContainer = Color(0xFF002F5F),
        primary = Color(0xFF00668A),
        onPrimary = Color.Red,
    )
}

private fun createStudentDarkScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        secondaryContainer = Color(0xFF00477D),
        onSecondaryContainer = Color(0xFFD1E8FF),
        primary = Color(0xFF00668A),
        onPrimary = Color.Red,
    )
}

// ========== 教师局部主题：替换 tertiaryContainer / onTertiaryContainer 为浅红色 ==========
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

@Composable
fun StudentTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // 获取外层全局的colorScheme，只copy修改我们需要的两个容器色，其余全部继承全局
    val globalScheme = MaterialTheme.colorScheme
    val localScheme =
        if (darkTheme) createStudentDarkScheme(globalScheme) else createStudentLightScheme(
            globalScheme
        )

    MaterialTheme(
        colorScheme = localScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

@Composable
fun TeacherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val globalScheme = MaterialTheme.colorScheme
    val localScheme =
        if (darkTheme) createTeacherDarkScheme(globalScheme) else createTeacherLightScheme(
            globalScheme
        )

    MaterialTheme(
        colorScheme = localScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

@Composable
fun LessonRecordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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
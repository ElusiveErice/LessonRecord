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

// ========== 全局配色：低饱和灰蓝，安静不刺眼，用于主页与底部导航 ==========
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4E6A79),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE8EF),
    onPrimaryContainer = Color(0xFF1B2E38),
    secondary = Color(0xFF6E8089),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDF1F4),
    onSecondaryContainer = Color(0xFF2A3439),
    tertiary = Color(0xFF8C9AA3),
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEF1F4),
    // 下面这几档是 Material3 卡片、分割线默认会取的颜色。
    // 不写就会落回系统自带的紫调基色，卡片会泛紫，所以按中性灰蓝补齐
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF1F3F6),
    surfaceContainerHigh = Color(0xFFEBEFF2),
    surfaceContainerHighest = Color(0xFFE4EAEE),
    surfaceDim = Color(0xFFDDE2E6),
    surfaceBright = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF5C6B73),
    outline = Color(0xFFBCC6CC),
    outlineVariant = Color(0xFFDCE3E8),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C3D2),
    onPrimary = Color(0xFF13242C),
    primaryContainer = Color(0xFF2B4049),
    onPrimaryContainer = Color(0xFFD7E7EF),
    secondary = Color(0xFFB3C4CC),
    onSecondary = Color(0xFF1B272D),
    secondaryContainer = Color(0xFF2A3439),
    onSecondaryContainer = Color(0xFFDDE6EA),
    tertiary = Color(0xFFB8C6CE),
    background = Color(0xFF111518),
    surface = Color(0xFF181D20),
    surfaceVariant = Color(0xFF262E33),
    surfaceContainerLowest = Color(0xFF0C1012),
    surfaceContainerLow = Color(0xFF161B1E),
    surfaceContainer = Color(0xFF1A2023),
    surfaceContainerHigh = Color(0xFF242B2F),
    surfaceContainerHighest = Color(0xFF2E3639),
    surfaceDim = Color(0xFF111518),
    surfaceBright = Color(0xFF353D41),
    onSurfaceVariant = Color(0xFFB0BEC5),
    outline = Color(0xFF4A575E),
    outlineVariant = Color(0xFF3A464C),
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
internal fun ColorScheme.isDarkScheme(): Boolean = background.luminance() < 0.5f

// ========== 顶栏/底栏：微信式白偏灰，暗色主题下自动转深 ==========
@Composable
fun barBackgroundColor(): Color {
    return if (MaterialTheme.colorScheme.isDarkScheme()) {
        Color(0xFF1C1C1C)
    } else {
        Color(0xFFF7F7F7)
    }
}

@Composable
fun barContentColor(): Color {
    return if (MaterialTheme.colorScheme.isDarkScheme()) {
        Color(0xFFEDEDED)
    } else {
        Color(0xFF191919)
    }
}

// ========== 三个页面的强调色，用于底栏选中态 ==========
/** 主页（上课记录）：灰蓝 */
val HomeAccent = Color(0xFF4E6A79)

/** 缴费记录：墨绿 */
val PaymentAccent = Color(0xFF1F7A5A)

/** 设置：暖石墨 */
val SettingsAccent = Color(0xFF57524D)

// ========== 设置页局部主题：暖石墨 + 浅暖灰，克制的中性色 ==========
private fun createSettingsLightScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        primary = SettingsAccent,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF2EFEA),
        onPrimaryContainer = Color(0xFF2A2622),
        secondary = Color(0xFF6B6560),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF4F2EF),
        onSecondaryContainer = Color(0xFF33302C),
        surfaceVariant = Color(0xFFF4F2EF),
        onSurfaceVariant = Color(0xFF5F5A55),
        outline = Color(0xFFC9C4BE)
    )
}

private fun createSettingsDarkScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        primary = Color(0xFFD3CBC2),
        onPrimary = Color(0xFF2A2622),
        primaryContainer = Color(0xFF3A3530),
        onPrimaryContainer = Color(0xFFEDE7E0),
        secondary = Color(0xFFC3BBB4),
        onSecondary = Color(0xFF2A2622),
        secondaryContainer = Color(0xFF322E2A),
        onSecondaryContainer = Color(0xFFE6E1DA),
        surfaceVariant = Color(0xFF322E2A),
        onSurfaceVariant = Color(0xFFC0B9B2),
        outline = Color(0xFF575250)
    )
}

/**
 * 设置页主题：只在该页面内生效
 */
@Composable
fun SettingsTheme(
    content: @Composable () -> Unit
) {
    val globalScheme = MaterialTheme.colorScheme
    val localScheme = if (globalScheme.isDarkScheme()) {
        createSettingsDarkScheme(globalScheme)
    } else {
        createSettingsLightScheme(globalScheme)
    }

    MaterialTheme(
        colorScheme = localScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

// ========== 缴费页局部主题：深绿 + 浅金，账本/收款的感觉 ==========
private fun createPaymentLightScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        primary = Color(0xFF1F7A5A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE4F3EA),
        onPrimaryContainer = Color(0xFF0B3A2A),
        secondary = Color(0xFF8A6E3C),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFBF3DF),
        onSecondaryContainer = Color(0xFF4A3A16),
        tertiary = Color(0xFFB08A3E),
        surfaceVariant = Color(0xFFF1F5F2),
        onSurfaceVariant = Color(0xFF56655C),
        outline = Color(0xFFC2CEC6)
    )
}

private fun createPaymentDarkScheme(base: ColorScheme): ColorScheme {
    return base.copy(
        primary = Color(0xFF7ED9B0),
        onPrimary = Color(0xFF003828),
        primaryContainer = Color(0xFF13543E),
        onPrimaryContainer = Color(0xFFC9F0DC),
        secondary = Color(0xFFD8BE85),
        onSecondary = Color(0xFF3A2C08),
        secondaryContainer = Color(0xFF3A342A),
        onSecondaryContainer = Color(0xFFF0E4CB),
        tertiary = Color(0xFFD8BE85),
        surfaceVariant = Color(0xFF232B26),
        onSurfaceVariant = Color(0xFFB6C4BC),
        outline = Color(0xFF4C5850)
    )
}

/**
 * 缴费页主题：只在该页面内生效，不影响主页和管理页
 */
@Composable
fun PaymentTheme(
    content: @Composable () -> Unit
) {
    val globalScheme = MaterialTheme.colorScheme
    val localScheme = if (globalScheme.isDarkScheme()) {
        createPaymentDarkScheme(globalScheme)
    } else {
        createPaymentLightScheme(globalScheme)
    }

    MaterialTheme(
        colorScheme = localScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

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
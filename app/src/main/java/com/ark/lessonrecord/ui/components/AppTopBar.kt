package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.ui.theme.barBackgroundColor
import com.ark.lessonrecord.ui.theme.barContentColor

/**
 * 全局统一顶栏，微信风格：白偏灰底、标题居中、右侧放操作图标
 * @param title 标题
 * @param onBack 返回回调，为null时不显示返回箭头（一级页面）
 * @param actions 右侧操作区，通常是新增按钮
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val bgColor = barBackgroundColor()
    val contentColor = barContentColor()

    // 顶栏底部带一层轻微投影，与内容区拉开层级（和学生管理页卡片的阴影同一套观感）
    Surface(
        color = bgColor,
        contentColor = contentColor,
        shadowElevation = 3.dp
    ) {
        Column {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = contentColor
                            )
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = bgColor,
                    titleContentColor = contentColor,
                    navigationIconContentColor = contentColor,
                    actionIconContentColor = contentColor
                )
            )
            // 极淡的分割线：亮色下是阴影的收边，暗色下保证边界清晰
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        }
    }
}
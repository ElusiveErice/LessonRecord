package com.ark.lessonrecord.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/**
 * 性别下拉选项（学生、教师表单共用）
 */
val genderOptionList = listOf("男", "女")

/**
 * 表单控件下方的小红字错误提示
 * @param text 提示文案
 */
@Composable
fun FormErrorTip(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall
    )
}
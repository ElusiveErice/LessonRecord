package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 内置固定科目数据源
 */
val subjectOptionList = listOf(
    "语文", "数学", "英语", "物理", "化学",
    "生物", "政治", "历史", "地理"
)

sealed interface SubjectSelectMode {
    /** 单选：上课记录场景，选中返回单个科目字符串 */
    data class Single(val selected: String?, val onSelect: (String) -> Unit) : SubjectSelectMode

    /** 多选：教师场景，选中返回科目列表，数据库存储用 joinToString(",") */
    data class Multi(val selectedList: List<String>, val onSelectChange: (List<String>) -> Unit) : SubjectSelectMode
}

/**
 * 通用科目选择组件
 * @param mode 单选/多选模式
 * @param label 输入框label文字
 * @param isError 是否错误状态
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectSelect(
    mode: SubjectSelectMode,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }

    // 展示文本
    val displayText = when (mode) {
        is SubjectSelectMode.Single -> mode.selected ?: "请选择科目"
        is SubjectSelectMode.Multi -> {
            if (mode.selectedList.isEmpty()) "请选择科目"
            else mode.selectedList.joinToString("、")
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            isError = isError,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.height(240.dp)
        ) {
            when (mode) {
                is SubjectSelectMode.Single -> {
                    // 单选：RadioButton
                    subjectOptionList.forEach { subject ->
                        DropdownMenuItem(
                            text = {
                                androidx.compose.foundation.layout.Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = mode.selected == subject,
                                        onClick = null
                                    )
                                    Text(text = subject)
                                }
                            },
                            onClick = {
                                mode.onSelect(subject)
                                expanded = false
                            }
                        )
                    }
                }

                is SubjectSelectMode.Multi -> {
                    // 多选：Checkbox
                    subjectOptionList.forEach { subject ->
                        val checked = subject in mode.selectedList
                        DropdownMenuItem(
                            text = {
                                androidx.compose.foundation.layout.Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Text(text = subject)
                                }
                            },
                            onClick = {
                                val newList = if (checked) {
                                    mode.selectedList - subject
                                } else {
                                    mode.selectedList + subject
                                }
                                mode.onSelectChange(newList)
                            }
                        )
                    }
                }
            }
        }
    }
}
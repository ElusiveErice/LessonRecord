package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * 通用下拉选择组件，基于 DropdownMenu
 * @param items 选项数据源集合
 * @param selected 当前选中项，可为null
 * @param displayText 把T转为展示文本
 * @param onItemSelect 选中回调
 * @param label 输入框label文字
 * @param isError 是否错误状态
 * @param modifier 外部修饰符
 * @param itemKey 每个下拉条目的唯一key，可选
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> CommonDropdownSelect(
    items: List<T>,
    selected: T?,
    displayText: (T) -> String,
    onItemSelect: (T) -> Unit,
    label: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
    itemKey: ((T) -> Any)? = null
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.let(displayText) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            isError = isError,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { it ->
                DropdownMenuItem(
                    text = { Text(displayText(it)) },
                    onClick = {
                        onItemSelect(it)
                        expanded = false
                    }
                )
            }
        }
    }
}

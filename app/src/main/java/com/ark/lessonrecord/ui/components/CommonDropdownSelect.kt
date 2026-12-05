package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 通用下拉选择组件（单选）
 *
 * 只读输入框 + 透明点击层 + [AnchoredPopupMenu] 弹层。和 [SubjectSelect] 用同一套弹层：
 * 不用 ExposedDropdownMenuBox（每次展开要重新锚定、抢焦点），也不用 Material 的 DropdownMenu
 * （放不下时会整块翻到输入框上方，且条目会一次性建 Material 组件）。
 *
 * @param items 选项数据源集合
 * @param selected 当前选中项，可为null
 * @param displayText 把T转为展示文本
 * @param onItemSelect 选中回调
 * @param label 输入框label文字
 * @param isError 是否错误状态
 * @param modifier 外部修饰符
 * @param itemKey 每个下拉条目的唯一key（保留参数兼容旧调用；弹层是普通 Column，不依赖 key）
 */
@Composable
fun <T> CommonDropdownSelect(
    items: List<T>,
    selected: T?,
    displayText: (T) -> String,
    onItemSelect: (T) -> Unit,
    label: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") itemKey: ((T) -> Any)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val anchor = rememberMenuAnchorState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .recordMenuAnchor(anchor)
    ) {
        OutlinedTextField(
            value = selected?.let(displayText) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            isError = isError,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "选择$label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )

        // 透明点击层：只负责展开弹层，输入框本身不参与焦点/输入法
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )

        AnchoredPopupMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchor = anchor
        ) {
            if (items.isEmpty()) {
                DropdownOptionRow(
                    text = "暂无数据",
                    selected = false,
                    enabled = false,
                    onClick = {}
                )
            } else {
                items.forEach { item ->
                    val isSelected = item == selected
                    DropdownOptionRow(
                        text = displayText(item),
                        selected = isSelected,
                        enabled = true,
                        onClick = {
                            onItemSelect(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * 菜单条目：轻量 Row + 勾选标记，不用 DropdownMenuItem
 */
@Composable
private fun DropdownOptionRow(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = when {
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                selected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
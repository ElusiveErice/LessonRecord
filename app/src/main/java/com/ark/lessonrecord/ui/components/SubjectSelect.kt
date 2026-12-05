package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
 *
 * 只读输入框 + 透明点击层 + [AnchoredPopupMenu] 弹层（不用 ExposedDropdownMenuBox，也不用 Material 的
 * DropdownMenu），原因见 AnchoredPopupMenu 的注释：一是展开更快，二是弹层不会被翻到输入框上方。
 * 条目是轻量 Row，指示器用 Canvas 自绘，比 Material 的 RadioButton/Checkbox 省掉一套动画和交互状态。
 *
 * @param mode 单选/多选模式
 * @param label 输入框label文字
 * @param isError 是否错误状态
 */
@Composable
fun SubjectSelect(
    mode: SubjectSelectMode,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    val anchor = rememberMenuAnchorState()

    // 展示文本
    val displayText = when (mode) {
        is SubjectSelectMode.Single -> mode.selected ?: "请选择科目"
        is SubjectSelectMode.Multi -> {
            if (mode.selectedList.isEmpty()) "请选择科目"
            else mode.selectedList.joinToString("、")
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .recordMenuAnchor(anchor)
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            isError = isError,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "选择科目",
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
            subjectOptionList.forEach { subject ->
                val checked = when (mode) {
                    is SubjectSelectMode.Single -> mode.selected == subject
                    is SubjectSelectMode.Multi -> subject in mode.selectedList
                }
                SubjectOptionRow(
                    text = subject,
                    checked = checked,
                    multi = mode is SubjectSelectMode.Multi,
                    onClick = {
                        when (mode) {
                            is SubjectSelectMode.Single -> {
                                mode.onSelect(subject)
                                expanded = false
                            }

                            is SubjectSelectMode.Multi -> {
                                val newList = if (checked) {
                                    mode.selectedList - subject
                                } else {
                                    mode.selectedList + subject
                                }
                                mode.onSelectChange(newList)
                            }
                        }
                    }
                )
            }
        }
    }
}

/**
 * 菜单条目：轻量 Row，不用 DropdownMenuItem（少一层 textStyle 注入和最小高度逻辑）
 */
@Composable
private fun SubjectOptionRow(
    text: String,
    checked: Boolean,
    multi: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SubjectIndicator(checked = checked, multi = multi)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 选中指示器：Canvas 自绘，单选画圆点、多选画勾选框。
 * 比 Material 的 RadioButton/Checkbox 轻得多（没有 interactionSource、没有状态动画）
 */
@Composable
private fun SubjectIndicator(checked: Boolean, multi: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    val idleColor = MaterialTheme.colorScheme.outline
    val onAccent = MaterialTheme.colorScheme.onPrimary

    Canvas(modifier = Modifier.size(20.dp)) {
        val strokeWidth = 1.8.dp.toPx()
        val side = size.minDimension

        if (multi) {
            val corner = CornerRadius(4.dp.toPx())
            if (checked) {
                drawRoundRect(color = accent, cornerRadius = corner)
                // 白色对勾
                drawLine(
                    color = onAccent,
                    start = Offset(side * 0.27f, side * 0.52f),
                    end = Offset(side * 0.44f, side * 0.69f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = onAccent,
                    start = Offset(side * 0.44f, side * 0.69f),
                    end = Offset(side * 0.74f, side * 0.33f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            } else {
                drawRoundRect(color = idleColor, cornerRadius = corner, style = Stroke(strokeWidth))
            }
        } else {
            drawCircle(
                color = if (checked) accent else idleColor,
                radius = side / 2 - strokeWidth / 2,
                style = Stroke(strokeWidth)
            )
            if (checked) {
                drawCircle(color = accent, radius = side / 2 - 6.5.dp.toPx())
            }
        }
    }
}
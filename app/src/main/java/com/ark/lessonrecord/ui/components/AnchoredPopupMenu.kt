package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/** 弹层最多这么高，超了在弹层内部滚动 */
internal val MENU_MAX_HEIGHT = 352.dp

/** 下方至少留这么多空间才认为"放得下"，否则改从输入框上方展开 */
internal val MENU_MIN_HEIGHT = 168.dp

/** 弹层与输入框之间的间距 */
private val MENU_GAP = 4.dp

/** 弹层与屏幕边缘的最小间距 */
private val MENU_EDGE_MARGIN = 12.dp

/**
 * 下拉弹层的锚点信息（窗口坐标系，单位像素）。
 * 输入框布局完成后由 [recordMenuAnchor] 写入，弹层靠它定位并计算可用高度。
 */
internal class MenuAnchorState {
    var topPx by mutableIntStateOf(0)
    var bottomPx by mutableIntStateOf(0)
    var widthPx by mutableIntStateOf(0)
}

@Composable
internal fun rememberMenuAnchorState(): MenuAnchorState = remember { MenuAnchorState() }

/**
 * 把当前节点的位置记到锚点状态里
 */
internal fun Modifier.recordMenuAnchor(state: MenuAnchorState): Modifier =
    onGloballyPositioned { coords ->
        val bounds = coords.boundsInWindow()
        state.topPx = bounds.top.toInt()
        state.bottomPx = bounds.bottom.toInt()
        state.widthPx = bounds.width.toInt()
    }

/**
 * 贴合输入框的下拉弹层。
 *
 * 不用 Material 的 DropdownMenu 是因为它按最大高度算位置，放不下时会整块翻到输入框上方，
 * 看上去像"悬在屏幕中间"。这里自己算上下可用空间：优先在下方展开，空间不够就压缩弹层高度、
 * 在内部滚动，始终保持"从输入框下方拉出来"的效果。
 * 另外弹层是裸 Popup、没有展开动画，配合轻量条目展开更快。
 *
 * @param expanded 是否展开
 * @param onDismissRequest 点击外部/返回键回调
 * @param anchor 锚点信息，必须挂在同一个输入框上
 * @param content 弹层内容（通常是一列选项）
 */
@Composable
internal fun AnchoredPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchor: MenuAnchorState,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return

    val density = LocalDensity.current
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    val gapPx = with(density) { MENU_GAP.toPx() }
    val edgeMarginPx = with(density) { MENU_EDGE_MARGIN.toPx() }

    val spaceBelowPx = (windowHeightPx - anchor.bottomPx - edgeMarginPx).coerceAtLeast(0f)
    val spaceAbovePx = (anchor.topPx - edgeMarginPx).coerceAtLeast(0f)
    val minHeightPx = with(density) { MENU_MIN_HEIGHT.toPx() }

    // 下方够高就往下展开；不够就往上（上方也不够时选空间更大的一侧，并压高度）
    val placeBelow = spaceBelowPx >= minHeightPx || spaceBelowPx >= spaceAbovePx
    val availablePx = if (placeBelow) spaceBelowPx else spaceAbovePx

    val menuMaxHeight: Dp = with(density) { availablePx.toDp() }
        .coerceAtMost(MENU_MAX_HEIGHT)
        .coerceAtLeast(MENU_MIN_HEIGHT / 2)
    val anchorWidth: Dp = with(density) { anchor.widthPx.toDp() }

    Popup(
        popupPositionProvider = AnchoredMenuPositionProvider(
            gapPx = gapPx.toInt(),
            placeBelow = placeBelow
        ),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            modifier = Modifier
                .width(anchorWidth)
                .heightIn(max = menuMaxHeight),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                content = content
            )
        }
    }
}

/**
 * 把弹层贴在输入框正下方；向上展开时反过来贴在输入框上沿
 */
private class AnchoredMenuPositionProvider(
    private val gapPx: Int,
    private val placeBelow: Boolean
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = anchorBounds.left
        val y = if (placeBelow) {
            anchorBounds.bottom + gapPx
        } else {
            anchorBounds.top - gapPx - popupContentSize.height
        }
        // 兜底：不要跑出窗口左右边界
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        return IntOffset(x.coerceIn(0, maxX), y.coerceAtLeast(0))
    }
}
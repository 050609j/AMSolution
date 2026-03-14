package com.amsolution.ui.components.blocks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.amsolution.data.models.BlockType

/**
 * Scratch 스타일 블록 외형 렌더러.
 *
 * 블록 타입별 모양:
 * - TRIGGER   : 둥근 상단 + 하단 돌기 (퍼즐 볼록) - 스택 시작점
 * - CONDITION : 다이아몬드/육각형 모양 (If 판단 블록)
 * - ACTION    : 상단 홈 + 하단 돌기 (퍼즐 스타일, 체인 가능)
 *
 *  ╭───────────────╮   ← Trigger: 둥근 상단
 *  │  ▶ TRIGGER    │
 *  ╰──┬──┬─────────╯   ← 하단에 돌기(bump) = 자식 연결 표시
 *
 *  ╭──┴──┴──────────╮  ← Action/Condition: 상단에 홈(notch)
 *  │  ⚡ ACTION      │
 *  ╰──┬──┬──────────╯
 */
object BlockShape {

    // 퍼즐 돌기 치수 (dp 기준)
    const val NOTCH_WIDTH = 24f
    const val NOTCH_HEIGHT = 8f
    const val NOTCH_OFFSET_X = 20f
    const val CORNER_RADIUS = 10f

    // 조건(다이아몬드) 블록 들여쓰기
    const val CONDITION_INDENT = 16f

    /**
     * Trigger 블록 경로: 상단 둥근 + 하단 돌기
     */
    fun triggerPath(width: Float, height: Float): Path = Path().apply {
        val r = CORNER_RADIUS

        // 상단 왼쪽 둥근 모서리
        moveTo(r, 0f)
        lineTo(width - r, 0f)
        quadraticTo(width, 0f, width, r)

        // 오른쪽
        lineTo(width, height - NOTCH_HEIGHT)

        // 하단 돌기 (오른쪽→왼쪽)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH, height - NOTCH_HEIGHT)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.75f, height)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.25f, height)
        lineTo(NOTCH_OFFSET_X, height - NOTCH_HEIGHT)

        // 하단 왼쪽
        lineTo(0f, height - NOTCH_HEIGHT)
        lineTo(0f, r)
        quadraticTo(0f, 0f, r, 0f)
        close()
    }

    /**
     * Action 블록 경로: 상단 홈 + 하단 돌기 (체인 연결)
     */
    fun actionPath(width: Float, height: Float): Path = Path().apply {
        val r = CORNER_RADIUS

        // 상단: 왼쪽 → 홈(notch) → 오른쪽
        moveTo(0f, 0f)
        lineTo(NOTCH_OFFSET_X, 0f)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.25f, NOTCH_HEIGHT)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.75f, NOTCH_HEIGHT)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH, 0f)
        lineTo(width - r, 0f)
        quadraticTo(width, 0f, width, r)

        // 오른쪽 면
        lineTo(width, height - NOTCH_HEIGHT)

        // 하단 돌기
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH, height - NOTCH_HEIGHT)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.75f, height)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.25f, height)
        lineTo(NOTCH_OFFSET_X, height - NOTCH_HEIGHT)

        lineTo(r, height - NOTCH_HEIGHT)
        quadraticTo(0f, height - NOTCH_HEIGHT, 0f, height - NOTCH_HEIGHT - r)
        lineTo(0f, 0f)
        close()
    }

    /**
     * Condition 블록 경로: 좌측 들여쓰기 + 상단 홈 + 하단 돌기 (C자 모양)
     * 자식 블록이 들어갈 공간(mouth)을 포함합니다.
     */
    fun conditionPath(
        width: Float,
        headerHeight: Float,
        innerHeight: Float,   // 자식 블록들이 들어가는 높이
        footerHeight: Float = 32f
    ): Path = Path().apply {
        val r = CORNER_RADIUS
        val indent = CONDITION_INDENT + NOTCH_OFFSET_X + NOTCH_WIDTH + 8f

        // ── 헤더 상단 (홈 포함) ──
        moveTo(0f, 0f)
        lineTo(NOTCH_OFFSET_X, 0f)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.25f, NOTCH_HEIGHT)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.75f, NOTCH_HEIGHT)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH, 0f)
        lineTo(width - r, 0f)
        quadraticTo(width, 0f, width, r)

        // 우측 면 (헤더)
        lineTo(width, headerHeight - NOTCH_HEIGHT)

        // 헤더 하단 돌기 (자식 블록 진입 시작점)
        lineTo(indent + NOTCH_WIDTH, headerHeight - NOTCH_HEIGHT)
        lineTo(indent + NOTCH_WIDTH * 0.75f, headerHeight)
        lineTo(indent + NOTCH_WIDTH * 0.25f, headerHeight)
        lineTo(indent, headerHeight - NOTCH_HEIGHT)

        // 내부 오른쪽 (자식 영역)
        lineTo(indent, headerHeight + innerHeight)

        // 내부 바닥 돌기 (자식 마지막 블록 연결)
        lineTo(indent + NOTCH_OFFSET_X, headerHeight + innerHeight)
        lineTo(indent + NOTCH_OFFSET_X + NOTCH_WIDTH * 0.25f, headerHeight + innerHeight + NOTCH_HEIGHT)
        lineTo(indent + NOTCH_OFFSET_X + NOTCH_WIDTH * 0.75f, headerHeight + innerHeight + NOTCH_HEIGHT)
        lineTo(indent + NOTCH_OFFSET_X + NOTCH_WIDTH, headerHeight + innerHeight)

        // 하단 footerHeight (Else 영역)
        lineTo(width, headerHeight + innerHeight)
        lineTo(width, headerHeight + innerHeight + footerHeight - NOTCH_HEIGHT)

        // 외부 하단 돌기 (다음 블록 연결)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH, headerHeight + innerHeight + footerHeight - NOTCH_HEIGHT)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.75f, headerHeight + innerHeight + footerHeight)
        lineTo(NOTCH_OFFSET_X + NOTCH_WIDTH * 0.25f, headerHeight + innerHeight + footerHeight)
        lineTo(NOTCH_OFFSET_X, headerHeight + innerHeight + footerHeight - NOTCH_HEIGHT)

        lineTo(r, headerHeight + innerHeight + footerHeight - NOTCH_HEIGHT)
        quadraticTo(0f, headerHeight + innerHeight + footerHeight - NOTCH_HEIGHT,
            0f, headerHeight + innerHeight + footerHeight - NOTCH_HEIGHT - r)

        // 왼쪽 면
        lineTo(0f, 0f)
        close()
    }

    /**
     * 블록 타입에 따라 배경색과 경계색 반환
     */
    fun colorsForType(blockType: BlockType, baseColor: Color): Pair<Color, Color> {
        val background = baseColor
        val border = baseColor.copy(
            red = (baseColor.red * 0.7f).coerceIn(0f, 1f),
            green = (baseColor.green * 0.7f).coerceIn(0f, 1f),
            blue = (baseColor.blue * 0.7f).coerceIn(0f, 1f)
        )
        return background to border
    }

    /**
     * DrawScope에서 블록 모양 그리기
     */
    fun DrawScope.drawBlock(
        path: Path,
        fillColor: Color,
        strokeColor: Color,
        strokeWidth: Float = 2.5f
    ) {
        drawPath(path = path, color = fillColor, style = Fill)
        drawPath(path = path, color = strokeColor, style = Stroke(width = strokeWidth))
    }

    /**
     * 드래그 중 블록이 스냅될 위치 표시 (반투명 파선)
     */
    fun DrawScope.drawSnapIndicator(
        x: Float, y: Float,
        width: Float,
        color: Color
    ) {
        val indicatorPath = Path().apply {
            moveTo(x + NOTCH_OFFSET_X, y)
            lineTo(x + NOTCH_OFFSET_X + NOTCH_WIDTH * 0.25f, y + NOTCH_HEIGHT)
            lineTo(x + NOTCH_OFFSET_X + NOTCH_WIDTH * 0.75f, y + NOTCH_HEIGHT)
            lineTo(x + NOTCH_OFFSET_X + NOTCH_WIDTH, y)
            lineTo(x + width, y)
        }
        drawPath(
            path = indicatorPath,
            color = color.copy(alpha = 0.7f),
            style = Stroke(width = 3f)
        )
        // 배경 하이라이트
        drawRect(
            color = color.copy(alpha = 0.15f),
            topLeft = Offset(x, y - 4f),
            size = Size(width, 8f)
        )
    }
}

package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import java.util.Locale

/**
 * 把用户的圈注翻译成模型能直接用的载荷。
 *
 * 两条通道互补：
 * 1) 坐标文本 —— 纯文本模型也能用，模型据此知道「哪一块的哪个像素区域」；
 * 2) 裁剪图 —— 多模态模型更直观，裁出圈选区域连同坐标一起发。
 *
 * 参考 ChatGPT 的做法：把用户圈的位置以坐标文字的形式传给模型，
 * 而不是让模型去猜「用户圈了什么」。
 */
object AnnotationPayload {

    fun render(annotations: List<Annotation>, blocks: List<Block>, density: Float): String {
        if (annotations.isEmpty()) return ""
        val out = StringBuilder()
        out.append("用户在画布上圈了 ").append(annotations.size).append(" 处，请按下面坐标修改：")
        annotations.forEachIndexed { index, a ->
            val block = blocks.firstOrNull { it.id == a.blockId }
            val frame = block?.frame
            out.append("\n")
            out.append("\n标注 ").append(index + 1).append("：")
            out.append("\n- 目标块：").append(a.blockLabel).append("（id=").append(a.blockId).append("）")
            if (frame != null) {
                val left = frame.x + a.rect.left * frame.w
                val top = frame.y + a.rect.top * frame.h
                val right = frame.x + a.rect.right * frame.w
                val bottom = frame.y + a.rect.bottom * frame.h
                out.append("\n- 块在画布的位置（dp）：x=").append(n(frame.x))
                    .append(" y=").append(n(frame.y))
                    .append(" w=").append(n(frame.w))
                    .append(" h=").append(n(frame.h))
                out.append("\n- 圈选区域（块内相对 0..1）：左=").append(n(a.rect.left))
                    .append(" 上=").append(n(a.rect.top))
                    .append(" 右=").append(n(a.rect.right))
                    .append(" 下=").append(n(a.rect.bottom))
                out.append("\n- 圈选区域（画布绝对 dp）：x=").append(n(left))
                    .append(" y=").append(n(top))
                    .append(" 右=").append(n(right))
                    .append(" 下=").append(n(bottom))
                out.append("\n- 圈选区域（像素 px，密度 ").append(n(density)).append("）：x=")
                    .append(n(left * density)).append(" y=").append(n(top * density))
                    .append(" 宽=").append(n((right - left) * density))
                    .append(" 高=").append(n((bottom - top) * density))
            }
            out.append("\n- 用户说明：").append(if (a.note.isBlank()) "（无说明）" else a.note)
        }
        return out.toString()
    }

    /** 一行摘要，用于聊天气泡里的回显。 */
    fun compact(annotation: Annotation, blocks: List<Block>): String {
        val frame = blocks.firstOrNull { it.id == annotation.blockId }?.frame ?: return ""
        val left = frame.x + annotation.rect.left * frame.w
        val top = frame.y + annotation.rect.top * frame.h
        val right = frame.x + annotation.rect.right * frame.w
        val bottom = frame.y + annotation.rect.bottom * frame.h
        return "画布 x=" + n(left) + ", y=" + n(top) +
            "，宽 " + n(right - left) + "，高 " + n(bottom - top) + " dp"
    }

    private fun n(v: Float): String = String.format(Locale.US, "%.1f", v)
}
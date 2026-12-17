package com.gs.aibuilder.core.model

/** 条目状态：已定 / 待定 / 已否决。模型自由命名，代码只管存和渲染。 */
enum class SpecStatus { FIXED, PENDING, REJECTED }

data class SpecItem(
    val id: String,
    val text: String,
    val status: SpecStatus,
    /** 指向白板上的某个块；为空表示这是一条独立的待定条目。 */
    val blockId: String? = null,
    /** 想法地图：父条目的 id（也就是它的块 id）；为空表示这条是根。 */
    val parent: String? = null
)

/** 模型每轮只返回新增和状态变化，由代码合并进存量。 */
data class SpecDelta(
    val blockId: String?,
    val text: String,
    val status: SpecStatus,
    /** 可选：这条从哪一条长出来（父条目的 blockId） */
    val parent: String? = null
)
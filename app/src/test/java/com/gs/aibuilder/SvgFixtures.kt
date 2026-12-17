package com.gs.aibuilder

/** 手写的三份 SVG 线稿：只用手册里的元素/属性（viewBox 0 0 100 100，fill none，stroke-width 1..2，部件旁 text 写名字）。 */
object SvgFixtures {

    /** 摆锤：支点横梁 + 摆杆 + 摆锤 + 摆动弧线。 */
    const val PENDULUM = """<svg viewBox="0 0 100 100"><line x1="22" y1="14" x2="78" y2="14" stroke-width="1.6"/><line x1="50" y1="14" x2="50" y2="60" stroke-width="1.6"/><circle cx="50" cy="70" r="10" stroke-width="1.8"/><path d="M24 46 A 46 46 0 0 0 76 46" stroke-width="1.1"/><text x="44" y="9" font-size="3.2">支点</text><text x="55" y="38" font-size="3.2">摆杆</text><text x="64" y="72" font-size="3.2">摆锤</text></svg>"""

    /** 灯臂：底座 + 两节折臂 + 关节 + 灯头。 */
    const val LAMP_ARM = """<svg viewBox="0 0 100 100"><rect x="14" y="80" width="26" height="9" rx="2.5" stroke-width="1.6"/><polyline points="27,80 27,52 58,28 80,40" stroke-width="1.8"/><circle cx="27" cy="52" r="4" stroke-width="1.4"/><circle cx="58" cy="28" r="4" stroke-width="1.4"/><path d="M80 40 L90 44 L84 54 Z" stroke-width="1.5"/><text x="16" y="97" font-size="3.2">底座</text><text x="60" y="22" font-size="3.2">灯臂</text><text x="34" y="49" font-size="3.2">关节</text><text x="76" y="68" font-size="3.2">灯头</text></svg>"""

    /** 夹爪：机身 + 两指 + 开口。 */
    const val GRIPPER = """<svg viewBox="0 0 100 100"><rect x="36" y="14" width="28" height="16" rx="3" stroke-width="1.6"/><line x1="41" y1="30" x2="29" y2="66" stroke-width="1.8"/><line x1="59" y1="30" x2="71" y2="66" stroke-width="1.8"/><polyline points="29,66 22,75 31,77" stroke-width="1.6"/><polyline points="71,66 78,75 69,77" stroke-width="1.6"/><line x1="45" y1="30" x2="41" y2="52" stroke-width="1.2"/><line x1="55" y1="30" x2="59" y2="52" stroke-width="1.2"/><text x="38" y="11" font-size="3.2">机身</text><text x="8" y="70" font-size="3.2">夹爪</text><text x="46" y="58" font-size="3.2">开口</text></svg>"""
}

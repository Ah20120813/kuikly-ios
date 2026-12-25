package com.example.kuiklylogin.model

import com.example.kuiklylogin.theme.AppColors
import com.tencent.kuikly.core.base.Color

/**
 * 日计划审核状态字典（与服务端字典标签一致）
 * 0 保存 / 1 待车间主任审核 / 2 待段主管科室审批 / 3 待段领导批准
 * 9 通过 / -1 车间主任退回 / -2 段主管科室退回 / -3 段领导退回
 */
object PlanStatus {
    const val SAVED = "0"
    const val WAIT_WORKSHOP_DIRECTOR = "1"
    const val WAIT_SECTION = "2"
    const val WAIT_LEADER = "3"
    const val PASSED = "9"
    const val REJECT_WORKSHOP_DIRECTOR = "-1"
    const val REJECT_SECTION = "-2"
    const val REJECT_LEADER = "-3"

    /** 胶囊配色变体：列表卡片 #FEF4E5，详情/审核页 #FFF4E5（与 Pixso 一致） */
    enum class Variant { CARD, DETAIL }

    private val labels = mapOf(
        SAVED to "保存",
        WAIT_WORKSHOP_DIRECTOR to "待车间主任审核",
        WAIT_SECTION to "待段主管科室审批",
        WAIT_LEADER to "待段领导批准",
        PASSED to "通过",
        REJECT_WORKSHOP_DIRECTOR to "车间主任退回",
        REJECT_SECTION to "段主管科室退回",
        REJECT_LEADER to "段领导退回"
    )

    /** 兼容旧文案，保证示例数据或历史缓存也能正常显示 */
    private val legacyLabels = mapOf(
        "待审核" to WAIT_WORKSHOP_DIRECTOR,
        "已通过" to PASSED,
        "已退回" to REJECT_WORKSHOP_DIRECTOR,
        "待段科室审批通过" to WAIT_SECTION
    )

    /** 把接口 FSTATUS（数字字符串或中文）归一为字典键 */
    fun code(raw: String?): String {
        val v = raw?.trim().orEmpty()
        if (v.isEmpty()) return WAIT_WORKSHOP_DIRECTOR
        if (v in labels) return v
        // 兼容 "1.0" 之类的数值序列化
        val asInt = v.toDoubleOrNull()?.toInt()?.toString()
        if (asInt != null && asInt in labels) return asInt
        return legacyLabels[v] ?: v
    }

    /** 按字典显示审核状态文案 */
    fun label(raw: String?): String = labels[code(raw)] ?: raw.orEmpty().ifBlank { "待车间主任审核" }

    /** 胶囊配色：待审橙、通过绿、退回红、保存灰 */
    fun style(raw: String?, variant: Variant = Variant.CARD): PlanStatusStyle = when (code(raw)) {
        SAVED -> PlanStatusStyle.SAVED
        PASSED -> PlanStatusStyle.PASSED
        REJECT_WORKSHOP_DIRECTOR, REJECT_SECTION, REJECT_LEADER -> PlanStatusStyle.REJECTED
        else -> if (variant == Variant.DETAIL) PlanStatusStyle.PENDING_DETAIL else PlanStatusStyle.PENDING
    }

    /** 待审核 / 待审批 / 待批准（含保存） */
    fun isPending(raw: String?): Boolean = code(raw) !in setOf(PASSED) && !isRejected(raw)

    fun isRejected(raw: String?): Boolean = code(raw) in setOf(
        REJECT_WORKSHOP_DIRECTOR, REJECT_SECTION, REJECT_LEADER
    )

    fun isFinished(raw: String?): Boolean = !isPending(raw)
}

/** 状态胶囊配色（严格对应 Pixso 节点取色） */
enum class PlanStatusStyle(val bg: Color, val text: Color) {
    SAVED(AppColors.TAG_SAVED_BG, AppColors.TAG_SAVED_TEXT),
    PENDING(AppColors.TAG_BG, AppColors.TAG_TEXT),                       // #FEF4E5 / #F5A623
    PENDING_DETAIL(AppColors.TAG_DETAIL_BG, AppColors.TAG_TEXT),         // #FFF4E5 / #F5A623
    PASSED(AppColors.TAG_PASSED_BG, AppColors.TAG_PASSED_TEXT),          // #E8F7F0 / #17B978
    REJECTED(AppColors.TAG_REJECTED_BG, AppColors.TAG_REJECTED_TEXT)     // #FDECEC / #E5484D
}

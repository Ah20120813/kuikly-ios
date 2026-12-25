package com.example.kuiklylogin.model

import com.example.kuiklylogin.network.formatPlanTime

/** 计划列表卡片数据（对应设计稿「待审核卡片」/「日计划卡片」） */
data class PlanItem(
    val title: String,
    val status: String = PlanStatus.WAIT_WORKSHOP_DIRECTOR,
    val district: String,
    val station: String,
    val plan: String,
    val time: String,
    /** 以下为接口元数据，用于详情 / 审核 / 审批链路传参 */
    val id: Long = 0L,
    val processInstanceId: String = "",
    val infoDeptId: String = "",
    val dispatchId: String = "",
    val dayNo: String = "",
    val sourceType: String = "",
    val sourceId: Long = 0L,
    val disGroupIds: List<Long> = emptyList()
) {
    /** 按审核状态字典取胶囊配色 */
    val statusStyle: PlanStatusStyle
        get() = PlanStatus.style(status, PlanStatus.Variant.CARD)

    /** 按审核状态字典显示文案 */
    fun displayStatus(): String = PlanStatus.label(status)

    companion object {
        /** 日计划列表接口行 → 卡片展示数据（保留原始 FSTATUS 字典值） */
        fun fromDayPlan(row: DayPlanRow): PlanItem = PlanItem(
            title = row.workshopName.ifBlank { "日计划" },
            status = row.status.ifBlank { PlanStatus.WAIT_WORKSHOP_DIRECTOR },
            district = row.workareaName,
            station = row.stationNames.joinToString("、"),
            plan = listOf(
                row.workKind.ifBlank { null },
                row.dispatchLevel.ifBlank { null },
                row.dayNo.ifBlank { null }
            ).filterNotNull().joinToString(" · "),
            time = formatPlanTime(row.timeBegin, row.timeEnd),
            id = row.id,
            processInstanceId = row.processInstanceId,
            infoDeptId = row.workareaId,
            dispatchId = row.dispatchId,
            dayNo = row.dayNo,
            sourceType = row.sourceType,
            sourceId = row.sourceId,
            disGroupIds = row.disGroupIds
        )

        /** 设计稿「待审核」Tab 的 6 条示例数据；接口失败时作为兜底展示 */
        fun demoItems(): List<PlanItem> = listOf(
            PlanItem(
                title = "郑州东车间",
                district = "信号一工区",
                station = "郑州东站",
                plan = "维修 · Ⅰ级 · JH20261210001",
                time = "2026-12-10  08:30-12:00"
            ),
            PlanItem(
                title = "洛阳龙门车间",
                district = "通信二工区",
                station = "洛阳龙门站",
                plan = "施工 · Ⅱ级",
                time = "2026-12-10  14:00-17:30"
            ),
            PlanItem(
                title = "商丘车间",
                district = "信号三工区",
                station = "商丘站、商丘东站",
                plan = "天窗 · Ⅲ级 · JH20261210088",
                time = "2026-12-11  22:00-23:30"
            ),
            PlanItem(
                title = "安阳车间",
                district = "信号一工区",
                station = "安阳站",
                plan = "维修 · Ⅰ级 · JH20261210150",
                time = "2026-12-11  08:30-12:00"
            ),
            PlanItem(
                title = "许昌车间",
                district = "信号四工区",
                station = "许昌东站、长葛站",
                plan = "施工 · Ⅱ级",
                time = "2026-12-12  09:00-12:00"
            ),
            PlanItem(
                title = "鹤壁车间",
                district = "通信工区",
                station = "鹤壁东站",
                plan = "天窗 · Ⅲ级 · JH20261210167",
                time = "2026-12-12  22:00-23:30"
            )
        )

        /** 设计稿「日计划」Tab 的 6 条数据（覆盖字典 1/9/-1/3/-2 等状态） */
        fun dailyItems(): List<PlanItem> = listOf(
            demoItems()[0].copy(status = PlanStatus.WAIT_WORKSHOP_DIRECTOR),
            demoItems()[1].copy(status = PlanStatus.PASSED),
            demoItems()[2].copy(status = PlanStatus.REJECT_WORKSHOP_DIRECTOR),
            demoItems()[3].copy(status = PlanStatus.PASSED),
            demoItems()[4].copy(status = PlanStatus.WAIT_LEADER),
            demoItems()[5].copy(status = PlanStatus.REJECT_SECTION)
        )
    }
}

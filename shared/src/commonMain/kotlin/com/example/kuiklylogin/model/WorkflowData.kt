package com.example.kuiklylogin.model

import com.example.kuiklylogin.theme.AppColors
import com.tencent.kuikly.core.base.Color

/** 详情 / 审核 / 选人页面所需的共享示例数据；接入后端后替换为接口返回 */

data class Attachment(val name: String, val size: String)

data class PersonNode(
    val id: String,
    val name: String,
    val title: String = "",
    var selected: Boolean = false
)

data class DeptNode(
    val id: String,
    val name: String,
    val level: Int,
    var expanded: Boolean = false,
    var selected: Boolean = false,
    val children: MutableList<DeptNode> = mutableListOf(),
    val persons: MutableList<PersonNode> = mutableListOf()
)

/** 选人 / 选部门列表的展示行 */
sealed class PickerRow {
    data class Dept(val node: DeptNode) : PickerRow()
    data class Person(val node: PersonNode, val deptId: String) : PickerRow()
}

data class ReviewRecord(
    val dept: String,
    val person: String,
    val action: String,
    val result: String,
    val resultKind: ResultKind,
    val note: String,
    val time: String
)

enum class ResultKind(val bg: Color, val text: Color, val dot: Color) {
    PASS(AppColors.TAG_PASSED_BG, AppColors.TAG_PASSED_TEXT, AppColors.GREEN),
    REJECT(AppColors.TAG_REJECTED_BG, AppColors.TAG_REJECTED_TEXT, AppColors.RED),
    PENDING(AppColors.TAG_APPROVAL_BG, AppColors.TAG_TEXT, AppColors.TAG_TEXT),
    NEUTRAL(AppColors.CONTROL_BG, AppColors.TEXT_SECONDARY, AppColors.TEXT_SECONDARY)
}

object WorkflowData {
    val detailTabs = listOf("基本信息", "计划信息", "分组单01", "分组单02", "分组单03", "分组单04")

    val attachments = listOf(
        Attachment("作业方案.pdf", "2.3 MB"),
        Attachment("现场照片.zip", "5.1 MB"),
        Attachment("安全协议.pdf", "860 KB")
    )

    val basicFields = listOf(
        "单位" to "武汉北上行驼峰信号楼工区",
        "车站/区间" to "武汉北上行编尾场、武汉北、武汉北上行编尾场、武汉东、武汉北折返段",
        "作业日期" to "2026-06-20",
        "计划时间" to "08:00~16:00",
        "日计划类型" to "维修（手动）",
        "作业等级" to "Ⅰ级",
        "天窗负责人" to "高江莉",
        "涉及联锁" to "否",
        "计划号" to "WH12345678",
        "登记站" to "登记站",
        "线路" to "沪蓉线",
        "行别" to "上下行",
        "作业方案编号" to "WH1234567890",
        "备注" to "补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息补充信息"
    )

    val taskFields = listOf(
        "任务编号" to "TASK-260012",
        "任务状态" to "进行中",
        "任务来源" to "日计划",
        "任务类型" to "维修",
        "负责人" to "高江莉",
        "作业班组" to "信号一组",
        "开始时间" to "08:00",
        "结束时间" to "16:00",
        "任务内容" to "对上行驼峰信号设备进行例行检修与隐患排查，确认联锁关系正确，做好安全防护措施后开始作业。"
    )

    /** 审批流程固定 4 节点：提交 → 审核 → 审批 → 批准（与原工程 AuditDialog 默认一致） */
    val flowSteps = listOf("提交", "审核", "审批", "批准")

    val reviewRecords = listOf(
        ReviewRecord(
            "郑州东车间", "张工", "提交", "提交完成", ResultKind.PASS,
            "资料齐全，同意受理，现场勘查记录与作业票信息一致，符合开工条件", "12-05 09:12"
        ),
        ReviewRecord(
            "郑州东车间", "王工", "审核", "审核完成", ResultKind.PASS,
            "现场勘查完成，符合作业条件", "12-06 14:30"
        ),
        ReviewRecord(
            "信号一工区", "刘工", "审批", "审批完成", ResultKind.PASS,
            "同意按计划执行，请落实现场安全防护措施", "12-07 10:15"
        ),
        ReviewRecord(
            "段领导", "赵工", "批准", "批准完成", ResultKind.PASS,
            "同意批准，按天窗计划组织施工", "12-08 16:20"
        )
    )

    /** 审批人选人页面：部门树 + 人员；默认按稿图选中 杨俊霖（安全生产指挥中心）与 杨俊霖（武昌电务车间） */
    fun personTree(): MutableList<DeptNode> = mutableListOf(
        DeptNode("root", "武汉电务段", 0, expanded = true).apply {
            children.addAll(
                listOf(
                    DeptNode("admin", "行政领导", 1, expanded = false),
                    DeptNode("safety", "安全生产指挥中心", 1, expanded = true).apply {
                        persons.addAll(
                            listOf(
                                PersonNode("p-yjl-1", "杨俊霖", "副主任", selected = true),
                                PersonNode("p-ljg-1", "李建国", "主任")
                            )
                        )
                    },
                    DeptNode("lab", "信号试验室", 1, expanded = false),
                    DeptNode("zhz", "综合整治工区", 2, expanded = false),
                    DeptNode("hk", "汉口电务车间", 1, expanded = false),
                    DeptNode("wc", "武昌电务车间", 1, expanded = true).apply {
                        persons.addAll(
                            listOf(
                                PersonNode("p-yjl-2", "杨俊霖", "副主任", selected = true),
                                PersonNode("p-ljg-2", "李建国", "主任")
                            )
                        )
                    }
                )
            )
        }
    )

    /** 审批人选部门页面：扁平部门树；默认选中「安全生产指挥中心」 */
    fun deptTree(): List<DeptNode> = listOf(
        DeptNode("root", "武汉电务段", 0, expanded = true),
        DeptNode("admin", "行政领导", 1),
        DeptNode("safety", "安全生产指挥中心", 1, selected = true),
        DeptNode("lab", "信号试验室", 1, expanded = true),
        DeptNode("zhz", "综合整治工区", 2),
        DeptNode("hk", "汉口电务车间", 1),
        DeptNode("wc", "武昌电务车间", 1)
    )
}

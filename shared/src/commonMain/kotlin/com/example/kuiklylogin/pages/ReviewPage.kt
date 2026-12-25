package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.directives.vfor
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.reactive.collection.ObservableList
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.reactive.handler.observableList
import com.tencent.kuikly.core.views.Input
import com.tencent.kuikly.core.views.List
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.DarkTitleBar
import com.example.kuiklylogin.components.FeedbackBanner
import com.example.kuiklylogin.components.Hairline
import com.example.kuiklylogin.components.StatusPill
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.components.estimateTextWidth
import com.example.kuiklylogin.model.AuditLogEntry
import com.example.kuiklylogin.model.PlanStatus
import com.example.kuiklylogin.model.ResultKind
import com.example.kuiklylogin.model.ReviewRecord
import com.example.kuiklylogin.model.WorkflowData
import com.example.kuiklylogin.network.ApiClient
import com.example.kuiklylogin.network.ApiResult
import com.example.kuiklylogin.network.ApiService
import com.example.kuiklylogin.network.ExamineContext
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes
import kotlin.math.ceil

/**
 * 设计稿节点 12:12「审核」
 * 计划摘要卡片 + 审批意见输入 + 审批流程示意 + 审批记录时间线 + 退回 / 通过
 * 反馈条、提示、审批记录均使用响应式指令，接口回调后界面即时刷新。
 */
@Page(AppRoutes.REVIEW)
internal class ReviewPage : BaseAppPager() {

    private var comment by observable("")
    private var hint by observable("")
    private var requestState by observable("")
    private var feedback by observable("")
    private var feedbackError by observable(false)
    private var records: ObservableList<ReviewRecord> by observableList()
    private var timelineHeight by observable(0f)
    private lateinit var api: ApiService
    private var examine = ExamineContext()

    override fun created() {
        super.created()
        examine = ExamineContext.fromJson(pagerData.params)
        api = ApiService(ApiClient(this))
        setRecords(WorkflowData.reviewRecords)
        if (examine.id > 0L) {
            requestState = "正在请求 /audit/log（ID=${examine.id}）…"
            api.auditLog(
                ywId = examine.id,
                infoDeptId = examine.infoDeptId,
                processInstanceId = examine.processInstanceId,
                status = examine.status
            ) { result, data ->
                if (result is ApiResult.Success && data != null && data.logList.isNotEmpty()) {
                    setRecords(data.logList.map { it.toReviewRecord() })
                    requestState = "审批日志接口已返回（${records.size} 条）"
                    hint = ""
                } else if (result is ApiResult.Failure) {
                    requestState = "审批日志接口请求失败"
                    hint = "审批日志接口未连接：${result.message}（显示示例记录）"
                } else {
                    requestState = "审批日志接口已返回（0 条，显示示例记录）"
                }
            }
        } else {
            requestState = "示例模式：未获取到日计划 ID，未调用 /audit/log"
        }
    }

    private fun setRecords(items: List<ReviewRecord>) {
        records.clear()
        records.addAll(items)
        timelineHeight = computeTimelineHeight(items)
    }

    /**
     * 提交审批（通过 Y / 退回 N 走同一条链路）：
     * 1) POST /audit/deptUsers 获取下一步审批人/部门
     * 2) 有下一步 → 进选人(CP)或选部门(CD)，确定后带 OBJ_LIST 调 /dayplan/examine
     * 3) 无下一步或 deptUsers 不可用 → 直接调 /dayplan/examine
     * 每一步都给出可见反馈，避免点击后「没反应」。
     */
    private fun submit(opinionType: String) {
        val actionName = if (opinionType == "Y") "通过" else "退回"
        feedbackError = false
        if (comment.isBlank()) {
            feedbackError = true
            feedback = "请填写审批意见后再提交「$actionName」"
            return
        }
        if (examine.id <= 0L) {
            feedback = "示例模式：已点击「$actionName」（示例数据无 ID，未调用 /dayplan/examine；请从接口列表进入审核）"
            return
        }
        feedback = "正在提交「$actionName」，请求 /audit/deptUsers…"
        api.auditDeptUsers(examine.id, opinionType, comment, examine) { result, users ->
            if (result is ApiResult.Success && users != null && users.hasNextStep) {
                feedback = "已获取下一步审批人，请选择后完成提交"
                val params = examine.toJson().apply {
                    put("OPINION_TYPE", opinionType)
                    put("OPINION", comment)
                    put("CHOOSE_TYPE", users.chooseType)
                }
                val route = if (users.chooseType == "CD") {
                    AppRoutes.DEPARTMENT_PICKER
                } else {
                    AppRoutes.APPROVER_PICKER
                }
                acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage(route, params)
            } else {
                feedback = "正在请求 /dayplan/examine（$actionName，ID=${examine.id}）…"
                api.dayPlanExamine(examine.id, opinionType, comment, examine) { r, _ ->
                    if (r is ApiResult.Success) {
                        feedbackError = false
                        feedback = "「$actionName」审批提交成功（/dayplan/examine）"
                        hint = ""
                        acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
                    } else if (r is ApiResult.Failure) {
                        feedbackError = true
                        feedback = "审批提交失败：${r.message}"
                        hint = feedback
                    }
                }
            }
        }
    }

    override fun body(): ViewBuilder {
        val ctx = this
        return {
            attr {
                width(pagerData.pageViewWidth)
                backgroundColor(AppColors.PAGE_BG)
                flexDirectionColumn()
            }

            SystemStatusBarSpacer(AppColors.PAGE_BG)

            DarkTitleBar(
                title = { ctx.examine.btName.ifBlank { "审核" } },
                backIcon = AppIcons.BACK_DARK_REVIEW,
                titleSize = 16f
            ) {
                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
            }
            Hairline(0f)

            List {
                attr {
                    flex(1f)
                    backgroundColor(AppColors.PAGE_BG)
                }

                // 计划摘要卡片（328x100 @16,12）
                View {
                    attr {
                        absolutePosition(left = 16f, top = 12f, right = 16f)
                        height(100f)
                        backgroundColor(AppColors.WHITE)
                        border(
                            Border(
                                1f / pagerData.density,
                                color = AppColors.CARD_BORDER,
                                lineStyle = BorderStyle.SOLID
                            )
                        )
                        borderRadius(12f)
                    }
                    Text {
                        attr {
                            text(ctx.examine.dayNo.ifBlank { "郑州东车间" })
                            fontSize(16f)
                            color(AppColors.TEXT_DARK)
                            absolutePosition(left = 12f, top = 12f, right = 110f)
                            lines(1)
                            textOverFlowTail()
                        }
                    }
                    StatusPill(
                        PlanStatus.label(ctx.examine.status),
                        PlanStatus.style(ctx.examine.status, PlanStatus.Variant.DETAIL),
                        264f, 12f
                    )
                    Text {
                        attr {
                            text("维修 · Ⅰ级 · JH2026-0012")
                            fontSize(12f)
                            color(AppColors.TEXT_SECONDARY)
                            absolutePosition(left = 12f, top = 40f, right = 12f)
                            lines(1)
                            textOverFlowTail()
                        }
                    }
                    Text {
                        attr {
                            text("2026-12-10  08:30-12:00")
                            fontSize(12f)
                            color(AppColors.TEXT_SECONDARY)
                            absolutePosition(left = 12f, top = 66f, right = 12f)
                            lines(1)
                            textOverFlowTail()
                        }
                    }
                }

                sectionLabel("审批意见", 124f)

                View {
                    attr {
                        absolutePosition(left = 16f, top = 150f, right = 16f)
                        height(64f)
                        backgroundColor(AppColors.WHITE)
                        border(
                            Border(
                                1f / pagerData.density,
                                color = AppColors.CARD_BORDER,
                                lineStyle = BorderStyle.SOLID
                            )
                        )
                        borderRadius(8f)
                    }
                    Input {
                        attr {
                            absolutePosition(left = 12f, top = 12f, right = 12f)
                            height(40f)
                            fontSize(13f)
                            color(AppColors.TEXT_DARK)
                            placeholder("请输入审批意见")
                            placeholderColor(AppColors.TEXT_MUTED)
                        }
                        event {
                            textDidChange { ctx.comment = it.text }
                        }
                    }
                }

                // 审批反馈条：成功/失败立即显示，不再是灰色小字
                FeedbackBanner({ ctx.feedback }, { ctx.feedbackError }, 212f)

                vif({ ctx.hint.isNotEmpty() && ctx.feedback.isBlank() }) {
                    Text {
                        attr {
                            text(ctx.hint)
                            fontSize(11f)
                            color(AppColors.TEXT_MUTED)
                            absolutePosition(left = 16f, top = 212f, right = 16f)
                            lines(2)
                            textOverFlowTail()
                        }
                    }
                }
                vif({ ctx.requestState.isNotEmpty() && ctx.feedback.isBlank() && ctx.hint.isBlank() }) {
                    Text {
                        attr {
                            text(ctx.requestState)
                            fontSize(10f)
                            color(AppColors.ACCENT_BLUE)
                            absolutePosition(left = 16f, top = 234f, right = 16f)
                            lines(1)
                            textOverFlowTail()
                        }
                    }
                }

                sectionLabel("审批记录", 268f)

                // 审批流程示意：固定 4 节点（提交-审核-审批-批准），均分宽度
                View {
                    attr {
                        absolutePosition(left = 16f, top = 290f, right = 16f)
                        height(44f)
                        flexDirectionRow()
                        alignItemsCenter()
                    }
                    for (i in WorkflowData.flowSteps.indices) {
                        val passed = i < 2
                        val current = i == 2
                        View {
                            attr {
                                flex(1f)
                                flexDirectionColumn()
                                alignItemsCenter()
                            }
                            View {
                                attr {
                                    width(24f)
                                    height(24f)
                                    borderRadius(12f)
                                    backgroundColor(if (passed) AppColors.GREEN else AppColors.WHITE)
                                    if (!passed) {
                                        border(
                                            Border(
                                                1.5f / pagerData.density,
                                                color = if (current) AppColors.ACCENT_BLUE else AppColors.LIGHT_BORDER,
                                                lineStyle = BorderStyle.SOLID
                                            )
                                        )
                                    }
                                    allCenter()
                                }
                                Text {
                                    attr {
                                        text(if (passed) "✓" else "${i + 1}")
                                        fontSize(if (passed) 12f else 11f)
                                        color(if (passed) AppColors.WHITE else if (current) AppColors.ACCENT_BLUE else AppColors.TEXT_MUTED)
                                        textAlignCenter()
                                    }
                                }
                            }
                            Text {
                                attr {
                                    text(WorkflowData.flowSteps[i])
                                    fontSize(11f)
                                    color(
                                        if (passed) AppColors.GREEN
                                        else if (current) AppColors.ACCENT_BLUE
                                        else AppColors.TEXT_MUTED
                                    )
                                    marginTop(4f)
                                    textAlignCenter()
                                }
                            }
                        }
                    }
                }

                // 审批记录时间线：流式排列 + 按内容动态行高，避免文字/胶囊重叠
                View {
                    attr {
                        absolutePosition(left = 16f, top = 340f, right = 16f)
                        height(ctx.timelineHeight)
                        flexDirectionColumn()
                    }
                    View {
                        attr {
                            absolutePosition(left = 5f, top = 8f)
                            size(1f, maxOf(0f, ctx.timelineHeight - 16f))
                            backgroundColor(AppColors.DIVIDER)
                        }
                    }
                    vfor({ ctx.records }) { item ->
                        timelineItem(item as ReviewRecord, timelineItemHeight(item as ReviewRecord))
                    }
                }

                View { attr { height(24f) } }
            }

            // 底部操作栏
            Hairline(0f)
            View {
                attr {
                    width(pagerData.pageViewWidth)
                    height(71f)
                    backgroundColor(AppColors.WHITE)
                }
                View {
                    attr {
                        absolutePosition(left = 16f, top = 16f, right = 16f)
                        flexDirectionRow()
                    }
                    View {
                        attr {
                            flex(1f)
                            height(40f)
                            marginRight(12f)
                            borderRadius(8f)
                            backgroundColor(AppColors.RED)
                            allCenter()
                        }
                        event { click { ctx.submit("N") } }
                        Text {
                            attr {
                                text("退回")
                                fontSize(16f)
                                color(AppColors.WHITE)
                                textAlignCenter()
                            }
                        }
                    }
                    View {
                        attr {
                            flex(1f)
                            height(40f)
                            borderRadius(8f)
                            backgroundColor(AppColors.ACCENT_BLUE)
                            allCenter()
                        }
                        event { click { ctx.submit("Y") } }
                        Text {
                            attr {
                                text("通过")
                                fontSize(16f)
                                color(AppColors.WHITE)
                                textAlignCenter()
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ViewContainer<*, *>.sectionLabel(text: String, top: Float) {
    Text {
        attr {
            text(text)
            fontSize(14f)
            color(AppColors.TEXT_DARK)
            absolutePosition(left = 16f, top = top)
        }
    }
}

/** 按备注长度估算单条审批记录高度（最多 4 行） */
private fun timelineNoteLines(note: String): Int {
    if (note.isBlank()) return 1
    val width = estimateTextWidth(note, 11f, padding = 0f)
    return minOf(4, maxOf(1, ceil(width / 288f).toInt()))
}

private fun timelineItemHeight(record: ReviewRecord): Float = 56f + timelineNoteLines(record.note) * 16f

private fun computeTimelineHeight(items: List<ReviewRecord>): Float =
    items.sumOf { timelineItemHeight(it).toDouble() }.toFloat() + 12f

/** 时间线单条记录（相对高度自适应，行内元素互不重叠） */
private fun ViewContainer<*, *>.timelineItem(record: ReviewRecord, height: Float) {
    View {
        attr {
            height(height)
            flexDirectionColumn()
        }
        // 时间线圆点
        View {
            attr {
                absolutePosition(left = 5f, top = 8f)
                size(10f, 10f)
                borderRadius(5f)
                backgroundColor(record.resultKind.dot)
            }
        }
        // 部门 · 姓名（左）与时间（右）分开限宽，长部门名也不会压到时间
        Text {
            attr {
                text("${record.dept} · ${record.person}")
                fontSize(12f)
                color(AppColors.TEXT_BODY)
                absolutePosition(left = 24f, top = 0f, right = 92f)
                lines(1)
                textOverFlowTail()
            }
        }
        Text {
            attr {
                text(record.time)
                fontSize(10f)
                color(AppColors.TEXT_MUTED)
                absolutePosition(right = 0f, top = 2f)
                size(88f, 16f)
                textAlignRight()
                lines(1)
                textOverFlowTail()
            }
        }
        // 操作胶囊 → 结果胶囊：按文案自动拉长
        View {
            attr {
                absolutePosition(left = 24f, top = 22f, right = 0f)
                flexDirectionRow()
                alignItemsCenter()
            }
            val actionWidth = minOf(76f, estimateTextWidth(record.action, 11f, padding = 8f))
            pill(label = record.action, width = actionWidth, kind = null)
            Text {
                attr {
                    text("→")
                    fontSize(11f)
                    color(AppColors.ARROW_MUTED)
                    marginLeft(6f)
                    marginRight(6f)
                }
            }
            val resultWidth = minOf(180f, estimateTextWidth(record.result, 11f, padding = 8f))
            pill(label = record.result, width = resultWidth, kind = record.resultKind)
        }
        // 审批备注（最多 4 行，超出省略）
        Text {
            attr {
                text(record.note)
                absolutePosition(left = 24f, top = 46f, right = 0f)
                fontSize(11f)
                color(AppColors.TEXT_SECONDARY)
                textAlignLeft()
                lines(4)
                textOverFlowTail()
            }
        }
    }
}

/** /audit/log 的日志行 → 时间线展示记录 */
private fun AuditLogEntry.toReviewRecord(): ReviewRecord {
    val kind = when {
        action.contains("退回") || actionInfo.contains("退回") -> ResultKind.REJECT
        action.contains("待") || actionInfo.contains("待") -> ResultKind.PENDING
        action.contains("撤销") || action.contains("取消") -> ResultKind.NEUTRAL
        else -> ResultKind.PASS
    }
    val shortTime = time.replace('T', ' ').take(16).drop(5)
    return ReviewRecord(
        dept = deptName.ifBlank { "审批" },
        person = userName.ifBlank { "-" },
        action = action.ifBlank { "办理" },
        result = actionInfo.ifBlank { action },
        resultKind = kind,
        note = remark.ifBlank { actionInfo },
        time = shortTime
    )
}

/** 自适应宽度的小胶囊 */
private fun ViewContainer<*, *>.pill(label: String, width: Float, kind: ResultKind?) {
    View {
        attr {
            size(width, 18f)
            borderRadius(9f)
            backgroundColor(kind?.bg ?: AppColors.CONTROL_BG)
            allCenter()
        }
        Text {
            attr {
                text(label)
                size(width - 6f, 18f)
                fontSize(11f)
                color(kind?.text ?: AppColors.TEXT_SECONDARY)
                textAlignCenter()
                lines(1)
                textOverFlowTail()
            }
        }
    }
}

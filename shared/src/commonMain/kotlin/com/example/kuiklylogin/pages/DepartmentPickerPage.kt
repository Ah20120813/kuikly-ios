package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.directives.vfor
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.pager.Pager
import com.tencent.kuikly.core.reactive.collection.ObservableList
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.reactive.handler.observableList
import com.tencent.kuikly.core.views.List
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.ActionButton
import com.example.kuiklylogin.components.CheckCircle
import com.example.kuiklylogin.components.DarkTitleBar
import com.example.kuiklylogin.components.FeedbackBanner
import com.example.kuiklylogin.components.Hairline
import com.example.kuiklylogin.components.PickerSearchBox
import com.example.kuiklylogin.components.SelectionHint
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.AuditDept
import com.example.kuiklylogin.model.DeptNode
import com.example.kuiklylogin.model.ExamineObj
import com.example.kuiklylogin.model.WorkflowData
import com.example.kuiklylogin.network.ApiClient
import com.example.kuiklylogin.network.ApiResult
import com.example.kuiklylogin.network.ApiService
import com.example.kuiklylogin.network.ExamineContext
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 设计稿节点 54:230「审批人选部门」
 * 搜索部门 + 已选/需选提示 + 部门树（单选）+ 确定
 */
@Page(AppRoutes.DEPARTMENT_PICKER)
internal class DepartmentPickerPage : BaseAppPager() {

    private var keyword by observable("")
    private var hint by observable("")
    private var feedback by observable("")
    private var feedbackError by observable(false)
    private var depts: ObservableList<DeptNode> by observableList()
    private var allDepts = WorkflowData.deptTree()
    private lateinit var api: ApiService
    private var examine = ExamineContext()
    private var opinionType = "Y"
    private var opinion = ""

    override fun created() {
        super.created()
        val params = pagerData.params
        examine = ExamineContext.fromJson(params)
        opinionType = params.optString("OPINION_TYPE", "Y").ifBlank { "Y" }
        opinion = params.optString("OPINION", "")
        api = ApiService(ApiClient(this))
        if (examine.id > 0L) {
            api.auditDeptUsers(examine.id, opinionType, opinion, examine) { result, users ->
                if (result is ApiResult.Success && users != null && users.deptList.isNotEmpty()) {
                    allDepts = buildTreeFromDepts(users.deptList)
                    hint = ""
                    refreshDepts()
                } else if (result is ApiResult.Failure) {
                    hint = "审批部门接口未连接：${result.message}（显示示例数据）"
                }
            }
        }
        refreshDepts()
    }

    /** /audit/deptUsers 的 DEPT_LIST → 扁平部门树（按 PARENT_ID 计算层级） */
    private fun buildTreeFromDepts(list: List<AuditDept>): List<DeptNode> {
        val levelById = mutableMapOf<String, Int>()
        val result = list.map { d ->
            val parentLevel = levelById[d.parentId] ?: -1
            val level = parentLevel + 1
            levelById[d.id] = level
            DeptNode(d.id, d.name, level, expanded = level <= 1)
        }
        return result
    }

    /** 确定：把选中部门作为 OBJ_LIST 提交 /dayplan/examine */
    private fun confirmSelection() {
        val objs = allDepts.filter { it.selected }.map { ExamineObj(it.id, it.name) }
        if (examine.id <= 0L) {
            feedbackError = false
            feedback = "示例模式：已选择 ${objs.size} 个部门并提交（未连接后端）"
            return
        }
        feedbackError = false
        feedback = "正在提交审批…"
        api.dayPlanExamine(
            id = examine.id,
            opinionType = opinionType,
            opinion = opinion,
            ctx = examine.copy(objList = objs)
        ) { result, _ ->
            if (result is ApiResult.Success) {
                acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
            } else if (result is ApiResult.Failure) {
                feedbackError = true
                feedback = "审批提交失败：${result.message}"
                hint = feedback
            }
        }
    }

    private fun selectedCount(): Int = allDepts.count { it.selected }

    private fun refreshDepts() {
        depts.clear()
        val kw = keyword.trim()
        for (dept in allDepts) {
            if (kw.isEmpty() || dept.name.contains(kw)) {
                depts.add(dept)
            }
        }
    }

    private fun selectDept(dept: DeptNode) {
        for (item in allDepts) {
            item.selected = (item.id == dept.id)
        }
        refreshDepts()
    }

    override fun body(): ViewBuilder {
        val ctx = this
        return {
            attr {
                backgroundColor(AppColors.PAGE_BG)
                flexDirectionColumn()
            }

            SystemStatusBarSpacer(AppColors.PAGE_BG)

            DarkTitleBar(
                title = { "选择部门" },
                backIcon = AppIcons.BACK_DARK_DEPT,
                titleSize = 16f
            ) {
                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
            }
            Hairline(0f)

            PickerSearchBox("搜索部门") {
                ctx.keyword = it
                ctx.refreshDepts()
            }

            SelectionHint({ ctx.selectedCount() }, 1, "个")

            FeedbackBanner({ ctx.feedback }, { ctx.feedbackError }, 4f)
            vif({ ctx.hint.isNotEmpty() && ctx.feedback.isBlank() }) {
                Text {
                    attr {
                        text(ctx.hint)
                        fontSize(11f)
                        color(AppColors.TEXT_MUTED)
                        marginLeft(16f)
                        marginRight(16f)
                        marginTop(4f)
                    }
                }
            }

            // 部门树列表：占满提示与底部确定栏之间的剩余空间
            List {
                attr {
                    flex(1f)
                    backgroundColor(AppColors.WHITE)
                }

                vfor({ ctx.depts }) { item ->
                    val dept = item as DeptNode
                    View {
                        attr {
                            width(getPager().pageData.pageViewWidth)
                            height(42f)
                        }
                        event { click { ctx.selectDept(dept) } }
                        Text {
                            attr {
                                text(if (dept.expanded) "⌃" else "⌄")
                                fontSize(13f)
                                color(AppColors.TEXT_MUTED)
                                absolutePosition(left = 16f + dept.level * 16f, top = 8f)
                            }
                        }
                        Text {
                            attr {
                                text(dept.name)
                                fontSize(if (dept.level == 0) 14f else 13f)
                                color(if (dept.level == 0) AppColors.TEXT_DARK else AppColors.TEXT_SECONDARY)
                                absolutePosition(left = 32f + dept.level * 16f, top = 8f)
                            }
                        }
                        CheckCircle(dept.selected, getPager().pageData.pageViewWidth - 40f, 12f) {
                            ctx.selectDept(dept)
                        }
                    }
                }
            }

            // 底部确定栏
            View {
                attr {
                    width(pagerData.pageViewWidth)
                    height(71f)
                    backgroundColor(AppColors.WHITE)
                }
                Hairline(0f)
                ActionButton("确定", 16f, 16f, 328f) {
                    ctx.confirmSelection()
                }
            }
        }
    }
}

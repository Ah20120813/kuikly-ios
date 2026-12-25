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
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.List
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.ActionButton
import com.example.kuiklylogin.model.AuditUser
import com.example.kuiklylogin.model.ExamineObj
import com.example.kuiklylogin.components.CheckCircle
import com.example.kuiklylogin.components.DarkTitleBar
import com.example.kuiklylogin.components.FeedbackBanner
import com.example.kuiklylogin.components.Hairline
import com.example.kuiklylogin.components.PickerSearchBox
import com.example.kuiklylogin.components.SelectionHint
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.DeptNode
import com.example.kuiklylogin.model.PersonNode
import com.example.kuiklylogin.model.PickerRow
import com.example.kuiklylogin.model.WorkflowData
import com.example.kuiklylogin.network.ApiClient
import com.example.kuiklylogin.network.ApiResult
import com.example.kuiklylogin.network.ApiService
import com.example.kuiklylogin.network.ExamineContext
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 设计稿节点 12:77「审批人选人」
 * 搜索姓名 + 已选/需选提示 + 可展开收起的部门人员树 + 确定
 */
@Page(AppRoutes.APPROVER_PICKER)
internal class ApproverPickerPage : BaseAppPager() {

    private var keyword by observable("")
    private var hint by observable("")
    private var feedback by observable("")
    private var feedbackError by observable(false)
    private var rows: ObservableList<PickerRow> by observableList()
    private var tree = WorkflowData.personTree()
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
                if (result is ApiResult.Success && users != null && users.userList.isNotEmpty()) {
                    tree = buildTreeFromUsers(users.userList)
                    hint = ""
                    refreshRows()
                } else if (result is ApiResult.Failure) {
                    hint = "审批人接口未连接：${result.message}（显示示例数据）"
                }
            }
        }
        refreshRows()
    }

    /** /audit/deptUsers 的 USER_LIST → 按部门分组的人员树 */
    private fun buildTreeFromUsers(users: List<AuditUser>): MutableList<DeptNode> {
        val root = DeptNode("root", "审批人员", 0, expanded = true)
        val groups = LinkedHashMap<String, MutableList<PersonNode>>()
        for (u in users) {
            val deptName = u.deptName.ifBlank { "默认部门" }
            groups.getOrPut(deptName) { mutableListOf() }.add(
                PersonNode(
                    id = u.id,
                    name = u.nickname.ifBlank { "用户 ${u.id}" },
                    title = u.postNames
                )
            )
        }
        for ((name, persons) in groups) {
            root.children.add(
                DeptNode("dept-$name", name, 1, expanded = true, persons = persons)
            )
        }
        return mutableListOf(root)
    }

    /** 确定：把勾选人员作为 OBJ_LIST 提交 /dayplan/examine */
    private fun confirmSelection() {
        val objs = allPersons().filter { it.selected }.map { ExamineObj(it.id, it.name) }
        if (examine.id <= 0L) {
            feedbackError = false
            feedback = "示例模式：已选择 ${objs.size} 位审批人并提交（未连接后端）"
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

    private fun allPersons(): List<PersonNode> =
        tree.flatMap { dept -> dept.children.flatMap { it.persons } }

    private fun selectedCount(): Int = allPersons().count { it.selected }

    private fun refreshRows() {
        rows.clear()
        val kw = keyword.trim()
        for (root in tree) {
            for (dept in root.children) {
                if (kw.isNotEmpty() && dept.persons.none { it.name.contains(kw) }) continue
                rows.add(PickerRow.Dept(dept))
                if (dept.expanded) {
                    for (person in dept.persons) {
                        if (kw.isEmpty() || person.name.contains(kw)) {
                            rows.add(PickerRow.Person(person, dept.id))
                        }
                    }
                }
            }
        }
    }

    private fun toggleDept(dept: DeptNode) {
        dept.expanded = !dept.expanded
        refreshRows()
    }

    private fun togglePerson(person: PersonNode) {
        person.selected = !person.selected
        refreshRows()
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
                title = { "选择审批人" },
                backIcon = AppIcons.BACK_DARK_PICKER,
                titleSize = 16f
            ) {
                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
            }
            Hairline(0f)

            PickerSearchBox("搜索姓名") {
                ctx.keyword = it
                ctx.refreshRows()
            }

            SelectionHint({ ctx.selectedCount() }, 3, "人")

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

                vfor({ ctx.rows }) { item ->
                    when (val row = item as PickerRow) {
                        is PickerRow.Dept -> {
                            val dept = row.node
                            View {
                                attr {
                                    width(getPager().pageData.pageViewWidth)
                                    height(42f)
                                }
                                event { click { ctx.toggleDept(dept) } }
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
                                Image {
                                    attr {
                                        src(if (dept.expanded) AppIcons.CHEVRON_UP else AppIcons.CHEVRON_DOWN)
                                        size(24f, 24f)
                                        absolutePosition(right = 16f, top = 4f)
                                        resizeContain()
                                    }
                                }
                            }
                        }
                        is PickerRow.Person -> {
                            val person = row.node
                            View {
                                attr {
                                    width(getPager().pageData.pageViewWidth)
                                    height(42f)
                                }
                                event { click { ctx.togglePerson(person) } }
                                Text {
                                    attr {
                                        text(person.name)
                                        fontSize(13f)
                                        color(AppColors.TEXT_DARK)
                                        absolutePosition(left = 48f, top = 10f)
                                    }
                                }
                                Text {
                                    attr {
                                        text(person.title)
                                        fontSize(11f)
                                        color(AppColors.TEXT_MUTED)
                                        absolutePosition(left = 136f, top = 11f)
                                    }
                                }
                                CheckCircle(person.selected, getPager().pageData.pageViewWidth - 40f, 12f) {
                                    ctx.togglePerson(person)
                                }
                            }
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

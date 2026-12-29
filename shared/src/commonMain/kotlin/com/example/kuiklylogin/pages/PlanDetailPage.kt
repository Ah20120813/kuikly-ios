package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.base.event.PanGestureParams
import com.tencent.kuikly.core.directives.velse
import com.tencent.kuikly.core.directives.velseif
import com.tencent.kuikly.core.directives.vfor
import com.tencent.kuikly.core.directives.vforIndex
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.reactive.collection.ObservableList
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.reactive.handler.observableList
import com.tencent.kuikly.core.views.List
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.DarkTitleBar
import com.example.kuiklylogin.components.Hairline
import com.example.kuiklylogin.components.InlineStatusPill
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.BasicInfoField
import com.example.kuiklylogin.model.BasicInfoConfig
import com.example.kuiklylogin.model.CustomConfigItem
import com.example.kuiklylogin.model.DayPlanMainInfo
import com.example.kuiklylogin.model.GroupWorkOrderInfo
import com.example.kuiklylogin.model.PlanStatus
import com.example.kuiklylogin.model.SkyPlanInfo
import com.example.kuiklylogin.model.UserPermissions
import com.example.kuiklylogin.model.WorkflowData
import com.example.kuiklylogin.network.ApiClient
import com.example.kuiklylogin.network.ApiResult
import com.example.kuiklylogin.network.ApiService
import com.example.kuiklylogin.network.ExamineContext
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes
import kotlin.math.abs

/** 动态基本信息的一行：整行字段只有 left，半行字段可并排 left + right */
private data class FieldRow(val left: BasicInfoField?, val right: BasicInfoField? = null)

/**
 * 日计划详情页：与原工程逻辑对齐
 * - /custom/config 拉取字段配置（fsort / fname / ffield / fwidth / fhidden / fstatus）
 * - /dayplan/getMainInfo 拉取原始字段 Map，按配置动态渲染基本信息（无写死假数据）
 * - 计划信息 / 分组单按真实 ID 懒加载，Tab 根据 planNo 与 FDIS_GROUP_IDS 动态生成
 * - 内容区全部使用流式布局（flexDirectionColumn/Row + 换行），彻底消除页面堆叠
 * - 支持点击 Tab 与内容区左右滑动切换
 */
@Page(AppRoutes.PLAN_DETAIL)
internal class PlanDetailPage : BaseAppPager() {

    private var selectedTab by observable(0)
    private var tabTitles: ObservableList<String> by observableList()
    private var info by observable(DayPlanMainInfo())
    private var fieldValues by observable<Map<String, String>>(emptyMap())
    private var basicRows: ObservableList<FieldRow> by observableList()
    private var configs: List<CustomConfigItem> = emptyList()
    private var skyInfo by observable(SkyPlanInfo())
    private var groupInfo by observable(GroupWorkOrderInfo())
    private var requestState by observable("")
    private var hint by observable("")
    private lateinit var api: ApiService
    private var examine: ExamineContext = ExamineContext()
    private var tabsFromApi = false
    private val loadedTabs = mutableSetOf<Int>()

    private var panStartX = 0f
    private var panStartY = 0f
    private var panConsumed = false

    override fun created() {
        super.created()
        val params = pagerData.params
        examine = ExamineContext.fromJson(params)
        resetTabs()
        val title = params.optString(AppRoutes.PARAM_TITLE, "")
        val index = tabTitles.indexOf(title)
        if (index >= 0) selectedTab = index

        api = ApiService(ApiClient(this))
        if (examine.id > 0L) {
            requestState = "正在请求 /dayplan/getMainInfo（ID=${examine.id}）…"
            api.customConfig { cfgResult, cfgList ->
                if (cfgResult is ApiResult.Success && !cfgList.isNullOrEmpty()) {
                    configs = cfgList
                }
                rebuildBasicRows()
            }
            api.dayPlanGetMainInfoFields(examine.id) { result, fields ->
                if (result is ApiResult.Success && fields != null && fields.isNotEmpty()) {
                    fieldValues = fields
                    requestState = if (result.fromCache) {
                        "本地缓存（正在同步 /dayplan/getMainInfo，${fields.size} 个字段）"
                    } else {
                        "详情接口已返回（/dayplan/getMainInfo，${fields.size} 个字段）"
                    }
                    hint = ""
                    rebuildBasicRows()
                    syncTabsFromApi()
                    loadTabContent(selectedTab)
                } else if (result is ApiResult.Failure) {
                    requestState = "详情接口请求失败"
                    hint = "${result.message}（请到「我的 → 服务器设置」配置 IP 与端口）"
                } else {
                    requestState = "详情接口未返回有效字段"
                }
            }
            api.dayPlanGetMainInfo(examine.id) { result, data ->
                if (result is ApiResult.Success && data != null) {
                    info = data
                    if (data.id > 0L) {
                        examine = examine.copy(
                            dayNo = examine.dayNo.ifBlank { data.dayNo },
                            infoDeptId = examine.infoDeptId.ifBlank { data.workareaName }
                        )
                    }
                    syncTabsFromApi()
                }
            }
        } else {
            requestState = "未获取到日计划 ID，无法调用 /dayplan/getMainInfo"
            hint = "请从 /dayplan/list 返回的日计划进入详情，或检查服务器连接"
        }
    }

    private fun resetTabs() {
        tabsFromApi = false
        tabTitles.clear()
        tabTitles.addAll(WorkflowData.detailTabs)
    }

    /** 与原工程 PlanDayDetailActivity 对齐：有 planNo 才显示计划信息，按分组单 ID 动态生成分组单 Tab */
    private fun syncTabsFromApi() {
        if (tabsFromApi) return
        val groupIds = examine.disGroupIds
        val hasPlanNo = examine.dayNo.isNotBlank() || info.dayNo.isNotBlank()
        if (groupIds.isEmpty() && !hasPlanNo) return
        tabsFromApi = true
        val titles = mutableListOf("基本信息")
        if (hasPlanNo) titles.add("计划信息")
        groupIds.forEachIndexed { idx, _ ->
            titles.add("分组单${(idx + 1).toString().padStart(2, '0')}")
        }
        val currentTitle = tabTitles.getOrNull(selectedTab)
        tabTitles.clear()
        tabTitles.addAll(titles)
        val next = titles.indexOf(currentTitle)
        selectedTab = if (next >= 0) next else 0
        loadTabContent(selectedTab)
    }

    /** 按 /custom/config 的 fsort / fwidth 将字段排成流式行 */
    private fun rebuildBasicRows() {
        val fields = BasicInfoConfig.buildFields(configs, fieldValues)
        val rows = mutableListOf<FieldRow>()
        var pendingHalf: BasicInfoField? = null
        for (f in fields) {
            if (f.fullWidth) {
                if (pendingHalf != null) {
                    rows.add(FieldRow(pendingHalf, null))
                    pendingHalf = null
                }
                rows.add(FieldRow(f, null))
            } else if (pendingHalf == null) {
                pendingHalf = f
            } else {
                rows.add(FieldRow(pendingHalf, f))
                pendingHalf = null
            }
        }
        if (pendingHalf != null) rows.add(FieldRow(pendingHalf, null))
        basicRows.clear()
        basicRows.addAll(rows)
    }

    /** 计划信息 / 分组单 Tab 数据按需懒加载（缓存命中后仍允许网络结果再次刷新） */
    private fun loadTabContent(index: Int) {
        if (examine.id <= 0L || index == 0 || index in loadedTabs) return
        val title = tabTitles.getOrNull(index) ?: return
        when {
            title == "计划信息" -> {
                val id = if (examine.sourceId > 0L) examine.sourceId else examine.id
                val callback: (ApiResult, SkyPlanInfo?) -> Unit = { result, data ->
                    if (result is ApiResult.Success && data != null) {
                        skyInfo = data
                        if (!result.fromCache) loadedTabs.add(index)
                    }
                }
                if (examine.sourceType.contains("施工")) {
                    api.sgPlanGetInfo(id, callback)
                } else {
                    api.wxPlanGetInfo(id, callback)
                }
            }
            title.startsWith("分组单") -> {
                val groupIndex = title.removePrefix("分组单").toIntOrNull()?.let { it - 1 } ?: -1
                val groupId = examine.disGroupIds.getOrNull(groupIndex)
                if (groupId != null && groupId > 0L) {
                    api.workOrderGetGroupInfo(groupId) { result, data ->
                        if (result is ApiResult.Success && data != null) {
                            groupInfo = data
                            if (!result.fromCache) loadedTabs.add(index)
                        }
                    }
                }
            }
        }
    }

    private fun selectTab(index: Int) {
        val next = index.coerceIn(0, tabTitles.size - 1)
        if (next == selectedTab) return
        selectedTab = next
        loadTabContent(next)
    }

    /** 内容区左右滑动手势：向左滑下一个 Tab，向右滑上一个 Tab */
    private fun handlePan(p: PanGestureParams) {
        if (p.isStart) {
            panStartX = p.pageX
            panStartY = p.pageY
            panConsumed = false
        } else if (p.isEnd && !panConsumed) {
            val dx = p.pageX - panStartX
            val dy = p.pageY - panStartY
            if (abs(dx) > 45f && abs(dx) > abs(dy) * 1.2f) {
                panConsumed = true
                selectTab(selectedTab + if (dx < 0f) 1 else -1)
            }
        }
    }

    /** 按登录保存的 permissions 数组比对权限后，带 FBT_PERM / FBT_NAME 进入审核页 */
    private fun openReview(action: UserPermissions.DetailAction) {
        val params = examine.copy(
            status = examine.status.ifBlank { PlanStatus.WAIT_WORKSHOP_DIRECTOR },
            btPerm = action.perm,
            btName = action.buttonName
        ).toJson()
        acquireModule<RouterModule>(RouterModule.MODULE_NAME)
            .openPage(AppRoutes.REVIEW, params)
    }

    override fun body(): ViewBuilder {
        val ctx = this
        val actions = UserPermissions.visibleDetailActions(this)
        return {
            attr {
                width(pagerData.pageViewWidth)
                height(pagerData.pageViewHeight)
                backgroundColor(AppColors.PAGE_BG)
                flexDirectionColumn()
            }

            SystemStatusBarSpacer(AppColors.PAGE_BG)

            DarkTitleBar(
                title = { ctx.tabTitles.getOrNull(ctx.selectedTab) ?: "基本信息" },
                backIcon = AppIcons.BACK_DARK_DETAIL,
                titleSize = 18f
            ) {
                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
            }

            // 详情 Tab 栏（支持动态数量，横向可滚动）
            List {
                attr {
                    width(pagerData.pageViewWidth)
                    height(48f)
                    backgroundColor(AppColors.WHITE)
                    flexDirectionRow()
                    showScrollerIndicator(false)
                }
                vforIndex({ ctx.tabTitles }) { title, index, _ ->
                    View {
                        attr {
                            width(86f)
                            height(48f)
                            flexDirectionColumn()
                            allCenter()
                        }
                        event { click { ctx.selectTab(index) } }
                        Text {
                            attr {
                                text(title as String)
                                fontSize(13f)
                                color(if (ctx.selectedTab == index) AppColors.ACCENT_BLUE else AppColors.TEXT_SECONDARY)
                                lines(1)
                                textOverFlowTail()
                            }
                        }
                        View {
                            attr {
                                width(40f)
                                height(2f)
                                marginTop(6f)
                                backgroundColor(
                                    if (ctx.selectedTab == index) AppColors.ACCENT_BLUE else AppColors.WHITE
                                )
                            }
                        }
                    }
                }
            }

            Hairline(0f)

            // 内容滚动区：所有区块使用流式布局，不设置绝对定位，避免堆叠
            List {
                attr {
                    flex(1f)
                    backgroundColor(AppColors.PAGE_BG)
                    paddingLeft(16f)
                    paddingRight(16f)
                    paddingTop(10f)
                    paddingBottom(16f)
                }
                event {
                    pan { params -> ctx.handlePan(params) }
                }

                vif({ ctx.requestState.isNotEmpty() }) {
                    Text {
                        attr {
                            text(ctx.requestState)
                            fontSize(11f)
                            color(AppColors.ACCENT_BLUE)
                            marginBottom(4f)
                            lines(2)
                        }
                    }
                }
                vif({ ctx.hint.isNotEmpty() }) {
                    Text {
                        attr {
                            text(ctx.hint)
                            fontSize(11f)
                            color(AppColors.TEXT_MUTED)
                            marginBottom(8f)
                            lines(2)
                        }
                    }
                }

                vif({ ctx.selectedTab == 0 }) {
                    // 基本信息卡片：审核状态 + 自定义配置字段（值过长自动换行）
                    View {
                        attr {
                            width(pagerData.pageViewWidth - 32f)
                            backgroundColor(AppColors.WHITE)
                            border(
                                Border(
                                    1f / pagerData.density,
                                    color = AppColors.CARD_BORDER,
                                    lineStyle = BorderStyle.SOLID
                                )
                            )
                            borderRadius(12f)
                            paddingLeft(12f)
                            paddingRight(12f)
                            paddingTop(12f)
                            paddingBottom(12f)
                            flexDirectionColumn()
                        }

                        View {
                            attr {
                                flexDirectionRow()
                                alignItemsCenter()
                                marginBottom(12f)
                            }
                            Text {
                                attr {
                                    text("审核状态：")
                                    fontSize(13f)
                                    color(AppColors.TEXT_DARK)
                                }
                            }
                            InlineStatusPill(
                                text = PlanStatus.label(ctx.examine.status),
                                style = PlanStatus.style(ctx.examine.status, PlanStatus.Variant.DETAIL)
                            )
                        }

                        vif({ ctx.basicRows.isEmpty() }) {
                            Text {
                                attr {
                                    text("暂无接口返回的基本信息字段")
                                    fontSize(12f)
                                    color(AppColors.TEXT_MUTED)
                                    marginBottom(10f)
                                }
                            }
                        }

                        vfor({ ctx.basicRows }) { rowItem ->
                            val row = rowItem as FieldRow
                            View {
                                attr {
                                    flexDirectionRow()
                                    alignItemsFlexStart()
                                    marginBottom(11f)
                                }
                                if (row.left != null) {
                                    Text {
                                        attr {
                                            text("${row.left.label}：${row.left.value}")
                                            flex(1f)
                                            fontSize(12f)
                                            color(AppColors.TEXT_BODY)
                                            textAlignLeft()
                                            lines(if (row.left.fullWidth) 5 else 3)
                                            textOverFlowTail()
                                        }
                                    }
                                }
                                if (row.right != null) {
                                    Text {
                                        attr {
                                            text("${row.right.label}：${row.right.value}")
                                            flex(1f)
                                            marginLeft(10f)
                                            fontSize(12f)
                                            color(AppColors.TEXT_BODY)
                                            textAlignLeft()
                                            lines(3)
                                            textOverFlowTail()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 附件与任务信息：仅接口真实返回时展示
                    vif({ ctx.info.attachments.isNotEmpty() || ctx.info.details.isNotEmpty() }) {
                        Text {
                            attr {
                                text("附件")
                                fontSize(15f)
                                color(AppColors.TEXT_DARK)
                                marginTop(16f)
                                marginBottom(8f)
                            }
                        }
                    }
                    vif({ ctx.info.attachments.isNotEmpty() }) {
                        flowCard {
                            for ((i, att) in ctx.info.attachments.withIndex()) {
                                Text {
                                    attr {
                                        text(att.name)
                                        fontSize(13f)
                                        color(AppColors.TEXT_BODY)
                                        marginBottom(if (i < ctx.info.attachments.size - 1) 10f else 0f)
                                        lines(1)
                                        textOverFlowTail()
                                    }
                                }
                            }
                        }
                    }
                    vif({ ctx.info.details.isNotEmpty() }) {
                        Text {
                            attr {
                                text("任务信息")
                                fontSize(15f)
                                color(AppColors.TEXT_DARK)
                                marginTop(16f)
                                marginBottom(8f)
                            }
                        }
                        flowCard {
                            for (detail in ctx.info.details) {
                                Text {
                                    attr {
                                        text("${detail.workType} · ${detail.stationName} · ${detail.task}")
                                        fontSize(12f)
                                        color(AppColors.TEXT_DARK)
                                        marginBottom(6f)
                                        lines(2)
                                    }
                                }
                                Text {
                                    attr {
                                        text("${detail.content} ${detail.particulars}")
                                        fontSize(12f)
                                        color(AppColors.TEXT_BODY)
                                        marginBottom(12f)
                                        lines(4)
                                        textOverFlowTail()
                                    }
                                }
                            }
                        }
                    }
                }

                velseif({ ctx.selectedTab == 1 }) {
                    vif({ ctx.skyInfo.planNo.isNotEmpty() }) {
                        val sky = ctx.skyInfo
                        flowCard {
                            Text {
                                attr {
                                    text("计划信息（${if (sky.isConstruction) "施工天窗" else "维修天窗"}）")
                                    fontSize(14f)
                                    color(AppColors.TEXT_DARK)
                                    marginBottom(10f)
                                }
                            }
                            for (field in sky.toDetailFields()) {
                                Text {
                                    attr {
                                        text("${field.first}：${field.second}")
                                        fontSize(12f)
                                        color(AppColors.TEXT_BODY)
                                        marginBottom(8f)
                                        lines(3)
                                        textOverFlowTail()
                                    }
                                }
                            }
                        }
                    }
                    velse {
                        Text {
                            attr {
                                text("暂无计划信息（接口未返回或尚未加载）")
                                fontSize(12f)
                                color(AppColors.TEXT_MUTED)
                                marginTop(12f)
                            }
                        }
                    }
                }

                velse {
                    vif({ ctx.groupInfo.id > 0L }) {
                        val g = ctx.groupInfo
                        flowCard {
                            val rows = listOf(
                                "管控类型" to g.manageType,
                                "小组负责人" to g.chargePerson,
                                "盯控干部" to g.watcher,
                                "作业人员" to g.workNames,
                                "驻站联络员" to g.linkNames,
                                "现场防护员" to g.protectNames,
                                "作业预控措施" to g.danger1Name,
                                "驻站防护预控" to g.danger2Name,
                                "现场防护预控" to g.danger3Name
                            )
                            for (field in rows) {
                                if (field.second.isNotBlank()) {
                                    Text {
                                        attr {
                                            text("${field.first}：${field.second}")
                                            fontSize(12f)
                                            color(AppColors.TEXT_BODY)
                                            marginBottom(8f)
                                            lines(3)
                                            textOverFlowTail()
                                        }
                                    }
                                }
                            }
                            for (m in g.mergedDetails) {
                                Text {
                                    attr {
                                        text("${m.stationName} ${m.task} · ${m.objNames.joinToString(",")} · ${m.totalQty} · ${m.content}")
                                        fontSize(12f)
                                        color(AppColors.TEXT_BODY)
                                        marginTop(6f)
                                        lines(3)
                                        textOverFlowTail()
                                    }
                                }
                            }
                        }
                    }
                    velse {
                        Text {
                            attr {
                                text("暂无分组单数据（接口未返回或尚未加载）")
                                fontSize(12f)
                                color(AppColors.TEXT_MUTED)
                                marginTop(12f)
                            }
                        }
                    }
                }

                Text {
                    attr {
                        text("左右滑动或点击上方 Tab 可切换页面")
                        fontSize(10f)
                        color(AppColors.TEXT_MUTED)
                        marginTop(14f)
                    }
                }
            }

            // 底部操作栏：按登录时保存的 permissions 数组决定显示哪些按钮
            Hairline(0f)
            View {
                attr {
                    width(pagerData.pageViewWidth)
                    height(72f)
                    backgroundColor(AppColors.WHITE)
                }
                View {
                    attr {
                        absolutePosition(left = 16f, top = 16f, right = 16f)
                        flexDirectionRow()
                    }
                    for ((i, action) in actions.withIndex()) {
                        val bg = when (action.title) {
                            "审核" -> AppColors.ACCENT_BLUE
                            "审批" -> AppColors.TAG_TEXT
                            else -> AppColors.GREEN
                        }
                        View {
                            attr {
                                flex(1f)
                                height(40f)
                                marginRight(if (i < actions.size - 1) 13f else 0f)
                                borderRadius(8f)
                                backgroundColor(bg)
                                allCenter()
                            }
                            event { click { ctx.openReview(action) } }
                            Text {
                                attr {
                                    text(action.title)
                                    fontSize(15f)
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
}

/** 流式白色内容卡片（高度自适应，不重叠） */
private fun ViewContainer<*, *>.flowCard(content: ViewContainer<*, *>.() -> Unit) {
    View {
        attr {
            width(getPager().pageData.pageViewWidth - 32f)
            backgroundColor(AppColors.WHITE)
            border(
                Border(
                    1f / getPager().pageData.density,
                    color = AppColors.CARD_BORDER,
                    lineStyle = BorderStyle.SOLID
                )
            )
            borderRadius(12f)
            paddingLeft(12f)
            paddingRight(12f)
            paddingTop(12f)
            paddingBottom(12f)
            flexDirectionColumn()
        }
        content()
    }
}

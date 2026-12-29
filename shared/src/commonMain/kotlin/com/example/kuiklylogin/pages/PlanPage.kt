package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.directives.velse
import com.tencent.kuikly.core.directives.velseif
import com.tencent.kuikly.core.directives.vfor
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.reactive.collection.ObservableList
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.reactive.handler.observableList
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.List
import com.tencent.kuikly.core.views.ScrollParams
import com.tencent.kuikly.core.views.Scroller
import com.tencent.kuikly.core.views.ScrollerView
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.AppBottomTabBar
import com.example.kuiklylogin.components.DispatchTabContent
import com.example.kuiklylogin.components.InfoRow
import com.example.kuiklylogin.components.IssueTabContent
import com.example.kuiklylogin.components.MineTabContent
import com.example.kuiklylogin.components.StatusPill
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.ApiSession
import com.example.kuiklylogin.model.PlanItem
import com.example.kuiklylogin.model.PlanStatus
import com.example.kuiklylogin.model.WorkOrderRow
import com.example.kuiklylogin.network.ApiClient
import com.example.kuiklylogin.network.ApiResult
import com.example.kuiklylogin.network.ApiService
import com.example.kuiklylogin.network.ExamineContext
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 首页「计划」：待审核 / 日计划两个顶部 Tab（支持点击与左右滑动），
 * 下拉刷新 + 上拉分页加载，底部 4 个主 Tab 同页平滑切换，不压页面栈。
 * 条件分支统一设置 flex(1f)，保证内容区占满剩余高度、底部导航固定在底部。
 */
@Page(AppRoutes.PLAN)
internal class PlanPage : BaseAppPager() {

    private var selectedTopTab by observable(0)
    private var selectedBottomTab by observable(0)
    private var hint by observable("")
    private var refreshHint by observable("")
    private var loadMoreHint by observable("")
    private var plans: ObservableList<PlanItem> by observableList()
    private var pendingPlans: ObservableList<PlanItem> by observableList()
    private var allRows: ObservableList<PlanItem> by observableList()
    private var workOrders: ObservableList<WorkOrderRow> by observableList()
    private var dispatchHint by observable("")
    private lateinit var api: ApiService
    private var dispatchLoaded = false
    private var pagerScroller: ScrollerView<*, *>? = null

    // 下拉刷新 / 上拉加载
    private var refreshing = false
    private var loadingMore = false
    private var hasMore by observable(true)
    private var pageNo = 1
    private val pageSize = 20

    override fun created() {
        super.created()
        val tabIndex = pagerData.params.optInt(AppRoutes.PARAM_TAB_INDEX, 0)
        selectedTopTab = pagerData.params.optInt("topTab", 0).coerceIn(0, 1)
        selectedBottomTab = tabIndex.coerceIn(0, 3)
        api = ApiService(ApiClient(this))
        addTaskWhenPagerUpdateLayoutFinish {
            if (selectedTopTab != 0) {
                pagerScroller?.setContentOffset(selectedTopTab * pagerData.pageViewWidth, 0f, false)
            }
        }
        refreshPlans()
    }

    /** 下拉刷新：重置分页并重新请求 /dayplan/list */
    private fun refreshPlans() {
        if (refreshing) return
        refreshing = true
        pageNo = 1
        hasMore = true
        refreshHint = "正在刷新…"
        loadPlans(append = false)
    }

    /** 上拉加载下一页 */
    private fun loadMorePlans() {
        if (loadingMore || refreshing || !hasMore) return
        loadingMore = true
        loadMoreHint = "正在加载更多…"
        pageNo += 1
        loadPlans(append = true)
    }

    /** POST /dayplan/list：按 FDATE 查询；待审核 Tab 过滤未终结状态，日计划 Tab 展示全部 */
    private fun loadPlans(append: Boolean) {
        val date = ApiSession.load(this).effectiveQueryDate
        api.dayPlanList(fdate = date, pageNo = pageNo, pageSize = pageSize) { result, paged ->
            refreshing = false
            loadingMore = false
            refreshHint = ""
            loadMoreHint = ""
            if (result is ApiResult.Success && paged != null) {
                val incoming = paged.list.map { PlanItem.fromDayPlan(it) }
                if (!append) allRows.clear()
                allRows.addAll(incoming)
                hasMore = allRows.size < paged.total && incoming.isNotEmpty()
                if (!hasMore) loadMoreHint = "已加载全部（共 ${paged.total} 条）"
                rebuildVisiblePlans()
                refreshHint = if (result.fromCache) "本地缓存（正在同步最新数据）" else ""
                hint = if (allRows.isEmpty() && paged.total == 0) {
                    if (result.fromCache) "本地缓存为空，正在同步…" else "当日暂无日计划数据"
                } else {
                    ""
                }
            } else {
                hasMore = false
                hint = when (result) {
                    is ApiResult.Failure -> "接口未连接：${result.message}（请到「我的 → 服务器设置」配置 IP 与端口）"
                    else -> "正在加载接口数据…"
                }
                if (!append) {
                    allRows.clear()
                    rebuildVisiblePlans()
                }
            }
        }
    }

    private fun rebuildVisiblePlans() {
        val pending = allRows.filter { PlanStatus.isPending(it.status) }
        pendingPlans.clear()
        pendingPlans.addAll(pending)
        plans.clear()
        plans.addAll(allRows.toList())
        hint = if (pending.isEmpty() && allRows.isNotEmpty()) {
            "当日无待审核日计划（共 ${allRows.size} 条，可切到「日计划」查看）"
        } else {
            ""
        }
    }

    private fun loadDispatch() {
        if (dispatchLoaded) return
        dispatchLoaded = true
        api.workOrderList(
            fdate = ApiSession.load(this).effectiveQueryDate,
            pageNo = 1,
            pageSize = 20
        ) { result, paged ->
            if (result is ApiResult.Success && paged != null) {
                workOrders.clear()
                workOrders.addAll(paged.list)
                dispatchHint = if (paged.list.isEmpty()) "当日暂无派工单" else ""
            } else if (result is ApiResult.Failure) {
                dispatchHint = "派工单接口未连接：${result.message}"
            }
        }
    }

    /** 底部主 Tab 平滑切换：仅改状态，不动页面栈；首次进入派工单时懒加载列表 */
    private fun selectBottomTab(index: Int) {
        if (selectedBottomTab == index) return
        selectedBottomTab = index
        if (index == 1) loadDispatch()
    }

    /** 点击顶部 Tab：同步横向分页滚动位置；滑动分页时也回调本方法 */
    private fun selectTopTab(index: Int) {
        val target = index.coerceIn(0, 1)
        if (selectedTopTab != target) selectedTopTab = target
        pagerScroller?.setContentOffset(target * pagerData.pageViewWidth, 0f, true)
    }

    /** 横向分页滚动：按页宽同步顶部 Tab 选中态 */
    private fun handlePagerScroll(p: ScrollParams) {
        val pageWidth = p.viewWidth.coerceAtLeast(1f)
        val index = (p.offsetX / pageWidth + 0.5f).toInt().coerceIn(0, 1)
        if (index != selectedTopTab) selectedTopTab = index
    }

    /** 竖向列表滚动：靠近底部时触发上拉加载 */
    private fun handleScroll(p: ScrollParams) {
        if (p.contentHeight > p.viewHeight && p.offsetY + p.viewHeight >= p.contentHeight - 48f) {
            loadMorePlans()
        }
    }

    /** 下拉超过回弹阈值时触发刷新（比 List 上的 pan 更可靠） */
    private fun handleListDragEnd(p: ScrollParams) {
        if (p.offsetY < -50f) refreshPlans()
    }

    private fun openPlanDetail(plan: PlanItem) {
        val ctx = ExamineContext(
            id = plan.id,
            status = plan.status,
            infoDeptId = plan.infoDeptId,
            dispatchId = plan.dispatchId,
            dayNo = plan.dayNo,
            sourceType = plan.sourceType,
            sourceId = plan.sourceId,
            disGroupIds = plan.disGroupIds
        )
        val params = ctx.toJson().apply {
            put(AppRoutes.PARAM_TITLE, plan.title)
            put("plan", plan.plan)
            put("time", plan.time)
        }
        acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage(AppRoutes.PLAN_DETAIL, params)
    }

    private fun openDispatchDetail(row: WorkOrderRow) {
        val examine = ExamineContext(
            id = row.dayId,
            status = row.status,
            dispatchId = row.dispatchNo,
            dayNo = row.taskSource,
            sourceType = row.sourceType,
            sourceId = row.sourceId,
            disGroupIds = row.disGroupIds
        )
        val params = examine.toJson().apply {
            put(AppRoutes.PARAM_TITLE, "基本信息")
        }
        acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage(AppRoutes.PLAN_DETAIL, params)
    }

    /** 待审核 / 日计划共用的竖向列表：上拉分页加载 + 下拉回弹刷新 */
    private fun ViewContainer<*, *>.PlanCardList(pending: Boolean) {
        val ctx = this@PlanPage
        List {
            attr {
                flex(1f)
                backgroundColor(AppColors.PAGE_BG)
                bouncesEnable(true, true)
                showScrollerIndicator(false)
            }
            event {
                scroll { p -> ctx.handleScroll(p) }
                dragEnd { p -> ctx.handleListDragEnd(p) }
            }

            vif({ ctx.refreshHint.isNotEmpty() }) {
                Text {
                    attr {
                        text(ctx.refreshHint)
                        fontSize(12f)
                        color(AppColors.ACCENT_BLUE)
                        marginLeft(16f)
                        marginRight(16f)
                        marginTop(8f)
                        textAlignCenter()
                    }
                }
            }

            vif({ ctx.hint.isNotEmpty() }) {
                Text {
                    attr {
                        text(ctx.hint)
                        fontSize(11f)
                        color(AppColors.TEXT_MUTED)
                        marginLeft(16f)
                        marginRight(16f)
                        marginTop(8f)
                        marginBottom(4f)
                        lines(2)
                    }
                }
            }

            vfor({ if (pending) ctx.pendingPlans else ctx.plans }) { item ->
                val plan = item as PlanItem
                View {
                    attr {
                        marginLeft(16f)
                        marginRight(16f)
                        marginTop(12f)
                        height(138f)
                        backgroundColor(AppColors.WHITE)
                        border(
                            Border(
                                1f / getPager().pageData.density,
                                color = AppColors.CARD_BORDER,
                                lineStyle = BorderStyle.SOLID
                            )
                        )
                        borderRadius(12f)
                    }
                    event { click { ctx.openPlanDetail(plan) } }

                    Text {
                        attr {
                            text(plan.title)
                            fontSize(16f)
                            color(AppColors.TEXT_DARK)
                            absolutePosition(left = 12f, top = 12f, right = 145f)
                            lines(1)
                            textOverFlowTail()
                        }
                    }

                    // 相对卡片右边距 12dp，胶囊按文案宽度自动向左拉长且文本完整显示
                    StatusPill(
                        plan.displayStatus(),
                        plan.statusStyle,
                        0f,
                        13f,
                        rightMargin = 12f
                    )
                    InfoRow("工区", plan.district, 40f)
                    InfoRow("车站", plan.station, 62f)
                    InfoRow("计划", plan.plan, 84f)
                    InfoRow("时间", plan.time, 106f)
                }
            }

            vif({ (if (pending) ctx.pendingPlans.isEmpty() else ctx.plans.isEmpty()) && ctx.hint.isBlank() }) {
                View {
                    attr {
                        width(getPager().pageData.pageViewWidth)
                        height(160f)
                        allCenter()
                    }
                    Text {
                        attr {
                            text("暂无计划数据")
                            fontSize(14f)
                            color(AppColors.TEXT_MUTED)
                        }
                    }
                }
            }

            vif({ ctx.loadMoreHint.isNotEmpty() }) {
                Text {
                    attr {
                        text(ctx.loadMoreHint)
                        fontSize(11f)
                        color(AppColors.TEXT_MUTED)
                        marginLeft(16f)
                        marginRight(16f)
                        marginTop(10f)
                        marginBottom(16f)
                        textAlignCenter()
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

            // 注意：vif/velseif/velse 是 VirtualView，其自身 attr 不会生成真实 DOM 节点；
            // 每个分支必须用真实 View 包裹并 flex(1f)，组件扩展也要以该 View 为隐式接收者，
            // 否则内容会被追加到 Pager 根容器、排在底部导航栏之后，导致底栏被顶到顶部。
            vif({ ctx.selectedBottomTab == 0 }) {
                View {
                    attr {
                        flex(1f)
                        flexDirectionColumn()
                    }

                    // 顶部 Tab 栏（高 48）
                    View {
                        attr {
                            width(pagerData.pageViewWidth)
                            height(48f)
                        }

                        Text {
                            attr {
                                text("待审核")
                                fontSize(15f)
                                color(if (ctx.selectedTopTab == 0) AppColors.ACCENT_BLUE else AppColors.TEXT_SECONDARY)
                                absolutePosition(left = 28f, top = 14f)
                            }
                            event { click { ctx.selectTopTab(0) } }
                        }

                        Text {
                            attr {
                                text("日计划")
                                fontSize(15f)
                                color(if (ctx.selectedTopTab == 1) AppColors.ACCENT_BLUE else AppColors.TEXT_SECONDARY)
                                absolutePosition(left = 148f, top = 14f)
                            }
                            event { click { ctx.selectTopTab(1) } }
                        }

                        View {
                            attr {
                                absolutePosition(
                                    left = if (ctx.selectedTopTab == 0) 33f else 153f,
                                    top = 46f
                                )
                                size(36f, 2f)
                                backgroundColor(AppColors.ACCENT_BLUE)
                            }
                        }

                        // 日期筛选入口：淡蓝圆底 + 粗搜索图标，清晰可见
                        View {
                            attr {
                                absolutePosition(right = 12f, top = 9f)
                                size(30f, 30f)
                                borderRadius(15f)
                                backgroundColor(AppColors.ACCENT_BLUE.opacity(0.10f))
                                allCenter()
                            }
                            event {
                                click {
                                    ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                                        .openPage(AppRoutes.DATE_FILTER)
                                }
                            }
                            Image {
                                attr {
                                    src(if (ctx.selectedTopTab == 0) AppIcons.SEARCH else AppIcons.SEARCH_DAY)
                                    size(18f, 18f)
                                    resizeContain()
                                }
                            }
                        }
                    }

                    // 横向原生分页：待审核 / 日计划可左右滑动切换，点击顶部 Tab 同步滚动
                    Scroller {
                        ctx.pagerScroller = this
                        attr {
                            flex(1f)
                            width(pagerData.pageViewWidth)
                            flexDirectionRow()
                            pagingEnable(true)
                            bouncesEnable(false, false)
                            showScrollerIndicator(false)
                        }
                        event { scroll { p -> ctx.handlePagerScroll(p) } }

                        val page = this@PlanPage
                        View pendingPage@{
                            attr {
                                width(pagerData.pageViewWidth)
                                flex(1f)
                                flexDirectionColumn()
                            }
                            page.run { this@pendingPage.PlanCardList(pending = true) }
                        }

                        View allPage@{
                            attr {
                                width(pagerData.pageViewWidth)
                                flex(1f)
                                flexDirectionColumn()
                            }
                            page.run { this@allPage.PlanCardList(pending = false) }
                        }
                    }
                }
            }
            velseif({ ctx.selectedBottomTab == 1 }) {
                View {
                    attr {
                        flex(1f)
                        flexDirectionColumn()
                    }
                    DispatchTabContent({ ctx.workOrders }, { ctx.dispatchHint }) { row ->
                        ctx.openDispatchDetail(row)
                    }
                }
            }
            velseif({ ctx.selectedBottomTab == 2 }) {
                View {
                    attr {
                        flex(1f)
                        flexDirectionColumn()
                    }
                    IssueTabContent()
                }
            }
            velse {
                View {
                    attr {
                        flex(1f)
                        flexDirectionColumn()
                    }
                    MineTabContent {
                        ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                            .openPage(AppRoutes.SETTINGS)
                    }
                }
            }

            AppBottomTabBar({ ctx.selectedBottomTab }) { index -> ctx.selectBottomTab(index) }
        }
    }
}

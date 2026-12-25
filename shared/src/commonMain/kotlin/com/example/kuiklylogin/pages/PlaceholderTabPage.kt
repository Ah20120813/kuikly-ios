package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.reactive.collection.ObservableList
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.reactive.handler.observableList
import com.example.kuiklylogin.components.AppBottomTabBar
import com.example.kuiklylogin.components.DispatchTabContent
import com.example.kuiklylogin.components.IssueTabContent
import com.example.kuiklylogin.components.MineTabContent
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.ApiSession
import com.example.kuiklylogin.model.WorkOrderRow
import com.example.kuiklylogin.network.ApiClient
import com.example.kuiklylogin.network.ApiResult
import com.example.kuiklylogin.network.ApiService
import com.example.kuiklylogin.network.ExamineContext
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 底部 Tab 的独立路由入口（兼容外部直接跳转）。
 * 主流程由 PlanPage 承载 4 个 Tab 的同页平滑切换；这里的底栏点击会先 closePage 再进 Plan，
 * 不会把多个 Tab 页面层层压在栈里。
 */
internal abstract class BaseTabPager : BaseAppPager() {
    protected var selectedTab by observable(0)

    override fun created() {
        super.created()
        selectedTab = pagerData.params.optInt(AppRoutes.PARAM_TAB_INDEX, 0)
    }

    protected fun switchTab(index: Int) {
        val router = acquireModule<RouterModule>(RouterModule.MODULE_NAME)
        router.closePage()
        val params = com.tencent.kuikly.core.nvi.serialization.json.JSONObject()
            .put(AppRoutes.PARAM_TAB_INDEX, index)
        router.openPage(AppRoutes.PLAN, params)
    }
}

@Page(AppRoutes.DISPATCH_TAB)
internal class DispatchTabPage : BaseTabPager() {

    private var rows: ObservableList<WorkOrderRow> by observableList()
    private var hint by observable("")
    private lateinit var api: ApiService

    override fun created() {
        super.created()
        selectedTab = 1
        api = ApiService(ApiClient(this))
        api.workOrderList(
            fdate = ApiSession.load(this).effectiveQueryDate,
            pageNo = 1,
            pageSize = 20
        ) { result, paged ->
            if (result is ApiResult.Success && paged != null) {
                rows.clear()
                rows.addAll(paged.list)
                hint = if (paged.list.isEmpty()) "当日暂无派工单" else ""
            } else if (result is ApiResult.Failure) {
                hint = "派工单接口未连接：${result.message}"
            }
        }
    }

    private fun openDetail(row: WorkOrderRow) {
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

    override fun body(): ViewBuilder {
        val ctx = this
        return {
            attr { width(pagerData.pageViewWidth); backgroundColor(AppColors.PAGE_BG); flexDirectionColumn() }
            SystemStatusBarSpacer(AppColors.PAGE_BG)
            ctx.DispatchTabContent({ ctx.rows }, { ctx.hint }) { row -> ctx.openDetail(row) }
            AppBottomTabBar({ 1 }) { index -> ctx.switchTab(index) }
        }
    }
}

@Page(AppRoutes.ISSUE_TAB)
internal class IssueTabPage : BaseTabPager() {
    override fun body(): ViewBuilder {
        val ctx = this
        return {
            attr { width(pagerData.pageViewWidth); backgroundColor(AppColors.PAGE_BG); flexDirectionColumn() }
            SystemStatusBarSpacer(AppColors.PAGE_BG)
            ctx.IssueTabContent()
            AppBottomTabBar({ 2 }) { index -> ctx.switchTab(index) }
        }
    }
}

@Page(AppRoutes.MINE_TAB)
internal class MineTabPage : BaseTabPager() {
    override fun body(): ViewBuilder {
        val ctx = this
        return {
            attr { width(pagerData.pageViewWidth); backgroundColor(AppColors.PAGE_BG); flexDirectionColumn() }
            SystemStatusBarSpacer(AppColors.PAGE_BG)
            ctx.MineTabContent {
                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                    .openPage(AppRoutes.SETTINGS)
            }
            AppBottomTabBar({ 3 }) { index -> ctx.switchTab(index) }
        }
    }
}

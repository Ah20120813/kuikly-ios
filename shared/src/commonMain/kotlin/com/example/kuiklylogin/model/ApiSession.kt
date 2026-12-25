package com.example.kuiklylogin.model

import com.tencent.kuikly.core.module.SharedPreferencesModule
import com.tencent.kuikly.core.pager.Pager
import com.example.kuiklylogin.utils.todayDateString

/**
 * 审批 / 查询接口所需的当前登录人与业务上下文。
 * 这些字段在 examine / deptUsers / xh / auditLog 中为必传，
 * 由登录成功后写入；未登录联调时提供文档示例默认值，可在「服务器设置」页扩展编辑。
 */
data class ApiSession(
    val userId: String = DEFAULT_USER_ID,
    val userName: String = DEFAULT_USER_NAME,
    val deptId: String = DEFAULT_DEPT_ID,
    val deptName: String = DEFAULT_DEPT_NAME,
    val infoDeptId: String = "",
    val infoDeptName: String = "",
    val status: String = "1",
    val processInstanceId: String = "",
    val queryDate: String = "",
    val ywType: String = "PlanDay",
    val spType: String = "",
    val btPerm: String = "produce:plan-day:examine",
    val btName: String = "审核"
) {
    /** 查询日计划 / 派工单时使用的日期，默认北京时间当天 */
    val effectiveQueryDate: String
        get() = queryDate.ifBlank { todayDateString() }

    companion object {
        const val DEFAULT_USER_ID = "1002"
        const val DEFAULT_USER_NAME = "用户名称"
        const val DEFAULT_DEPT_ID = "1001"
        const val DEFAULT_DEPT_NAME = "部门名称"

        private const val PREFIX = "api_session_"
        const val KEY_USER_ID = "${PREFIX}user_id"
        const val KEY_USER_NAME = "${PREFIX}user_name"
        const val KEY_DEPT_ID = "${PREFIX}dept_id"
        const val KEY_DEPT_NAME = "${PREFIX}dept_name"
        const val KEY_INFO_DEPT_ID = "${PREFIX}info_dept_id"
        const val KEY_INFO_DEPT_NAME = "${PREFIX}info_dept_name"
        const val KEY_STATUS = "${PREFIX}status"
        const val KEY_PROCESS_INSTANCE_ID = "${PREFIX}process_instance_id"
        const val KEY_QUERY_DATE = "${PREFIX}query_date"

        fun load(pager: Pager): ApiSession {
            val sp = pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)
            return ApiSession(
                userId = sp.getString(KEY_USER_ID).ifBlank { DEFAULT_USER_ID },
                userName = sp.getString(KEY_USER_NAME).ifBlank { DEFAULT_USER_NAME },
                deptId = sp.getString(KEY_DEPT_ID).ifBlank { DEFAULT_DEPT_ID },
                deptName = sp.getString(KEY_DEPT_NAME).ifBlank { DEFAULT_DEPT_NAME },
                infoDeptId = sp.getString(KEY_INFO_DEPT_ID),
                infoDeptName = sp.getString(KEY_INFO_DEPT_NAME),
                status = sp.getString(KEY_STATUS).ifBlank { "1" },
                processInstanceId = sp.getString(KEY_PROCESS_INSTANCE_ID),
                queryDate = sp.getString(KEY_QUERY_DATE)
            )
        }

        fun save(pager: Pager, session: ApiSession) {
            val sp = pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)
            sp.setString(KEY_USER_ID, session.userId)
            sp.setString(KEY_USER_NAME, session.userName)
            sp.setString(KEY_DEPT_ID, session.deptId)
            sp.setString(KEY_DEPT_NAME, session.deptName)
            sp.setString(KEY_INFO_DEPT_ID, session.infoDeptId)
            sp.setString(KEY_INFO_DEPT_NAME, session.infoDeptName)
            sp.setString(KEY_STATUS, session.status)
            sp.setString(KEY_PROCESS_INSTANCE_ID, session.processInstanceId)
            sp.setString(KEY_QUERY_DATE, session.queryDate)
        }

        fun saveQueryDate(pager: Pager, date: String) {
            val sp = pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)
            sp.setString(KEY_QUERY_DATE, date)
        }
    }
}

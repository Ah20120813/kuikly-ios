package com.example.kuiklylogin.model

import com.tencent.kuikly.core.module.SharedPreferencesModule
import com.tencent.kuikly.core.nvi.serialization.json.JSONArray
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import com.tencent.kuikly.core.pager.Pager

/**
 * 登录成功后本地持久化的 permissions 数组。
 * 日计划详情页底部操作按钮按权限名比对显示，并按按钮对应的 FBT_PERM / FBT_NAME 调审批接口。
 */
object UserPermissions {
    const val KEY_PERMISSIONS = "login_permissions"

    const val EXAMINE = "produce:plan-day:examine"   // 审核
    const val APPROVE = "produce:plan-day:approve"   // 审批
    const val RATIFY = "produce:plan-day:ratify"     // 批准

    /** 未登录联调时默认三类按钮都显示，与 Pixso 稿图一致 */
    val DEFAULT_PERMISSIONS = listOf(EXAMINE, APPROVE, RATIFY)

    data class DetailAction(val title: String, val perm: String, val buttonName: String)

    /** 权限别名：按后端实际下发的权限名匹配 */
    private val actionDefinitions = listOf(
        DetailAction("审核", EXAMINE, "审核"),
        DetailAction("审批", APPROVE, "审批"),
        DetailAction("批准", RATIFY, "批准")
    )

    private val aliases = mapOf(
        EXAMINE to listOf(EXAMINE, "produce:plan-day:review", "plan-day:examine"),
        APPROVE to listOf(APPROVE, "produce:plan-day:approval", "produce:plan-day:audit", "plan-day:approve"),
        RATIFY to listOf(RATIFY, "produce:plan-day:ratify", "produce:plan-day:pass", "plan-day:ratify")
    )

    fun load(pager: Pager): List<String> {
        val sp = pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)
        val raw = sp.getString(KEY_PERMISSIONS)
        if (raw.isBlank()) return DEFAULT_PERMISSIONS
        val parsed = mutableListOf<String>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val value = arr.optString(i) ?: ""
                if (value.isNotBlank()) parsed.add(value)
            }
        }.onFailure {
            raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.let { parsed.addAll(it) }
        }
        return parsed
    }

    /** 登录响应中的 permissions 数组可直接传入保存 */
    fun save(pager: Pager, permissions: List<String>) {
        val sp = pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)
        val arr = JSONArray()
        for (p in permissions) arr.put(p)
        sp.setString(KEY_PERMISSIONS, arr.toString())
    }

    /** 从登录响应 JSONObject 中读取 permissions / PERMISSIONS 并保存 */
    fun saveFromLoginResponse(pager: Pager, response: JSONObject?): List<String> {
        val raw = response?.optJSONArray("permissions")
            ?: response?.optJSONArray("PERMISSIONS")
        val list = mutableListOf<String>()
        if (raw != null) {
            for (i in 0 until raw.length()) {
                val v = raw.optString(i) ?: ""
                if (v.isNotBlank()) list.add(v)
            }
        }
        val result = if (list.isEmpty()) DEFAULT_PERMISSIONS else list
        save(pager, result)
        return result
    }

    fun has(pager: Pager, permission: String): Boolean {
        val owned = load(pager)
        return aliases[permission].orEmpty().any { it in owned }
    }

    /** 按 permissions 数组过滤出详情页底部应显示的按钮 */
    fun visibleDetailActions(pager: Pager): List<DetailAction> =
        actionDefinitions.filter { action ->
            aliases[action.perm].orEmpty().any { it in load(pager) }
        }
}

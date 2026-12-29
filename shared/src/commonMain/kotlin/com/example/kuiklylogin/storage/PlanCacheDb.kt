package com.example.kuiklylogin.storage

import com.tencent.kuikly.core.module.SharedPreferencesModule
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import com.tencent.kuikly.core.pager.Pager
import com.example.kuiklylogin.model.ApiSession
import com.example.kuiklylogin.utils.currentTimeMillis

/**
 * 日计划本地缓存数据库（跨端持久化，Android / iOS / 鸿蒙共用 commonMain 实现）。
 *
 * 底层使用 Kuikly SharedPreferencesModule 作为持久化引擎，存储接口原始 JSON 响应，
 * 表结构按「登录用户 + 表名 + 主键」分区，每条记录带 savedAt 时间戳；
 * 通过 LRU 索引限制最多保留 [MAX_RECORDS] 条，避免长期积累占用空间。
 *
 * 写入时机：接口成功返回后；读取时机：页面打开时先读缓存渲染，再发网络请求刷新。
 */
object PlanCacheDb {

    const val TABLE_LIST = "day_plan_list"
    const val TABLE_DETAIL = "day_plan_detail"
    const val TABLE_CONFIG = "custom_config"
    const val TABLE_SKY = "sky_plan"
    const val TABLE_GROUP = "group_order"

    private const val PREFIX = "plan_db_"
    private const val INDEX_KEY = "plan_db_index"
    private const val MAX_RECORDS = 80

    data class Record(val data: JSONObject, val savedAt: Long)

    private fun store(pager: Pager): SharedPreferencesModule =
        pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)

    private fun key(pager: Pager, table: String, subKey: String): String {
        val userId = ApiSession.load(pager).userId
        return "${PREFIX}${userId}_${table}_${subKey}"
    }

    /** 写入一条缓存记录，并维护 LRU 索引 */
    fun save(pager: Pager, table: String, subKey: String, data: JSONObject) {
        val sp = store(pager)
        val k = key(pager, table, subKey)
        val record = JSONObject()
            .put("savedAt", currentTimeMillis())
            .put("data", data)
        sp.setString(k, record.toString())
        maintainIndex(sp, k)
    }

    /** 读取一条缓存记录；数据损坏或不存在时返回 null */
    fun load(pager: Pager, table: String, subKey: String): Record? {
        val raw = store(pager).getString(key(pager, table, subKey))
        if (raw.isBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val data = obj.optJSONObject("data") ?: return null
            Record(data = data, savedAt = obj.optLong("savedAt", 0L))
        } catch (e: Exception) {
            null
        }
    }

    /** 清空当前用户的所有缓存记录 */
    fun clearAll(pager: Pager) {
        val sp = store(pager)
        val index = readIndex(sp)
        val it = index.keys()
        while (it.hasNext()) {
            sp.setString(it.next(), "")
        }
        sp.setString(INDEX_KEY, "")
    }

    private fun readIndex(sp: SharedPreferencesModule): JSONObject {
        val raw = sp.getString(INDEX_KEY)
        if (raw.isBlank()) return JSONObject()
        return try {
            JSONObject(raw)
        } catch (e: Exception) {
            JSONObject()
        }
    }

    /** 索引保存 key -> savedAt，按时间倒序裁剪到 [MAX_RECORDS] 条 */
    private fun maintainIndex(sp: SharedPreferencesModule, activeKey: String) {
        val index = readIndex(sp)
        val entries = mutableListOf<Pair<String, Long>>()
        val it = index.keys()
        while (it.hasNext()) {
            val k = it.next()
            entries.add(k to index.optLong(k, 0L))
        }
        if (!entries.any { it.first == activeKey }) {
            entries.add(activeKey to currentTimeMillis())
        } else {
            val idx = entries.indexOfFirst { it.first == activeKey }
            entries[idx] = activeKey to currentTimeMillis()
        }
        val sorted = entries.sortedByDescending { it.second }
        val kept = sorted.take(MAX_RECORDS)
        val removed = sorted.drop(MAX_RECORDS)
        for ((k, _) in removed) sp.setString(k, "")
        val next = JSONObject()
        for ((k, ts) in kept) next.put(k, ts)
        sp.setString(INDEX_KEY, next.toString())
    }
}

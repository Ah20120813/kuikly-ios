package com.example.kuiklylogin.model

/**
 * 与原工程 CustomConfigManager + PlanDayBasicFragment 对齐：
 * 基本信息字段由 /custom/config 下发的 fsort / fname / ffield / fwidth 动态决定，
 * 值从 /dayplan/getMainInfo 返回的字段 Map 中按 ffield 取值，绝不展示写死的假数据。
 */
data class BasicInfoField(
    val label: String,
    val value: String,
    val fullWidth: Boolean
)

object BasicInfoConfig {

    /** 当后端未下发自定义配置时，按接口文档常用字段做兜底映射（只展示接口真实返回的字段） */
    private val fallbackFields = listOf(
        "FWORKAREA_NAME" to "单位",
        "FWORKSHOP_NAME" to "车间",
        "FSTATION_NAMES" to "车站/区间",
        "FDATE" to "作业日期",
        "FTIME_BEGIN" to "计划时间",
        "FWORK_KIND" to "日计划类型",
        "FDISPATCH_LEVEL" to "作业等级",
        "FCHARGEPERSON" to "天窗负责人",
        "FIS_LS" to "涉及联锁",
        "FDAY_NO" to "计划号",
        "FSTATION_NAME" to "登记站",
        "FLINE_NAME" to "线路",
        "FXB" to "行别",
        "FPROJECT_NO" to "作业方案编号",
        "REMARK" to "备注"
    )

    fun buildFields(configs: List<CustomConfigItem>, values: Map<String, String>): List<BasicInfoField> {
        val visible = configs.filter { c ->
            val enabled = c.fstatus.isBlank() || c.fstatus.equals("Y", ignoreCase = true)
            val notDeleted = !c.fdeleteFlag
            val shown = !c.fhidden.equals("Y", ignoreCase = true)
            val width = c.fwidth.trim()
            enabled && notDeleted && shown && (width == "1" || width == "2") &&
                c.fname.isNotBlank() && c.ffield.isNotBlank()
        }.sortedBy { it.fsort }

        val source = if (visible.isNotEmpty()) {
            visible.map { c ->
                BasicInfoField(
                    label = c.fname,
                    value = formatValue(c.ffield, values[c.ffield] ?: ""),
                    fullWidth = c.fwidth.trim() == "2"
                )
            }
        } else {
            fallbackFields.mapNotNull { (key, label) ->
                val raw = values[key] ?: return@mapNotNull null
                if (raw.isBlank()) return@mapNotNull null
                BasicInfoField(
                    label = label,
                    value = formatValue(key, raw),
                    fullWidth = label in listOf("单位", "车间", "车站/区间", "计划时间", "作业方案编号", "备注")
                )
            }
        }
        // 计划时间的结束时间单独展示一行，避免与开始时间挤在一起
        val end = values["FTIME_END"]
        return if (!end.isNullOrBlank() && !source.any { it.label == "计划结束时间" }) {
            source + BasicInfoField("计划结束时间", formatValue("FTIME_END", end), fullWidth = false)
        } else {
            source
        }
    }

    /** 与 PlanDayBasicFragment.formatFieldValue 一致：日期只留年月日，时间只留 HH:mm */
    fun formatValue(ffield: String, value: String): String {
        if (value.isBlank()) return ""
        return when (ffield.uppercase()) {
            "FDATE" -> value.replace('T', ' ').substringBefore(' ').take(10)
            "FTIME_BEGIN", "FTIME_END" -> {
                val time = value.replace('T', ' ').substringAfter(' ', value)
                time.take(5)
            }
            else -> value
        }
    }
}

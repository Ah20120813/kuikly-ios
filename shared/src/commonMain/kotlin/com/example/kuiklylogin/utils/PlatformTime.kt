package com.example.kuiklylogin.utils

/** 平台毫秒时间戳，三端分别实现，避免引入额外日期库 */
expect fun currentTimeMillis(): Long

/** 北京时间（UTC+8）当天的 yyyy-MM-dd，用于日计划 / 派工单查询 */
fun todayDateString(): String = formatDate(currentTimeMillis())

/** 向下取整除法，避免依赖 Kuikly 精简 stdlib 中的 floorDiv 扩展 */
private fun floorDivLong(a: Long, b: Long): Long {
    val q = a / b
    val r = a % b
    return if (r != 0L && ((r < 0L) != (b < 0L))) q - 1L else q
}

/** 毫秒时间戳 → UTC+8 的 yyyy-MM-dd（纯算术，三端一致） */
fun formatDate(epochMillis: Long): String {
    val shifted = epochMillis + 8L * 3_600_000L
    val daysSinceCivil = floorDivLong(shifted, 86_400_000L) + 719468L
    val era = if (daysSinceCivil >= 0L) {
        daysSinceCivil / 146097L
    } else {
        (daysSinceCivil - 146096L) / 146097L
    }
    val doe = daysSinceCivil - era * 146097L
    val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = doy - (153L * mp + 2L) / 5L + 1L
    val m = if (mp < 10L) mp + 3L else mp - 9L
    val year = if (m <= 2L) y + 1L else y
    return "${year.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

/** 闰年判断 */
fun isLeapYear(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

/** 某月天数 */
fun daysInMonth(year: Int, month: Int): Int = when (month) {
    2 -> if (isLeapYear(year)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/** 公历日期 → 距 1970-01-01 的天数（Howard Hinnant civil_from_days 逆运算） */
private fun daysFromCivil(y: Int, m: Int, d: Int): Long {
    val yy = if (m <= 2) y - 1 else y
    val era = if (yy >= 0) yy / 400 else (yy - 399) / 400
    val yoe = yy - era * 400
    val mp = if (m > 2) m - 3 else m + 9
    val doy = (153 * mp + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097L + doe.toLong() - 719468L
}

/** 星期几：0=周日，1=周一 ... 6=周六 */
fun weekdayOf(year: Int, month: Int, day: Int): Int {
    val w = (daysFromCivil(year, month, day) + 4L) % 7L
    return (if (w < 0) w + 7L else w).toInt()
}

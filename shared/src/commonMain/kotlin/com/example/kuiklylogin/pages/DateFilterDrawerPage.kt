package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.directives.vfor
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.reactive.collection.ObservableList
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.reactive.handler.observableList
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.model.ApiSession
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes
import com.example.kuiklylogin.utils.daysInMonth
import com.example.kuiklylogin.utils.todayDateString
import com.example.kuiklylogin.utils.weekdayOf

private data class CalCell(
    val date: String,
    val day: Int,
    val col: Int,
    val row: Int,
    val selected: Boolean,
    val isToday: Boolean,
    val currentMonth: Boolean
)

/**
 * 日期筛选抽屉（与原工程 PlanDaySearchDialogFragment 对齐）：
 * 左侧 60 宽半透明遮罩（点击关闭）+ 右侧完整白色抽屉面板（left=60 到屏幕右缘），
 * 顶部标题 + 日期选择框 + 常驻内嵌月历 + 底部重置/确定，避免空白面板与左右灰边。
 */
@Page(AppRoutes.DATE_FILTER)
internal class DateFilterDrawerPage : BaseAppPager() {

    private var selectedDate by observable("")
    private var calYear by observable(2026)
    private var calMonth by observable(12)
    private var cells: ObservableList<CalCell> by observableList()

    private val today = todayDateString()
    private val weekDays = listOf("日", "一", "二", "三", "四", "五", "六")

    override fun created() {
        super.created()
        selectedDate = ApiSession.load(this).queryDate
        val base = selectedDate.ifBlank { today }
        val parts = base.split("-")
        if (parts.size == 3) {
            calYear = parts[0].toIntOrNull() ?: 2026
            calMonth = parts[1].toIntOrNull() ?: 12
        }
        rebuildCalendar()
    }

    /** 生成 6 行 × 7 列日历，包含上月/下月补位日期 */
    private fun rebuildCalendar() {
        val firstWeekday = weekdayOf(calYear, calMonth, 1)
        val startYear: Int
        val startMonth: Int
        if (calMonth == 1) {
            startYear = calYear - 1
            startMonth = 12
        } else {
            startYear = calYear
            startMonth = calMonth - 1
        }
        val prevDays = daysInMonth(startYear, startMonth)
        val currDays = daysInMonth(calYear, calMonth)
        val nextMonth = if (calMonth == 12) 1 else calMonth + 1
        val nextYear = if (calMonth == 12) calYear + 1 else calYear
        val next = mutableListOf<CalCell>()
        for (i in 0 until 42) {
            val offset = i - firstWeekday
            val y: Int
            val m: Int
            val d: Int
            val inCurrent: Boolean
            when {
                offset < 0 -> {
                    y = startYear; m = startMonth; d = prevDays + offset + 1; inCurrent = false
                }
                offset < currDays -> {
                    y = calYear; m = calMonth; d = offset + 1; inCurrent = true
                }
                else -> {
                    y = nextYear; m = nextMonth; d = offset - currDays + 1; inCurrent = false
                }
            }
            val date = "${y.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
            next.add(
                CalCell(
                    date = date,
                    day = d,
                    col = i % 7,
                    row = i / 7,
                    selected = date == selectedDate,
                    isToday = date == today,
                    currentMonth = inCurrent
                )
            )
        }
        cells.clear()
        cells.addAll(next)
    }

    private fun shiftMonth(delta: Int) {
        val total = calYear * 12 + (calMonth - 1) + delta
        calYear = total / 12
        calMonth = total % 12 + 1
        rebuildCalendar()
    }

    private fun pickDate(date: String) {
        selectedDate = date
        val parts = date.split("-")
        if (parts.size == 3) {
            calYear = parts[0].toIntOrNull() ?: calYear
            calMonth = parts[1].toIntOrNull() ?: calMonth
        }
        rebuildCalendar()
    }

    private fun close() {
        acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
    }

    override fun body(): ViewBuilder {
        val ctx = this
        // 抽屉宽度 = 屏宽 - 60；日历列宽随屏宽自适应
        val panelWidth = pagerData.pageViewWidth - 60f
        val cellStep = (panelWidth - 32f) / 7f
        return {
            attr {
                width(pagerData.pageViewWidth)
                height(pagerData.pageViewHeight)
                backgroundColor(AppColors.MASK)
                flexDirectionColumn()
            }

            // 左侧遮罩：点击关闭
            View {
                attr {
                    absolutePosition(left = 0f, top = 0f, right = 0f, bottom = 0f)
                    backgroundColor(AppColors.MASK)
                }
                event { click { ctx.close() } }
            }

            // 右侧抽屉面板：left=60 到屏幕右缘，无右侧灰边
            View {
                attr {
                    absolutePosition(left = 60f, top = 0f, right = 0f, bottom = 0f)
                    backgroundColor(AppColors.WHITE)
                }

                Text {
                    attr {
                        text("日期筛选")
                        fontSize(17f)
                        color(AppColors.TEXT_DARK)
                        absolutePosition(left = 16f, top = 28f)
                    }
                }
                Text {
                    attr {
                        text("×")
                        fontSize(22f)
                        color(AppColors.TEXT_SECONDARY)
                        absolutePosition(right = 16f, top = 22f)
                    }
                    event { click { ctx.close() } }
                }

                // 日期选择框
                View {
                    attr {
                        absolutePosition(left = 16f, top = 76f, right = 16f)
                        height(44f)
                        backgroundColor(AppColors.WHITE)
                        border(
                            Border(
                                1f / pagerData.density,
                                color = AppColors.LIGHT_BORDER,
                                lineStyle = BorderStyle.SOLID
                            )
                        )
                        borderRadius(8f)
                    }
                    Image {
                        attr {
                            src(AppIcons.CALENDAR)
                            size(18f, 18f)
                            absolutePosition(left = 12f, top = 13f)
                            resizeContain()
                        }
                    }
                    Text {
                        attr {
                            text(if (ctx.selectedDate.isEmpty()) "请选择日期" else ctx.selectedDate)
                            fontSize(14f)
                            color(if (ctx.selectedDate.isEmpty()) AppColors.TEXT_MUTED else AppColors.TEXT_DARK)
                            absolutePosition(left = 38f, top = 12f, right = 36f)
                            lines(1)
                        }
                    }
                    Text {
                        attr {
                            text("▾")
                            fontSize(14f)
                            color(AppColors.TEXT_MUTED)
                            absolutePosition(right = 12f, top = 12f)
                        }
                    }
                }

                // 常驻内嵌月历
                View {
                    attr {
                        absolutePosition(left = 16f, top = 136f, right = 16f)
                        height(318f)
                        backgroundColor(AppColors.WHITE)
                        border(
                            Border(
                                1f / pagerData.density,
                                color = AppColors.LIGHT_BORDER,
                                lineStyle = BorderStyle.SOLID
                            )
                        )
                        borderRadius(10f)
                    }

                    Text {
                        attr {
                            text("‹")
                            fontSize(22f)
                            color(AppColors.TEXT_SECONDARY)
                            absolutePosition(left = 10f, top = 4f)
                        }
                        event { click { ctx.shiftMonth(-1) } }
                    }
                    Text {
                        attr {
                            text("${ctx.calYear}年${ctx.calMonth.toString().padStart(2, '0')}月")
                            fontSize(14f)
                            color(AppColors.TEXT_DARK)
                            absolutePosition(left = 0f, top = 10f, right = 0f)
                            height(20f)
                            textAlignCenter()
                        }
                    }
                    Text {
                        attr {
                            text("›")
                            fontSize(22f)
                            color(AppColors.TEXT_SECONDARY)
                            absolutePosition(right = 10f, top = 4f)
                        }
                        event { click { ctx.shiftMonth(1) } }
                    }
                    Text {
                        attr {
                            text("今天")
                            fontSize(12f)
                            color(AppColors.ACCENT_BLUE)
                            absolutePosition(right = 42f, top = 12f)
                        }
                        event { click { ctx.pickDate(ctx.today) } }
                    }

                    // 星期行
                    for (c in 0 until 7) {
                        Text {
                            attr {
                                text(ctx.weekDays[c])
                                fontSize(11f)
                                color(AppColors.TEXT_MUTED)
                                absolutePosition(left = 16f + c * cellStep, top = 44f)
                                width(cellStep)
                                textAlignCenter()
                            }
                        }
                    }

                    // 日期网格
                    vfor({ ctx.cells }) { item ->
                        val cell = item as CalCell
                        View {
                            attr {
                                absolutePosition(
                                    left = 16f + cell.col * cellStep + (cellStep - 34f) / 2f,
                                    top = 72f + cell.row * 38f
                                )
                                size(34f, 34f)
                                borderRadius(17f)
                                if (cell.selected) {
                                    backgroundColor(AppColors.ACCENT_BLUE)
                                } else if (cell.isToday) {
                                    backgroundColor(AppColors.WHITE)
                                    border(
                                        Border(
                                            1.5f / pagerData.density,
                                            color = AppColors.ACCENT_BLUE,
                                            lineStyle = BorderStyle.SOLID
                                        )
                                    )
                                } else {
                                    backgroundColor(AppColors.WHITE)
                                }
                                allCenter()
                            }
                            event {
                                click {
                                    ctx.selectedDate = cell.date
                                    ctx.rebuildCalendar()
                                }
                            }
                            Text {
                                attr {
                                    text(cell.day.toString())
                                    fontSize(13f)
                                    color(
                                        when {
                                            cell.selected -> AppColors.WHITE
                                            !cell.currentMonth -> AppColors.TEXT_MUTED
                                            else -> AppColors.TEXT_DARK
                                        }
                                    )
                                    textAlignCenter()
                                }
                            }
                        }
                    }
                }

                // 底部重置 / 确定：距底部 32，适配不同屏高
                View {
                    attr {
                        absolutePosition(left = 16f, right = 16f, bottom = 32f)
                        flexDirectionRow()
                    }
                    View {
                        attr {
                            flex(1f)
                            height(42f)
                            marginRight(12f)
                            backgroundColor(AppColors.WHITE)
                            border(
                                Border(
                                    1f / pagerData.density,
                                    color = AppColors.ACCENT_BLUE,
                                    lineStyle = BorderStyle.SOLID
                                )
                            )
                            borderRadius(8f)
                            allCenter()
                        }
                        event {
                            click {
                                ctx.selectedDate = ""
                                ApiSession.saveQueryDate(ctx, "")
                                ctx.rebuildCalendar()
                            }
                        }
                        Text {
                            attr {
                                text("重置")
                                fontSize(15f)
                                color(AppColors.ACCENT_BLUE)
                                textAlignCenter()
                            }
                        }
                    }
                    View {
                        attr {
                            flex(1f)
                            height(42f)
                            borderRadius(8f)
                            backgroundColor(AppColors.ACCENT_BLUE)
                            allCenter()
                        }
                        event {
                            click {
                                ApiSession.saveQueryDate(ctx, ctx.selectedDate)
                                ctx.close()
                            }
                        }
                        Text {
                            attr {
                                text("确定")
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

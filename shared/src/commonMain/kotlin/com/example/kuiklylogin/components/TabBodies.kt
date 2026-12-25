package com.example.kuiklylogin.components

import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.base.attr.ImageUri
import com.tencent.kuikly.core.directives.vfor
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.reactive.collection.ObservableList
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.List
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.model.WorkOrderRow
import com.example.kuiklylogin.network.formatPlanTime
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons

val BOTTOM_TAB_TITLES = listOf("计划", "派工单", "问题库", "我的")
val BOTTOM_ACTIVE_ICONS = listOf(
    AppIcons.TAB_PLAN_ACTIVE,
    AppIcons.TAB_DISPATCH_ACTIVE,
    AppIcons.TAB_ISSUE_ACTIVE,
    AppIcons.TAB_MINE_ACTIVE
)
val BOTTOM_INACTIVE_ICONS = listOf(
    AppIcons.TAB_PLAN_INACTIVE,
    AppIcons.TAB_DISPATCH_INACTIVE,
    AppIcons.TAB_ISSUE_INACTIVE,
    AppIcons.TAB_MINE_INACTIVE
)

/** 底部 4 Tab 栏：同页内平滑切换，不压页面栈；选中态传入 lambda 保证响应式更新 */
fun ViewContainer<*, *>.AppBottomTabBar(selected: () -> Int, onSelect: (Int) -> Unit) {
    View {
        attr {
            width(getPager().pageData.pageViewWidth)
            height(48f)
            backgroundColor(AppColors.WHITE)
        }
        View {
            attr {
                absolutePosition(left = 0f, top = 0f, right = 0f)
                height(1f / getPager().pageData.density)
                backgroundColor(AppColors.DIVIDER)
            }
        }
        View {
            attr {
                absolutePosition(left = 0f, top = 1f, right = 0f, bottom = 0f)
                flexDirectionRow()
            }
            for (i in 0 until 4) {
                View {
                    attr {
                        flex(1f)
                        height(47f)
                    }
                    event { click { onSelect(i) } }
                    Image {
                        attr {
                            src(
                                if (selected() == i) BOTTOM_ACTIVE_ICONS[i]
                                else BOTTOM_INACTIVE_ICONS[i]
                            )
                            size(24f, 24f)
                            alignSelfCenter()
                            marginTop(6f)
                            resizeContain()
                        }
                    }
                    Text {
                        attr {
                            text(BOTTOM_TAB_TITLES[i])
                            fontSize(10f)
                            color(if (selected() == i) AppColors.ACCENT_BLUE else AppColors.TEXT_SECONDARY)
                            alignSelfCenter()
                            marginTop(2f)
                        }
                    }
                }
            }
        }
    }
}

/** 「派工单」Tab 内容：/workOrder/list 接口数据，响应式刷新 */
fun ViewContainer<*, *>.DispatchTabContent(
    rows: () -> ObservableList<WorkOrderRow>,
    hint: () -> String,
    onOpenDetail: (WorkOrderRow) -> Unit
) {
    Text {
        attr {
            text("派工单")
            fontSize(18f)
            color(AppColors.TEXT_DARK)
            marginLeft(16f)
            marginTop(14f)
        }
    }
    List {
        attr { flex(1f); backgroundColor(AppColors.PAGE_BG) }
        vif({ hint().isNotEmpty() }) {
            Text {
                attr {
                    text(hint())
                    fontSize(12f)
                    color(AppColors.TEXT_MUTED)
                    marginLeft(16f)
                    marginRight(16f)
                    marginTop(10f)
                }
            }
        }
        vfor({ rows() }) { item ->
            val row = item as WorkOrderRow
            View {
                attr {
                    marginLeft(16f)
                    marginRight(16f)
                    marginTop(12f)
                    height(112f)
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
                event { click { onOpenDetail(row) } }
                Text {
                    attr {
                        text(row.dispatchNo.ifBlank { "派工单" })
                        fontSize(15f)
                        color(AppColors.TEXT_DARK)
                        absolutePosition(left = 12f, top = 12f)
                    }
                }
                Text {
                    attr {
                        text("${row.workKind} · ${row.dispatchLevel}")
                        fontSize(12f)
                        color(AppColors.TEXT_SECONDARY)
                        absolutePosition(left = 12f, top = 40f)
                    }
                }
                Text {
                    attr {
                        text("工区：${row.workareaName}  ${row.workshopName}")
                        fontSize(12f)
                        color(AppColors.TEXT_SECONDARY)
                        absolutePosition(left = 12f, top = 62f)
                    }
                }
                Text {
                    attr {
                        text("计划：${row.taskSource}   时间：${formatPlanTime(row.timeBegin, row.timeEnd)}")
                        fontSize(11f)
                        color(AppColors.TEXT_MUTED)
                        absolutePosition(left = 12f, top = 84f)
                    }
                }
            }
        }
    }
}

/** 「问题库」Tab 内容（与原工程 ProblemFragment 一致：暂无业务数据） */
fun ViewContainer<*, *>.IssueTabContent() {
    Text {
        attr {
            text("问题库")
            fontSize(18f)
            color(AppColors.TEXT_DARK)
            marginLeft(16f)
            marginTop(16f)
        }
    }
    Text {
        attr {
            text("暂无问题记录")
            fontSize(13f)
            color(AppColors.TEXT_MUTED)
            marginLeft(16f)
            marginTop(24f)
        }
    }
    View { attr { flex(1f) } }
}

/** 「我的」Tab 内容：登录人信息 + 服务器设置入口（与原工程 MineFragment 对齐） */
fun ViewContainer<*, *>.MineTabContent(onOpenSettings: () -> Unit) {
    val session = com.example.kuiklylogin.model.ApiSession.load(
        getPager() as com.tencent.kuikly.core.pager.Pager
    )
    Text {
        attr {
            text("我的")
            fontSize(18f)
            color(AppColors.TEXT_DARK)
            marginLeft(16f)
            marginTop(16f)
        }
    }
    View {
        attr {
            marginLeft(16f)
            marginRight(16f)
            marginTop(16f)
            height(76f)
            backgroundColor(AppColors.WHITE)
            border(
                Border(
                    1f / getPager().pageData.density,
                    color = AppColors.CARD_BORDER,
                    lineStyle = BorderStyle.SOLID
                )
            )
            borderRadius(12f)
            flexDirectionRow()
            alignItemsCenter()
        }
        View {
            attr {
                size(48f, 48f)
                borderRadius(24f)
                backgroundColor(AppColors.ACCENT_BLUE.opacity(0.12f))
                marginLeft(14f)
                allCenter()
            }
            Text {
                attr {
                    text(session.userName.take(1).ifBlank { "电" })
                    width(48f)
                    fontSize(20f)
                    color(AppColors.ACCENT_BLUE)
                    textAlignCenter()
                    lines(1)
                }
            }
            View {
                attr {
                    flex(1f)
                    marginLeft(12f)
                    marginRight(14f)
                    flexDirectionColumn()
                }
                Text {
                    attr {
                        text(session.userName)
                        fontSize(15f)
                        color(AppColors.TEXT_DARK)
                        lines(1)
                        textOverFlowTail()
                    }
                }
                Text {
                    attr {
                        text(session.deptName)
                        fontSize(11f)
                        color(AppColors.TEXT_MUTED)
                        marginTop(4f)
                        lines(1)
                        textOverFlowTail()
                    }
                }
            }
        }
    }
    View {
        attr {
            marginLeft(16f)
            marginRight(16f)
            marginTop(20f)
            height(64f)
            backgroundColor(AppColors.WHITE)
            border(
                Border(
                    1f / getPager().pageData.density,
                    color = AppColors.CARD_BORDER,
                    lineStyle = BorderStyle.SOLID
                )
            )
            borderRadius(12f)
            flexDirectionRow()
        }
        event { click { onOpenSettings() } }
        Text {
            attr {
                text("服务器设置")
                fontSize(15f)
                color(AppColors.TEXT_DARK)
                marginLeft(14f)
                marginTop(11f)
            }
        }
        Text {
            attr {
                text("配置 IP 与端口 · 设置页内摇一摇测连接")
                fontSize(11f)
                color(AppColors.TEXT_MUTED)
                absolutePosition(left = 14f, top = 37f)
            }
        }
        Text {
            attr {
                text("›")
                fontSize(20f)
                color(AppColors.TEXT_MUTED)
                absolutePosition(right = 16f, top = 18f)
            }
        }
    }
    View { attr { flex(1f) } }
}

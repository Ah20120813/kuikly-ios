package com.example.kuiklylogin.components

import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.Input
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons

/** 选人 / 选部门页通用搜索框（328x40 @16,84） */
fun ViewContainer<*, *>.PickerSearchBox(placeholder: String, onTextChange: (String) -> Unit) {
    View {
        attr {
            absolutePosition(left = 16f, top = 84f)
            size(328f, 40f)
            backgroundColor(AppColors.WHITE)
            border(
                Border(
                    1f / getPager().pageData.density,
                    color = AppColors.LIGHT_BORDER,
                    lineStyle = BorderStyle.SOLID
                )
            )
            borderRadius(8f)
        }
        Image {
            attr {
                src(AppIcons.SEARCH)
                size(16f, 16f)
                absolutePosition(left = 12f, top = 12f)
                resizeContain()
            }
        }
        Input {
            attr {
                absolutePosition(left = 38f, top = 10f)
                size(276f, 20f)
                fontSize(13f)
                color(AppColors.TEXT_DARK)
                placeholder(placeholder)
                placeholderColor(AppColors.TEXT_MUTED)
            }
            event { textDidChange { onTextChange(it.text) } }
        }
    }
}

/** 18x18 圆形勾选框 */
fun ViewContainer<*, *>.CheckCircle(selected: Boolean, left: Float, top: Float, onClick: () -> Unit) {
    View {
        attr {
            absolutePosition(left = left, top = top)
            size(18f, 18f)
            borderRadius(9f)
            backgroundColor(if (selected) AppColors.ACCENT_BLUE else AppColors.WHITE)
            if (!selected) {
                border(
                    Border(
                        1f / getPager().pageData.density,
                        color = AppColors.TEXT_MUTED,
                        lineStyle = BorderStyle.SOLID
                    )
                )
            }
            allCenter()
        }
        event { click { onClick() } }
        vif({ selected }) {
            Text {
                attr {
                    text("✓")
                    fontSize(11f)
                    color(AppColors.WHITE)
                    textAlignCenter()
                }
            }
        }
    }
}

/** 「已选 X 人 / 需选 Y 人」提示行（颜色分段，选中数响应式更新） */
fun ViewContainer<*, *>.SelectionHint(
    selectedCount: () -> Int,
    requiredCount: Int,
    unit: String,
    top: Float = 132f
) {
    Text {
        attr {
            text("已选 ")
            fontSize(13f)
            color(AppColors.TEXT_DARK)
            absolutePosition(left = 16f, top = top)
        }
    }
    Text {
        attr {
            text("${selectedCount()}")
            fontSize(13f)
            color(AppColors.ACCENT_BLUE)
            absolutePosition(left = 48f, top = top)
        }
    }
    Text {
        attr {
            text(" $unit / 需选 ")
            fontSize(13f)
            color(AppColors.TEXT_DARK)
            absolutePosition(left = 58f, top = top)
        }
    }
    Text {
        attr {
            text("$requiredCount")
            fontSize(13f)
            color(AppColors.ACCENT_BLUE)
            absolutePosition(left = 138f, top = top)
        }
    }
    Text {
        attr {
            text(" $unit")
            fontSize(13f)
            color(AppColors.TEXT_DARK)
            absolutePosition(left = 148f, top = top)
        }
    }
}

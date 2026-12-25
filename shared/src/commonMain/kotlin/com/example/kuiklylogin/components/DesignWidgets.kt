package com.example.kuiklylogin.components

import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.Color
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.base.attr.ImageUri
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.Input
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.model.PlanStatusStyle
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons

/**
 * 系统状态栏占位：设计稿里的 12:30 / 信号 / 电池是静态占位图，
 * 真机上由三端系统状态栏绘制，这里只让出 statusBarHeight 高度并铺底色。
 * 宿主需把蓝底页面的状态栏文字设为浅色，白底页面设为深色。
 */
fun ViewContainer<*, *>.SystemStatusBarSpacer(background: Color) {
    View {
        attr {
            height(getPager().pageData.statusBarHeight)
            backgroundColor(background)
        }
    }
}

/** 设计稿中的 80x80 圆角白色应用图标占位（保留兼容） */
fun ViewContainer<*, *>.AppIconPlaceholder() {
    View {
        attr {
            size(80f, 80f)
            borderRadius(16f)
            backgroundColor(AppColors.WHITE)
        }
        Image {
            attr {
                src(AppIcons.APP_LOGO)
                size(72f, 72f)
                alignSelfCenter()
                resizeContain()
            }
        }
    }
}

/** 登录页铁路电务 Logo + 应用名 */
fun ViewContainer<*, *>.RailLoginLogo() {
    View {
        attr {
            width(getPager().pageData.pageViewWidth)
            height(126f)
            flexDirectionColumn()
            allCenter()
        }
        Image {
            attr {
                src(AppIcons.APP_LOGO)
                size(88f, 88f)
                resizeContain()
            }
        }
        Text {
            attr {
                text("电务管理")
                fontSize(20f)
                color(AppColors.WHITE)
                marginTop(8f)
                textAlignCenter()
            }
        }
    }
}

/** 半透明输入框（账号 / 密码） */
fun ViewContainer<*, *>.GlassInput(
    placeholder: String,
    isPassword: Boolean = false,
    bottomMargin: Float = 0f,
    onTextChange: (String) -> Unit
) {
    View {
        attr {
            marginLeft(32f)
            marginRight(32f)
            marginBottom(bottomMargin)
            height(44f)
            backgroundColor(AppColors.GLASS_FILL)
            border(
                Border(
                    1f / getPager().pageData.density,
                    color = AppColors.GLASS_BORDER,
                    lineStyle = BorderStyle.SOLID
                )
            )
            borderRadius(8f)
            flexDirectionRow()
        }
        Input {
            attr {
                flex(1f)
                marginLeft(12f)
                marginRight(12f)
                fontSize(14f)
                color(AppColors.WHITE)
                placeholder(placeholder)
                placeholderColor(AppColors.GLASS_HINT)
                if (isPassword) {
                    keyboardTypePassword()
                }
            }
            event {
                textDidChange { onTextChange(it.text) }
            }
        }
    }
}

/** 计划卡片内的「标签 + 内容」行 */
fun ViewContainer<*, *>.InfoRow(label: String, value: String, top: Float) {
    Text {
        attr {
            text(label)
            fontSize(11f)
            color(AppColors.TEXT_MUTED)
            absolutePosition(left = 12f, top = top)
            textAlignLeft()
        }
    }
    Text {
        attr {
            text(value)
            fontSize(12f)
            color(AppColors.TEXT_SECONDARY)
            absolutePosition(left = 44f, top = top, right = 12f)
            textAlignLeft()
            lines(1)
            textOverFlowTail()
        }
    }
}

/** 白底页面通用深色标题栏（高 48，返回图标 24x24 @16,12，标题居中 160 宽） */
fun ViewContainer<*, *>.DarkTitleBar(
    title: () -> String,
    backIcon: ImageUri,
    titleSize: Float = 18f,
    onBack: () -> Unit
) {
    View {
        attr {
            width(getPager().pageData.pageViewWidth)
            height(48f)
            backgroundColor(AppColors.WHITE)
        }
        Image {
            attr {
                src(backIcon)
                size(24f, 24f)
                absolutePosition(left = 16f, top = 12f)
                resizeContain()
            }
            event { click { onBack() } }
        }
        Text {
            attr {
                text(title())
                fontSize(titleSize)
                color(AppColors.TEXT_DARK)
                absolutePosition(left = 0f, top = 12f, right = 0f)
                height(24f)
                textAlignCenter()
            }
        }
    }
}

/**
 * 估算文本渲染宽度：中文/全角按字号 1.02 倍，ASCII 按 0.58 倍，
 * 外加左右内边距。用于胶囊按文案自动拉长，避免长审核状态被截断或挤出。
 */
fun estimateTextWidth(text: String, fontSize: Float, padding: Float = 14f): Float {
    var width = 0f
    for (ch in text) {
        width += if (ch.code > 0x2E7F) fontSize * 1.12f else fontSize * 0.62f
    }
    return width + padding * 2f
}

/**
 * 接口反馈条：审批成功/失败时给明确可见提示，避免点击后「没反应」。
 * 传入 lambda 而非字符串快照，保证 observable 变化后由 vif 响应式重建。
 */
fun ViewContainer<*, *>.FeedbackBanner(
    message: () -> String,
    isError: () -> Boolean,
    top: Float
) {
    vif({ message().isNotBlank() }) {
        View {
            attr {
                absolutePosition(left = 16f, top = top, right = 16f)
                minHeight(36f)
                paddingLeft(12f)
                paddingRight(12f)
                paddingTop(8f)
                paddingBottom(8f)
                borderRadius(8f)
                backgroundColor(if (isError()) AppColors.TAG_REJECTED_BG else AppColors.TAG_PASSED_BG)
            }
            Text {
                attr {
                    text(message())
                    fontSize(12f)
                    color(if (isError()) AppColors.TAG_REJECTED_TEXT else AppColors.TAG_PASSED_TEXT)
                    textAlignLeft()
                    lines(2)
                }
            }
        }
    }
}

/** 1 物理像素分隔线 */
fun ViewContainer<*, *>.Hairline(top: Float, color: Color = AppColors.DIVIDER) {
    View {
        attr {
            absolutePosition(left = 0f, top = top, right = 0f)
            height(1f / getPager().pageData.density)
            backgroundColor(color)
        }
    }
}

/**
 * 计划卡片状态胶囊（默认 52x20，长状态文案按真实字宽自动拉长，保持右边缘与 Pixso 对齐）
 * [left] 为默认左边界，[width] 为默认宽度，胶囊右边缘固定为 left + width，
 * 并根据文案宽度向左扩展；最长也不越过页面左边距 8f。
 */
fun ViewContainer<*, *>.StatusPill(
    text: String,
    style: PlanStatusStyle,
    left: Float,
    top: Float,
    width: Float = 52f,
    height: Float = 20f,
    fontSize: Float = 11f,
    rightMargin: Float? = null
) {
    val needed = estimateTextWidth(text, fontSize, padding = 10f)
    val maxPillWidth = getPager().pageData.pageViewWidth - 64f
    val pillWidth = minOf(maxPillWidth, maxOf(width, needed))
    View {
        attr {
            if (rightMargin != null) {
                absolutePosition(right = rightMargin, top = top)
            } else {
                val right = left + width
                val capped = minOf(right - 8f, pillWidth)
                absolutePosition(left = right - capped, top = top)
            }
            size(pillWidth, height)
            borderRadius(height / 2f)
            backgroundColor(style.bg)
            allCenter()
        }
        Text {
            attr {
                text(text)
                width(pillWidth - 4f)
                fontSize(fontSize)
                color(style.text)
                textAlignCenter()
                lines(1)
                textOverFlowTail()
            }
        }
    }
}

/**
 * 流式布局内的状态胶囊（不使用 absolutePosition，避免与相邻文本堆叠）。
 * 按文案宽度自动拉长，超出最大宽度时省略。
 */
fun ViewContainer<*, *>.InlineStatusPill(
    text: String,
    style: PlanStatusStyle,
    maxWidth: Float = 220f,
    fontSize: Float = 11f
) {
    val needed = estimateTextWidth(text, fontSize, padding = 10f)
    val pillWidth = minOf(maxWidth, maxOf(52f, needed))
    View {
        attr {
            size(pillWidth, 20f)
            borderRadius(10f)
            backgroundColor(style.bg)
            allCenter()
        }
        Text {
            attr {
                text(text)
                width(pillWidth - 4f)
                fontSize(fontSize)
                color(style.text)
                textAlignCenter()
                lines(1)
                textOverFlowTail()
            }
        }
    }
}

/** 主操作按钮（白字圆角 8） */
fun ViewContainer<*, *>.ActionButton(
    text: String,
    left: Float,
    top: Float,
    width: Float,
    height: Float = 40f,
    bg: Color = AppColors.ACCENT_BLUE,
    textSize: Float = 16f,
    onClick: () -> Unit
) {
    View {
        attr {
            absolutePosition(left = left, top = top)
            size(width, height)
            borderRadius(8f)
            backgroundColor(bg)
            allCenter()
        }
        event { click { onClick() } }
        Text {
            attr {
                text(text)
                fontSize(textSize)
                color(AppColors.WHITE)
                textAlignCenter()
            }
        }
    }
}

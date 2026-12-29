package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.timer.clearTimeout
import com.tencent.kuikly.core.timer.setTimeout
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 铁路电务管理启动页：
 * 蓝底 + 铁路信号盾 Logo + 应用名「电务管理」+ 钢轨装饰；
 * 3 秒后自动跳转登录入口，也可点击右上方「跳过」胶囊或页面任意处立即进入。
 */
@Page(AppRoutes.SPLASH)
internal class SplashPage : BaseAppPager() {

    companion object {
        private const val AUTO_JUMP_DELAY_MS = 3000
    }

    private var navigated = false
    private var timerRef: String = ""

    override fun created() {
        super.created()
        timerRef = setTimeout(AUTO_JUMP_DELAY_MS) {
            enterLoginEntry()
        }
    }

    /** 跳转去重：自动跳转、跳过胶囊、点击页面任意处只会执行一次 */
    private fun enterLoginEntry() {
        if (navigated) return
        navigated = true
        if (timerRef.isNotEmpty()) {
            clearTimeout(timerRef)
            timerRef = ""
        }
        acquireModule<RouterModule>(RouterModule.MODULE_NAME)
            .openPage(AppRoutes.LOGIN_ENTRY)
    }

    override fun body(): ViewBuilder {
        val ctx = this
        return {
            attr {
                width(pagerData.pageViewWidth)
                height(pagerData.pageViewHeight)
                backgroundColor(AppColors.PRIMARY_BLUE)
                flexDirectionColumn()
            }

            SystemStatusBarSpacer(AppColors.PRIMARY_BLUE)

            // 右上方「跳过」胶囊：半透明白底 + 蓝字，点击立即进入登录入口
            View {
                attr {
                    absolutePosition(right = 20f, top = pagerData.statusBarHeight + 12f)
                    size(64f, 30f)
                    borderRadius(15f)
                    backgroundColor(AppColors.WHITE.opacity(0.22f))
                    allCenter()
                }
                event { click { ctx.enterLoginEntry() } }
                Text {
                    attr {
                        text("跳过")
                        fontSize(13f)
                        color(AppColors.WHITE)
                        textAlignCenter()
                    }
                }
            }

            View {
                attr {
                    flex(1f)
                    width(pagerData.pageViewWidth)
                }
                event {
                    click { ctx.enterLoginEntry() }
                }

                // 顶部铁路信号徽标
                Image {
                    attr {
                        src(AppIcons.APP_LOGO_LARGE)
                        size(120f, 120f)
                        absolutePosition(
                            left = (pagerData.pageViewWidth - 120f) / 2f,
                            top = 155f
                        )
                        resizeContain()
                    }
                }

                Text {
                    attr {
                        text("电务管理")
                        fontSize(28f)
                        color(AppColors.WHITE)
                        absolutePosition(left = 0f, top = 300f, right = 0f)
                        height(40f)
                        textAlignCenter()
                    }
                }

                Text {
                    attr {
                        text("铁路电务安全生产管理系统")
                        fontSize(13f)
                        color(AppColors.SPLASH_VERSION)
                        absolutePosition(left = 0f, top = 344f, right = 0f)
                        height(22f)
                        textAlignCenter()
                    }
                }

                // 钢轨装饰线
                View {
                    attr {
                        absolutePosition(left = 96f, top = 396f)
                        size(168f, 1.5f)
                        backgroundColor(AppColors.SPLASH_VERSION)
                    }
                }
                for (i in 0 until 6) {
                    View {
                        attr {
                            absolutePosition(left = 108f + i * 28f, top = 396f)
                            size(10f, 1.5f)
                            backgroundColor(AppColors.PRIMARY_BLUE)
                        }
                    }
                }
                Text {
                    attr {
                        text("信号 · 调度 · 作业管控")
                        fontSize(11f)
                        color(AppColors.SPLASH_VERSION)
                        absolutePosition(left = 0f, top = 410f, right = 0f)
                        height(20f)
                        textAlignCenter()
                    }
                }

                Text {
                    attr {
                        text("3 秒后自动进入 · 点击任意处跳过")
                        fontSize(11f)
                        color(AppColors.SPLASH_VERSION)
                        absolutePosition(left = 0f, top = pagerData.pageViewHeight - 92f, right = 0f)
                        height(18f)
                        textAlignCenter()
                    }
                }

                Text {
                    attr {
                        text("v2.0.0")
                        fontSize(11f)
                        color(AppColors.SPLASH_VERSION)
                        absolutePosition(left = 0f, top = pagerData.pageViewHeight - 68f, right = 0f)
                        height(18f)
                        textAlignCenter()
                    }
                }
            }
        }
    }
}

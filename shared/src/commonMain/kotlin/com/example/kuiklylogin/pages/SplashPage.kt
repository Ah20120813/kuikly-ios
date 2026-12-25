package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 铁路电务管理启动页：
 * 蓝底 + 铁路信号盾 Logo + 应用名「电务管理」+ 钢轨装饰，点击任意处进入登录入口。
 */
@Page(AppRoutes.SPLASH)
internal class SplashPage : BaseAppPager() {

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

            View {
                attr {
                    flex(1f)
                    width(pagerData.pageViewWidth)
                }
                event {
                    click {
                        ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                            .openPage(AppRoutes.LOGIN_ENTRY)
                    }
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

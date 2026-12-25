package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.pager.Pager
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.RailLoginLogo
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.UserPermissions
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 设计稿节点 5:13「登录」
 * 360x640：蓝底 + 应用图标占位 + 账号密码登录 / 一键登录 两个按钮
 * 原型跳转：账号密码登录 -> PasswordLogin(5:27)，一键登录 -> Plan(5:44)
 */
@Page(AppRoutes.LOGIN_ENTRY)
internal class LoginEntryPage : BaseAppPager() {

    override fun body(): ViewBuilder {
        val ctx = this
        val statusBarHeight = pagerData.statusBarHeight
        return {
            attr {
                width(pagerData.pageViewWidth)
                backgroundColor(AppColors.PRIMARY_BLUE)
                flexDirectionColumn()
            }

            SystemStatusBarSpacer(AppColors.PRIMARY_BLUE)

            // 图标距屏幕顶部 122（设计稿 24 + 98 = 122）
            View {
                attr {
                    height(maxOf(0f, 122f - statusBarHeight))
                }
            }

            View {
                attr {
                    width(pagerData.pageViewWidth)
                    height(126f)
                    allCenter()
                }
                RailLoginLogo()
            }

            View {
                attr {
                    flex(1f)
                }
            }

            // 底部按钮区：距底 32，两个按钮高 40、间距 20
            View {
                attr {
                    marginBottom(32f)
                }

                View {
                    attr {
                        marginLeft(32f)
                        marginRight(32f)
                        marginBottom(20f)
                        height(40f)
                        backgroundColor(AppColors.GLASS_FILL)
                        border(
                            Border(
                                1f / pagerData.density,
                                color = AppColors.GLASS_BORDER,
                                lineStyle = BorderStyle.SOLID
                            )
                        )
                        borderRadius(8f)
                        allCenter()
                    }
                    event {
                        click {
                            ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                                .openPage(AppRoutes.PASSWORD_LOGIN)
                        }
                    }
                    Text {
                        attr {
                            text("账号密码登录")
                            fontSize(16f)
                            color(AppColors.WHITE)
                            textAlignCenter()
                        }
                    }
                }

                View {
                    attr {
                        marginLeft(32f)
                        marginRight(32f)
                        height(40f)
                        backgroundColor(AppColors.WHITE)
                        borderRadius(8f)
                        allCenter()
                    }
                    event {
                        click {
                            // 一键登录：接入运营商一键登录 SDK 后，成功回调里保存 permissions 并跳转主页面
                            UserPermissions.save(ctx, UserPermissions.DEFAULT_PERMISSIONS)
                            ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                                .openPage(AppRoutes.PLAN)
                        }
                    }
                    Text {
                        attr {
                            text("一键登录")
                            fontSize(16f)
                            color(AppColors.ACCENT_BLUE)
                            textAlignCenter()
                        }
                    }
                }
            }
        }
    }
}

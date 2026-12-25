package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.GlassInput
import com.example.kuiklylogin.components.RailLoginLogo
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.ApiSession
import com.example.kuiklylogin.model.UserPermissions
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 账号密码登录页：保留原工程两个演示账号与对应权限、部门信息，
 * 登录成功后写入 ApiSession 与 login_permissions，供审批与详情接口使用。
 */
@Page(AppRoutes.PASSWORD_LOGIN)
internal class PasswordLoginPage : BaseAppPager() {

    private var username by observable("")
    private var password by observable("")
    private var feedback by observable("")

    private fun doLogin() {
        val account = username.trim()
        val pwd = password.trim()
        // 与原工程 LoginActivity 演示账号保持一致；接入正式登录接口后替换为回调
        val session: ApiSession? = when {
            account == "wangpeng3" && pwd == "123456" -> ApiSession(
                userId = "1986682408917700610",
                userName = "王鹏3",
                deptId = "1846826166061654017",
                deptName = "兰州西信号工区",
                infoDeptId = "1846826166061654017",
                infoDeptName = "兰州西信号工区"
            ).also { UserPermissions.save(this, listOf("")) }
            account == "wangtianzhen" && pwd == "123456" -> ApiSession(
                userId = "1849999968591392941",
                userName = "王天祯",
                deptId = "1846736652353953794",
                deptName = "兰州电务段",
                infoDeptId = "1846826166061654017",
                infoDeptName = "兰州西信号工区"
            ).also { UserPermissions.save(this, listOf(UserPermissions.EXAMINE)) }
            else -> null
        }
        if (session == null) {
            feedback = "用户名或密码错误（演示账号：wangpeng3 / wangtianzhen，密码 123456）"
            return
        }
        feedback = ""
        ApiSession.save(this, session)
        acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage(AppRoutes.PLAN)
    }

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

            View {
                attr {
                    width(pagerData.pageViewWidth)
                    height(48f)
                }
                Image {
                    attr {
                        src(AppIcons.BACK_LIGHT)
                        size(24f, 24f)
                        absolutePosition(left = 16f, top = 12f)
                        resizeContain()
                    }
                    event {
                        click {
                            ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
                        }
                    }
                }
            }

            View {
                attr {
                    height(maxOf(0f, 122f - statusBarHeight - 48f))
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

            View {
                attr {
                    marginBottom(32f)
                }

                GlassInput(
                    placeholder = "请输入用户名",
                    bottomMargin = 16f
                ) { ctx.username = it }

                GlassInput(
                    placeholder = "请输入密码",
                    isPassword = true,
                    bottomMargin = 8f
                ) { ctx.password = it }

                vif({ ctx.feedback.isNotEmpty() }) {
                    Text {
                        attr {
                            text(ctx.feedback)
                            fontSize(11f)
                            color(AppColors.WHITE)
                            marginLeft(32f)
                            marginRight(32f)
                            marginBottom(12f)
                            lines(2)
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
                    event { click { ctx.doLogin() } }
                    Text {
                        attr {
                            text("登录")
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

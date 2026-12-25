package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Border
import com.tencent.kuikly.core.base.BorderStyle
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.views.Image
import com.tencent.kuikly.core.views.Input
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.example.kuiklylogin.components.ActionButton
import com.example.kuiklylogin.components.DarkTitleBar
import com.example.kuiklylogin.components.SystemStatusBarSpacer
import com.example.kuiklylogin.model.ServerConfig
import com.example.kuiklylogin.module.ShakeModule
import com.example.kuiklylogin.network.ApiClient
import com.example.kuiklylogin.network.ApiResult
import com.example.kuiklylogin.theme.AppColors
import com.example.kuiklylogin.theme.AppIcons
import com.example.kuiklylogin.theme.AppRoutes

/**
 * 服务器设置页（对应「我的 → 服务器设置」）。
 * 维护后端服务 IP / 端口，持久化到 SharedPreferences，供 ApiClient 使用。
 * 摇一摇仅在本页生效：打开设置页后摇动手机可快速触发「测试连接」，
 * 离开本页即停止传感器监听，其他页面不会响应摇一摇。
 */
@Page(AppRoutes.SETTINGS)
internal class SettingsPage : BaseAppPager() {

    private var host by observable(ServerConfig.DEFAULT_HOST)
    private var port by observable(ServerConfig.DEFAULT_PORT.toString())
    private var statusMessage by observable("")
    private var statusOk by observable(true)
    private var shakeStarted = false
    private lateinit var apiClient: ApiClient

    override fun created() {
        super.created()
        apiClient = ApiClient(this)
        host = apiClient.config.host
        port = apiClient.config.port.toString()
        statusMessage = "当前地址：${apiClient.config.baseUrl}"
        acquireModule<ShakeModule>(ShakeModule.MODULE_NAME).startShake {
            statusOk = true
            statusMessage = "摇一摇触发：正在测试连接 ..."
            testConnection()
        }
        shakeStarted = true
    }

    override fun createExternalModules(): Map<String, Module>? =
        mapOf(ShakeModule.MODULE_NAME to ShakeModule())

    override fun onDestroyPager() {
        if (shakeStarted) {
            getModule<ShakeModule>(ShakeModule.MODULE_NAME)?.stopShake()
        }
        super.onDestroyPager()
    }

    private fun currentConfig(): ServerConfig? {
        val portValue = port.trim().toIntOrNull()
        if (host.trim().isEmpty()) {
            statusOk = false
            statusMessage = "请输入服务器 IP 或域名"
            return null
        }
        if (host.contains("://") || host.contains("/") || host.contains(" ")) {
            statusOk = false
            statusMessage = "请只填写 IP 或域名，不要带 http:// 或路径"
            return null
        }
        if (portValue == null || portValue !in 1..65535) {
            statusOk = false
            statusMessage = "端口须为 1 ~ 65535 的整数"
            return null
        }
        return ServerConfig(host.trim(), portValue)
    }

    private fun saveConfig() {
        val cfg = currentConfig() ?: return
        apiClient.updateConfig(cfg)
        statusOk = true
        statusMessage = "已保存：${cfg.baseUrl}"
    }

    private fun testConnection() {
        val cfg = currentConfig() ?: return
        apiClient.updateConfig(cfg)
        statusMessage = "正在连接 ${cfg.baseUrl} ..."
        apiClient.testConnection { result ->
            when (result) {
                is ApiResult.Success -> {
                    statusOk = true
                    statusMessage = "连接成功（HTTP ${result.statusCode ?: 200}）"
                }
                is ApiResult.Failure -> {
                    statusOk = false
                    statusMessage = "连接失败：${result.message}"
                }
            }
        }
    }

    private fun resetDefault() {
        val cfg = ServerConfig.DEFAULT
        host = cfg.host
        port = cfg.port.toString()
        apiClient.updateConfig(cfg)
        statusOk = true
        statusMessage = "已恢复默认：${cfg.baseUrl}"
    }

    override fun body(): ViewBuilder {
        val ctx = this
        return {
            attr {
                backgroundColor(AppColors.PAGE_BG)
                flexDirectionColumn()
            }

            SystemStatusBarSpacer(AppColors.PAGE_BG)
            DarkTitleBar(
                title = { "服务器设置" },
                backIcon = AppIcons.BACK_DARK_PICKER,
                titleSize = 16f
            ) {
                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
            }
            View {
                attr {
                    width(pagerData.pageViewWidth)
                    height(1f / pagerData.density)
                    backgroundColor(AppColors.DIVIDER)
                }
            }

            Text {
                attr {
                    text("服务器 IP / 域名")
                    fontSize(13f)
                    color(AppColors.TEXT_SECONDARY)
                    marginLeft(16f)
                    marginTop(24f)
                }
            }
            View {
                attr {
                    marginLeft(16f)
                    marginRight(16f)
                    marginTop(8f)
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
                Input {
                    attr {
                        flex(1f)
                        marginLeft(12f)
                        marginRight(12f)
                        fontSize(14f)
                        color(AppColors.TEXT_DARK)
                        text(ctx.host)
                        placeholder("例如 192.168.1.100")
                        placeholderColor(AppColors.TEXT_MUTED)
                        returnKeyTypeNext()
                    }
                    event {
                        textDidChange { ctx.host = it.text }
                    }
                }
            }

            Text {
                attr {
                    text("端口")
                    fontSize(13f)
                    color(AppColors.TEXT_SECONDARY)
                    marginLeft(16f)
                    marginTop(18f)
                }
            }
            View {
                attr {
                    marginLeft(16f)
                    marginRight(16f)
                    marginTop(8f)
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
                Input {
                    attr {
                        flex(1f)
                        marginLeft(12f)
                        marginRight(12f)
                        fontSize(14f)
                        color(AppColors.TEXT_DARK)
                        text(ctx.port)
                        placeholder("例如 8080")
                        placeholderColor(AppColors.TEXT_MUTED)
                        keyboardTypeNumber()
                        returnKeyTypeDone()
                    }
                    event {
                        textDidChange { ctx.port = it.text }
                    }
                }
            }

            View {
                attr {
                    marginLeft(16f)
                    marginRight(16f)
                    marginTop(16f)
                    height(44f)
                }
                ActionButton("保存设置", 0f, 2f, 156f, 40f) { ctx.saveConfig() }
                ActionButton("测试连接", 172f, 2f, 156f, 40f, AppColors.GREEN) {
                    ctx.testConnection()
                }
            }

            Text {
                attr {
                    text(ctx.statusMessage)
                    fontSize(12f)
                    color(if (ctx.statusOk) AppColors.TEXT_SECONDARY else AppColors.RED)
                    marginLeft(16f)
                    marginRight(16f)
                    marginTop(10f)
                }
            }

            View {
                attr {
                    marginLeft(16f)
                    marginTop(14f)
                    height(24f)
                }
                event { click { ctx.resetDefault() } }
                Text {
                    attr {
                        text("恢复默认设置")
                        fontSize(12f)
                        color(AppColors.ACCENT_BLUE)
                    }
                }
            }

            View {
                attr {
                    flex(1f)
                }
            }

            View {
                attr {
                    marginLeft(16f)
                    marginRight(16f)
                    marginBottom(28f)
                    backgroundColor(AppColors.CONTROL_BG)
                    borderRadius(8f)
                    flexDirectionRow()
                }
                Image {
                    attr {
                        src(AppIcons.CALENDAR)
                        size(16f, 16f)
                        marginLeft(12f)
                        marginTop(12f)
                        marginRight(8f)
                        resizeContain()
                    }
                }
                Text {
                    attr {
                        flex(1f)
                        text("仅在本设置页内摇一摇生效，可快速测试连接；其他页面不响应摇一摇")
                        fontSize(12f)
                        color(AppColors.TEXT_SECONDARY)
                        marginTop(10f)
                        marginRight(12f)
                        marginBottom(10f)
                    }
                }
            }
        }
    }
}

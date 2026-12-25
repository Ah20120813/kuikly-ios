package com.example.kuiklylogin.model

import com.tencent.kuikly.core.module.SharedPreferencesModule
import com.tencent.kuikly.core.pager.Pager

/**
 * 后端服务地址配置（由「服务器设置」页维护，摇一摇可进入）。
 * 持久化使用 Kuikly 内置 SharedPreferencesModule，三端均支持。
 */
data class ServerConfig(
    val host: String = DEFAULT_HOST,
    val port: Int = DEFAULT_PORT,
    val scheme: String = "http"
) {
    val baseUrl: String
        get() = "$scheme://${host.trim()}:$port"

    val isHostValid: Boolean
        get() = host.trim().isNotEmpty() &&
            !host.contains("://") &&
            !host.contains("/") &&
            !host.contains(" ")

    val isPortValid: Boolean
        get() = port in 1..65535

    val isValid: Boolean
        get() = isHostValid && isPortValid

    companion object {
        const val DEFAULT_HOST = "127.0.0.1"
        const val DEFAULT_PORT = 8080

        const val KEY_HOST = "server_host"
        const val KEY_PORT = "server_port"

        val DEFAULT = ServerConfig()

        fun load(pager: Pager): ServerConfig {
            val sp = pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)
            val host = sp.getString(KEY_HOST).ifBlank { DEFAULT_HOST }
            val port = sp.getInt(KEY_PORT) ?: DEFAULT_PORT
            return ServerConfig(host, port)
        }

        fun save(pager: Pager, config: ServerConfig) {
            val sp = pager.acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)
            sp.setString(KEY_HOST, config.host.trim())
            sp.setInt(KEY_PORT, config.port)
        }
    }
}

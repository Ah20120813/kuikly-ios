package com.example.kuiklylogin.network

import com.tencent.kuikly.core.module.NetworkModule
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import com.tencent.kuikly.core.pager.Pager
import com.example.kuiklylogin.model.ServerConfig

/** 统一接口返回，data 为 {} 表示无业务体的成功响应 */
sealed class ApiResult {
    data class Success(
        val data: JSONObject,
        val statusCode: Int? = null,
        /** true 表示数据来自本地缓存数据库，随后仍会用网络结果刷新 */
        val fromCache: Boolean = false
    ) : ApiResult()
    data class Failure(val message: String, val statusCode: Int? = null) : ApiResult()
}

/**
 * 共享层 HTTP 客户端：基于 Kuikly NetworkModule，地址来自「服务器设置」页。
 * 具体业务接口在拿到接口文档后，以 ApiClient.get/postJson 为基础补充到 ApiService.kt。
 */
class ApiClient(val pager: Pager) {

    private val network: NetworkModule
        get() = pager.acquireModule<NetworkModule>(NetworkModule.MODULE_NAME)

    var config: ServerConfig = ServerConfig.load(pager)
        private set

    fun updateConfig(newConfig: ServerConfig) {
        config = newConfig
        ServerConfig.save(pager, newConfig)
    }

    fun url(path: String): String {
        val normalized = if (path.startsWith("/")) path else "/$path"
        return config.baseUrl + normalized
    }

    fun get(
        path: String,
        params: JSONObject = JSONObject(),
        callback: (ApiResult) -> Unit
    ) {
        if (!config.isValid) {
            callback(ApiResult.Failure("请先在设置页填写服务器 IP 和端口"))
            return
        }
        network.requestGet(url(path), params) { data, success, errorMsg, response ->
            if (success) {
                callback(ApiResult.Success(data, response.statusCode))
            } else {
                callback(
                    ApiResult.Failure(
                        errorMsg.ifBlank { "网络请求失败（HTTP ${response.statusCode ?: "未知"}）" },
                        response.statusCode
                    )
                )
            }
        }
    }

    fun postJson(
        path: String,
        body: JSONObject,
        callback: (ApiResult) -> Unit
    ) {
        if (!config.isValid) {
            callback(ApiResult.Failure("请先在设置页填写服务器 IP 和端口"))
            return
        }
        val headers = JSONObject().put("Content-Type", "application/json")
        network.httpRequest(
            url = url(path),
            isPost = true,
            param = body,
            headers = headers,
            timeout = 15,
            responseCallback = { data, success, errorMsg, response ->
                if (success) {
                    callback(ApiResult.Success(data, response.statusCode))
                } else {
                    callback(
                        ApiResult.Failure(
                            errorMsg.ifBlank { "网络请求失败（HTTP ${response.statusCode ?: "未知"}）" },
                            response.statusCode
                        )
                    )
                }
            }
        )
    }

    /**
     * 业务接口统一 POST：在 HTTP 层之上校验业务 code。
     * 文档中的成功码既有 0 也有 200（如审批日志、电气上传、自定义配置），
     * 错误码如 1021001999「当前数据不能进行审核操作」会转为 Failure 并带出 msg。
     */
    fun postApi(path: String, body: JSONObject, callback: (ApiResult) -> Unit) {
        postJson(path, body) { result ->
            when (result) {
                is ApiResult.Failure -> callback(result)
                is ApiResult.Success -> {
                    val code = result.data.optString("code")
                    val msg = result.data.optString("msg").ifBlank {
                        result.data.optString("message")
                    }
                    val ok = code.isBlank() || code == "0" || code == "200"
                    if (ok) {
                        callback(result)
                    } else {
                        callback(
                            ApiResult.Failure(
                                if (msg.isNotBlank()) "$msg（$code）" else "业务请求失败（$code）",
                                result.statusCode
                            )
                        )
                    }
                }
            }
        }
    }

    /** 连通性探测：GET /，用于设置页「测试连接」 */
    fun testConnection(callback: (ApiResult) -> Unit) = get("/", callback = callback)
}

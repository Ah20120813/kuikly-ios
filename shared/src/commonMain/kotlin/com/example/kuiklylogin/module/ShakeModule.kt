package com.example.kuiklylogin.module

import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 摇一摇手势模块：Kotlin commonMain 侧定义，三端宿主实现加速度计检测。
 * - Android：KRShakeModule（SensorManager.TYPE_ACCELEROMETER）
 * - iOS：KRShakeModule（CoreMotion CMMotionManager）
 * - 鸿蒙：KRShakeModule（@kit.SensorServiceKit sensor）
 *
 * 类/模块名须与宿主侧注册名一致：KRShakeModule
 */
class ShakeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 注册常驻回调，检测到摇一摇时触发 onShake */
    fun startShake(onShake: () -> Unit) {
        toNative(
            keepCallbackAlive = true,
            methodName = METHOD_START,
            param = JSONObject().toString(),
            callback = { res ->
                if (res?.optInt(KEY_SHAKEN, 0) == 1) {
                    onShake()
                }
            }
        )
    }

    fun stopShake() {
        toNative(
            keepCallbackAlive = false,
            methodName = METHOD_STOP,
            param = JSONObject().toString(),
            callback = null
        )
    }

    companion object {
        const val MODULE_NAME = "KRShakeModule"
        const val METHOD_START = "startShake"
        const val METHOD_STOP = "stopShake"
        const val KEY_SHAKEN = "shaken"
    }
}

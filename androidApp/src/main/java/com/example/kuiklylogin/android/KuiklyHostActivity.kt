package com.example.kuiklylogin.android

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.DisplayMetrics
import android.content.res.Resources
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.tencent.kuikly.core.render.android.IKuiklyRenderExport
import com.tencent.kuikly.core.render.android.adapter.HRImageLoadOption
import com.tencent.kuikly.core.render.android.adapter.KuiklyRenderAdapterManager
import com.tencent.kuikly.core.render.android.adapter.IKRFontAdapter
import com.tencent.kuikly.core.render.android.adapter.IKRImageAdapter
import com.tencent.kuikly.core.render.android.adapter.IKRLogAdapter
import com.tencent.kuikly.core.render.android.adapter.IKRRouterAdapter
import com.tencent.kuikly.core.render.android.adapter.IKRThreadAdapter
import com.tencent.kuikly.core.render.android.adapter.IKRUncaughtExceptionHandlerAdapter
import com.tencent.kuikly.core.render.android.context.KuiklyRenderCoreExecuteModeBase
import com.tencent.kuikly.core.render.android.expand.KuiklyRenderViewBaseDelegator
import com.tencent.kuikly.core.render.android.expand.KuiklyRenderViewBaseDelegatorDelegate
import org.json.JSONObject
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Android 宿主壳：仅负责初始化 Kuikly 渲染器、适配器与路由，
 * 所有页面 UI 与业务逻辑均在 shared/commonMain 中三端共用。
 */
class KuiklyHostActivity : AppCompatActivity() {

    private lateinit var delegator: KuiklyRenderViewBaseDelegator

    private val pageName: String
        get() = intent.getStringExtra(KEY_PAGE_NAME).takeUnless { it.isNullOrEmpty() }
            ?: "Splash"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupAdapters()
        setupImmersiveStatusBar()
        setContentView(R.layout.activity_kuikly)

        val delegate = object : KuiklyRenderViewBaseDelegatorDelegate {
            override fun coreExecuteModeX(): KuiklyRenderCoreExecuteModeBase =
                KuiklyRenderCoreExecuteModeBase.JVM

            /** 使用宿主真实 DisplayMetrics，避免部分机型（如小米 8）整体偏左/缩放不一致 */
            override fun useHostDisplayMetrics(): Boolean = true

            override fun registerExternalModule(kuiklyRenderExport: IKuiklyRenderExport) {
                kuiklyRenderExport.moduleExport(KRShakeModule.MODULE_NAME) {
                    KRShakeModule()
                }
            }
        }
        delegator = KuiklyRenderViewBaseDelegator(delegate)
        val params = mutableMapOf<String, Any>("appId" to 1)
        intent.getStringExtra(KEY_PAGE_DATA)?.let { raw ->
            JSONObject(raw).keys().forEach { key -> params[key] = JSONObject(raw).get(key) }
        }
        delegator.onAttach(
            findViewById<ViewGroup>(R.id.kuikly_container),
            "",
            pageName,
            params
        )
    }

    override fun onResume() {
        super.onResume()
        delegator.onResume()
    }

    override fun onPause() {
        super.onPause()
        delegator.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        delegator.onDetach()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = performBack()

    private fun performBack() {
        if (!delegator.onBackPressed()) {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    /**
     * 左边缘右滑返回：仅当手指从屏幕左边缘 24dp 内按下、右滑超过 72dp 且明显为水平手势时触发。
     * 使用 dispatchTouchEvent 提前捕获，避免被 Kuikly 页面内横滑 Tab / 下拉刷新手势吞掉。
     */
    private var edgeStartX = 0f
    private var edgeStartY = 0f
    private var edgeTracking = false

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val edgeWidth = 24f * resources.displayMetrics.density
                edgeTracking = ev.x <= edgeWidth
                edgeStartX = ev.x
                edgeStartY = ev.y
            }
            MotionEvent.ACTION_UP -> if (edgeTracking) {
                val dx = ev.x - edgeStartX
                val dy = ev.y - edgeStartY
                val threshold = 72f * resources.displayMetrics.density
                if (dx > threshold && dx > abs(dy) * 1.5f) {
                    performBack()
                }
                edgeTracking = false
            }
            MotionEvent.ACTION_CANCEL -> edgeTracking = false
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun setupImmersiveStatusBar() {
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = Color.TRANSPARENT
        var flags = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        // 蓝底登录页使用浅色状态栏图标，白底业务页使用深色图标
        if (pageName !in setOf("Splash", "LoginEntry", "PasswordLogin")) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }
        window.decorView.systemUiVisibility = flags
    }

    private fun setupAdapters() {
        with(KuiklyRenderAdapterManager) {
            if (krImageAdapter == null) krImageAdapter = AppImageAdapter(applicationContext)
            if (krFontAdapter == null) krFontAdapter = AppFontAdapter(applicationContext)
            if (krLogAdapter == null) krLogAdapter = AppLogAdapter
            if (krRouterAdapter == null) krRouterAdapter = AppRouterAdapter
            if (krThreadAdapter == null) krThreadAdapter = AppThreadAdapter()
            if (krUncaughtExceptionHandlerAdapter == null) {
                krUncaughtExceptionHandlerAdapter = AppExceptionAdapter
            }
        }
    }

    companion object {
        private const val KEY_PAGE_NAME = "pageName"
        private const val KEY_PAGE_DATA = "pageData"

        fun start(context: Context, pageName: String, pageData: JSONObject = JSONObject()) {
            context.startActivity(
                Intent(context, KuiklyHostActivity::class.java).apply {
                    putExtra(KEY_PAGE_NAME, pageName)
                    putExtra(KEY_PAGE_DATA, pageData.toString())
                }
            )
        }
    }
}

/**
 * 让 Kuikly 的 dp/px 换算与宿主 Activity 的 DisplayMetrics 完全一致。
 * 小米 8 等机型若修改了显示大小/字体缩放，Resources.getSystem() 与宿主资源密度不同，
 * 会导致整体缩放偏移、右侧元素被裁切或视觉上「偏左」。
 */
private class AppFontAdapter(private val context: Context) : IKRFontAdapter {
    override fun getDisplayMetrics(useHostDisplayMetrics: Boolean?): DisplayMetrics =
        if (useHostDisplayMetrics == true) context.resources.displayMetrics
        else Resources.getSystem().displayMetrics

    override fun getTypeface(fontFamily: String, result: (android.graphics.Typeface?) -> Unit) {
        result(null)
    }
}

/** 加载 assets://common/...、http(s):// 与 file:// 图片 */
private class AppImageAdapter(private val context: Context) : IKRImageAdapter {
    override fun fetchDrawable(
        imageLoadOption: HRImageLoadOption,
        callback: (drawable: android.graphics.drawable.Drawable?) -> Unit
    ) {
        val src = if (imageLoadOption.isAssets()) {
            "file:///android_asset/" + imageLoadOption.src.removePrefix(HRImageLoadOption.SCHEME_ASSETS)
        } else {
            imageLoadOption.src
        }
        // Glide 默认不支持 SVG 解码：assets 下的 .svg 由内置轻量解码器转换为 BitmapDrawable
        if (src.startsWith("file:///android_asset/") && src.endsWith(".svg", ignoreCase = true)) {
            val assetPath = src.removePrefix("file:///android_asset/")
            callback(SvgAssetDecoder.decode(context, assetPath, imageLoadOption.requestWidth, imageLoadOption.requestHeight))
            return
        }
        Glide.with(context)
            .asDrawable()
            .load(src)
            .into(object : CustomTarget<android.graphics.drawable.Drawable>() {
                override fun onResourceReady(
                    resource: android.graphics.drawable.Drawable,
                    transition: Transition<in android.graphics.drawable.Drawable>?
                ) = callback(resource)

                override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) =
                    callback(null)

                override fun onLoadFailed(errorDrawable: android.graphics.drawable.Drawable?) =
                    callback(null)
            })
    }
}

private object AppLogAdapter : IKRLogAdapter {
    override val asyncLogEnable: Boolean = true
    override fun i(tag: String, msg: String) {
        android.util.Log.i(tag, msg)
    }
    override fun d(tag: String, msg: String) {
        android.util.Log.d(tag, msg)
    }
    override fun e(tag: String, msg: String) {
        android.util.Log.e(tag, msg)
    }
}

private object AppRouterAdapter : IKRRouterAdapter {
    override fun openPage(context: Context, pageName: String, pageData: JSONObject) =
        KuiklyHostActivity.start(context, pageName, pageData)

    override fun closePage(context: Context) {
        (context as? Activity)?.finish()
    }
}

private class AppThreadAdapter : IKRThreadAdapter {
    private val pool = Executors.newFixedThreadPool(2)
    override fun executeOnSubThread(task: () -> Unit) {
        pool.execute(task)
    }
}

private object AppExceptionAdapter : IKRUncaughtExceptionHandlerAdapter {
    override fun uncaughtException(throwable: Throwable) {
        android.util.Log.e("KuiklyHost", "Kuikly uncaught exception", throwable)
    }
}

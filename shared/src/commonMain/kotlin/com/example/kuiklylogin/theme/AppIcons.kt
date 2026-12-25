package com.example.kuiklylogin.theme

import com.tencent.kuikly.core.base.attr.ImageUri

/**
 * 设计稿导出的 SVG 资源，路径对应
 * shared/src/commonMain/assets/common/icons/
 * 鸿蒙端构建时需要将 assets/common 拷贝到 ohosApp/entry/src/main/resources/resfile/common
 */
object AppIcons {
    private const val DIR = "icons/"
    private fun svg(name: String) = ImageUri.commonAssets("${DIR}${name}.svg")

    // 铁路电务管理应用 Logo（信号盾 + 钢轨）
    val APP_LOGO = svg("rail_logo")
    val APP_LOGO_LARGE = svg("rail_logo_large")

    // 状态栏
    val SIGNAL_LIGHT = svg("img-c599976a")
    val SIGNAL_DARK = svg("img-3743fb76")

    // 标题栏返回（浅色蓝底 / 深色白底，各页面导出独立 SVG）
    val BACK_LIGHT = svg("img-3c77493c")
    val BACK_DARK_DETAIL = svg("img-c7dba876")
    val BACK_DARK_REVIEW = svg("img-6de6af1c")
    val BACK_DARK_PICKER = svg("img-35389c41")
    val BACK_DARK_DEPT = svg("img-5552030b")
    val BACK_DARK_PLAN_INFO = svg("img-6dab428a")

    // 搜索 / 日期筛选
    val SEARCH = svg("img-dfe2f82b")
    val SEARCH_DAY = svg("img-b1446931")
    val CALENDAR = svg("img-084959e2")
    val CHEVRON_DOWN_SMALL = svg("img-5ddd4228")
    val CHEVRON_DOWN = svg("img-bf8528ef")
    val CHEVRON_DOWN_2 = svg("img-390d406f")
    val CHEVRON_DOWN_3 = svg("img-4b1ac45a")
    val CHEVRON_DOWN_4 = svg("img-4aaa743b")
    val CHEVRON_DOWN_5 = svg("img-5bd5b603")
    val CHEVRON_UP = svg("img-1224866d")
    val CHEVRON_UP_SMALL = svg("img-b029582f")

    // 底部 Tab：选中态（蓝色）与未选态（灰色）
    val TAB_PLAN_ACTIVE = svg("img-88350760")
    val TAB_DISPATCH_ACTIVE = svg("img-1e54bd38")
    val TAB_ISSUE_ACTIVE = svg("img-ef311519")
    val TAB_MINE_ACTIVE = svg("img-c6051755")

    val TAB_PLAN_INACTIVE = svg("img-8e693bd1")
    val TAB_PLAN_INACTIVE_2 = svg("img-83374736")
    val TAB_PLAN_INACTIVE_3 = svg("img-177623d5")
    val TAB_DISPATCH_INACTIVE = svg("img-9bb0b880")
    val TAB_DISPATCH_INACTIVE_2 = svg("img-a34c3b10")
    val TAB_DISPATCH_INACTIVE_3 = svg("img-0f4ecccd")
    val TAB_ISSUE_INACTIVE = svg("img-23f0c4c3")
    val TAB_ISSUE_INACTIVE_2 = svg("img-1ac4ca28")
    val TAB_ISSUE_INACTIVE_3 = svg("img-14c22381")
    val TAB_MINE_INACTIVE = svg("img-4159dcf5")
    val TAB_MINE_INACTIVE_2 = svg("img-34d7e5e5")
    val TAB_MINE_INACTIVE_3 = svg("img-4a479e4d")
}

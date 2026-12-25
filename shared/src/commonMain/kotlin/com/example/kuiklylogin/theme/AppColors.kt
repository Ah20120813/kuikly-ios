package com.example.kuiklylogin.theme

import com.tencent.kuikly.core.base.Color

/**
 * 设计稿色板（Pixso 360x640 登录流程 / 计划 / 详情 / 审核 / 选人）
 * ARGB 十六进制，与 Kuikly Color 一致
 */
object AppColors {
    // 登录流程主色
    val PRIMARY_BLUE = Color(0xFF4A9BF0L)       // 页面背景 #4a9bf0
    val ACCENT_BLUE = Color(0xFF1E7BEAL)        // 主按钮 / 高亮文字 #1e7bea
    val WHITE = Color(0xFFFFFFFFL)

    // 半透明玻璃态输入框 / 描边按钮
    val GLASS_FILL = Color(0x3DFFFFFFL)         // rgba(255,255,255,0.24)
    val GLASS_BORDER = Color(0xA6FFFFFFL)       // rgba(255,255,255,0.65)
    val GLASS_HINT = Color(0xB2FFFFFFL)         // rgba(255,255,255,0.70)

    // 通用页面
    val PAGE_BG = Color(0xFFFFFFFFL)
    val TEXT_DARK = Color(0xFF1F2937L)
    val TEXT_BODY = Color(0xFF374151L)
    val TEXT_SECONDARY = Color(0xFF6B7280L)
    val TEXT_MUTED = Color(0xFF9CA3AFL)
    val CARD_BORDER = Color(0xFFB8C2D1L)
    val LIGHT_BORDER = Color(0xFFD1D5DBL)
    val CARD_PLACEHOLDER_BORDER = Color(0xFFE5E7EBL)
    val DIVIDER = Color(0xFFE6EAF2L)
    val DIVIDER_SOFT = Color(0xFFE6EAF1L)
    val CONTROL_BG = Color(0xFFF1F2F4L)
    val MASK = Color(0x66000000L)               // rgba(0,0,0,0.4)
    val SPLASH_VERSION = Color(0xBFFFFFFFL)     // rgba(255,255,255,0.75)

    // 状态胶囊
    val TAG_BG = Color(0xFFFEF4E5L)
    val TAG_TEXT = Color(0xFFF5A623L)
    val TAG_PASSED_BG = Color(0xFFE8F7F0L)
    val TAG_PASSED_TEXT = Color(0xFF17B978L)
    val TAG_REJECTED_BG = Color(0xFFFDECECL)
    val TAG_REJECTED_TEXT = Color(0xFFE5484DL)
    val TAG_APPROVAL_BG = Color(0xFFFFF4E5L)
    val TAG_DETAIL_BG = Color(0xFFFFF4E5L)      // 详情页 / 审核页状态徽标底色（Pixso 48:219 / 12:27）
    val TAG_SAVED_BG = Color(0xFFF1F2F4L)
    val TAG_SAVED_TEXT = Color(0xFF6B7280L)

    // 操作按钮
    val GREEN = Color(0xFF17B978L)
    val RED = Color(0xFFE5484DL)
    val ARROW_MUTED = Color(0xFFB0B5BDL)
}

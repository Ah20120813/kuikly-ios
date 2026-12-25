package com.example.kuiklylogin.pages

import com.tencent.kuikly.core.pager.Pager

/**
 * 所有业务页面的统一基类。
 * 摇一摇监听仅在「服务器设置」页内注册与启动，其他页面不监听传感器，避免误触。
 */
internal abstract class BaseAppPager : Pager()

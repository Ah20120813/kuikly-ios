@file:OptIn(ExperimentalForeignApi::class)

package com.example.kuiklylogin.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import platform.posix.gettimeofday
import platform.posix.timeval

// iOS 上用 POSIX gettimeofday 取墙上时钟（Unix epoch 毫秒），
// 避免 Kotlin/Native 对 NSDate.timeIntervalSince1970 的属性映射差异
actual fun currentTimeMillis(): Long = memScoped {
    val tv = alloc<timeval>()
    gettimeofday(tv.ptr, null)
    tv.tv_sec.toLong() * 1000L + tv.tv_usec.toLong() / 1000L
}

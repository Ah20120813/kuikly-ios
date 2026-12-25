package com.example.kuiklylogin.utils

import kotlin.system.getTimeNanos

actual fun currentTimeMillis(): Long = getTimeNanos() / 1_000_000L

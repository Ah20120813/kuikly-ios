plugins {
    // 鸿蒙 Kotlin/Native 必须使用 Kuikly 定制工具链（支持 Windows/Linux 编译）
    kotlin("multiplatform").version("2.0.21-KBA-010").apply(false)
    id("com.google.devtools.ksp").version("2.0.21-1.0.27").apply(false)
}

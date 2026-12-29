import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    kotlin("multiplatform")
    id("com.android.library")
    id("com.google.devtools.ksp")
}

val kuiklyVersion: String = project.findProperty("kuiklyVersion") as String
val kuiklyKotlinVersion: String = project.findProperty("kuiklyKotlinVersion") as String
val kuiklyArtifactVersion = "$kuiklyVersion-$kuiklyKotlinVersion"
val isMac = System.getProperty("os.name").contains("Mac", ignoreCase = true)

kotlin {
    androidTarget {
        compilations.all {
            kotlinOptions { jvmTarget = "17" }
        }
    }

    // iOS 目标仅在 macOS 上启用，Windows 下也能正常编译 Android / 资源检查
    if (isMac) {
        // 显式声明 framework 二进制，否则 Kotlin/Native 只生成 klib，
        // 不会出现 :shared:linkReleaseFrameworkIosArm64 / linkDebugFrameworkIosArm64 任务。
        // 必须用静态 framework：动态 framework 在链接阶段找不到渲染层的
        // _com_tencent_kuikly_IsCurrentOnContextThread 符号；静态 framework 由
        // project.yml 的 OTHER_LDFLAGS (-ObjC + -force_load) 强制加载 Kotlin 入口类。
        listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach { target ->
            target.binaries.framework {
                baseName = "shared"
                isStatic = true
            }
        }
    }

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation("com.tencent.kuikly-open:core:$kuiklyArtifactVersion")
                implementation("com.tencent.kuikly-open:core-annotations:$kuiklyArtifactVersion")
            }
        }
        val androidMain by getting
        if (isMac) {
            val iosX64Main by getting
            val iosArm64Main by getting
            val iosSimulatorArm64Main by getting
            val iosMain by creating {
                dependsOn(commonMain)
                iosX64Main.dependsOn(this)
                iosArm64Main.dependsOn(this)
                iosSimulatorArm64Main.dependsOn(this)
            }
        }
    }
}

dependencies {
    // KSP 生成 KuiklyCoreEntry（自动注册所有 @Page）
    add("kspAndroid", "com.tencent.kuikly-open:core-ksp:$kuiklyArtifactVersion")
    if (isMac) {
        add("kspIosX64", "com.tencent.kuikly-open:core-ksp:$kuiklyArtifactVersion")
        add("kspIosArm64", "com.tencent.kuikly-open:core-ksp:$kuiklyArtifactVersion")
        add("kspIosSimulatorArm64", "com.tencent.kuikly-open:core-ksp:$kuiklyArtifactVersion")
    }
}

android {
    namespace = "com.example.kuiklylogin.shared"
    compileSdk = 34
    defaultConfig {
        minSdk = 23
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// iOS 宿主通过 pod 'shared', :path => '../shared' 直接引用本模块编译产物

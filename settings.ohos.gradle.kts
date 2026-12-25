pluginManagement {
    repositories {
        maven("https://mirrors.tencent.com/nexus/repository/maven-tencent/")
        maven("https://mirrors.tencent.com/repository/maven-tencent/")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        maven("https://mirrors.tencent.com/nexus/repository/maven-tencent/")
        maven("https://mirrors.tencent.com/repository/maven-tencent/")
        google()
        mavenCentral()
    }
}

rootProject.name = "KuiklyLoginDemo"
rootProject.buildFileName = "build.ohos.gradle.kts"
include(":shared")
project(":shared").buildFileName = "build.ohos.gradle.kts"

plugins {
    kotlin("multiplatform")
    id("com.google.devtools.ksp")
}

val kuiklyOhosVersion: String = project.findProperty("kuiklyOhosVersion") as String

kotlin {
    ohosArm64 {
        binaries {
            sharedLib()
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation("com.tencent.kuikly-open:core:$kuiklyOhosVersion")
                implementation("com.tencent.kuikly-open:core-annotations:$kuiklyOhosVersion")
            }
        }
        val ohosArm64Main by getting
    }
}

dependencies {
    add("kspOhosArm64", "com.tencent.kuikly-open:core-ksp:$kuiklyOhosVersion")
}

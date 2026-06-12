plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij") version "1.17.4"
}

group = "com.hypercode"
version = "0.1.60-223"

repositories {
    mavenCentral()
}

dependencies {
    // OkHttp — 轻量级 HTTP 客户端
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // JSON 序列化（协程和 stdlib 由 IntelliJ Platform 提供，无需显式依赖）
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // 测试
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit:2.1.0")
}

intellij {
    version.set("2022.3")
    type.set("IC")  // IntelliJ Community Edition

    plugins.set(listOf(
        "com.intellij.java",
        "org.jetbrains.plugins.terminal"
    ))
}

tasks {
    withType<JavaCompile> {
        sourceCompatibility = "17"
        targetCompatibility = "17"
    }

    withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
        kotlinOptions {
            jvmTarget = "17"
            freeCompilerArgs = listOf("-Xjvm-default=all")
        }
    }

    patchPluginXml {
        sinceBuild.set("223")
        untilBuild.set("243.*")
    }

    buildSearchableOptions {
        enabled = false
    }
}

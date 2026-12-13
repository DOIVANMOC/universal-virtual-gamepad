import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    api(project(":core-hid"))
}

val selfTest by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Kiểm thử mô hình bố cục, JSON, hình học cần/D-Pad, tổng hợp đa chạm"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.uvg.core.layout.LayoutSelfTestKt")
}
tasks.named("check") { dependsOn(selfTest) }

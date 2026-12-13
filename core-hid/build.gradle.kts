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

// Kiểm thử không phụ thuộc framework: chạy SelfTest.kt (main) và thoát mã 1 nếu có lỗi.
// Để đối chiếu với header Linux thật: chạy tools/gen_uhid_abi.sh rồi truyền --abi <file>.
val selfTest by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Chạy bộ kiểm thử tự kiểm (HID descriptor, UHID, thiết bị giả lập)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.uvg.core.hid.SelfTestKt")
    val abi = rootProject.file("tools/uhid_abi.txt")
    if (abi.exists()) args("--abi", abi.absolutePath)
}
tasks.named("check") { dependsOn(selfTest) }

// Xuất descriptor + vector kiểm thử để chạy: python3 tools/verify_hid.py build/hid/descriptor.hex build/hid/vectors.txt
val dumpHid by tasks.registering(JavaExec::class) {
    group = "verification"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.uvg.core.hid.SelfTestKt")
    val dir = layout.buildDirectory.dir("hid").get().asFile
    doFirst { dir.mkdirs() }
    args("--dump-descriptor", File(dir, "descriptor.hex").absolutePath,
         "--dump-vectors", File(dir, "vectors.txt").absolutePath)
}

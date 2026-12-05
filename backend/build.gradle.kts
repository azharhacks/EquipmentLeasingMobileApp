plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

kotlin { jvmToolchain(17) }

application { mainClass.set("com.example.equipmentleasing.backend.ApplicationKt") }

tasks.named<JavaExec>("run") { workingDir = rootProject.projectDir }

tasks.named<CreateStartScripts>("startScripts") {
    doLast {
        val script = windowsScript
        script.writeText(script.readText().replace(Regex("set CLASSPATH=.*"), "set CLASSPATH=%APP_HOME%\\\\lib\\\\*"))
    }
}

dependencies {
    implementation("io.ktor:ktor-server-core:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-netty:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-content-negotiation:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-serialization-kotlinx-json:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-server-status-pages:${libs.versions.ktor.get()}")
    runtimeOnly("org.xerial:sqlite-jdbc:${libs.versions.sqliteJdbc.get()}")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.18")
}

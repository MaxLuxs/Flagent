import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
    application
}

repositories {
    mavenCentral()
    google()
}

dependencies {
    implementation(project(":kotlin-enhanced"))
    implementation(project(":flagent-annotations"))
    ksp(project(":flagent-ksp"))
    implementation(libs.kotlinx.coroutines.core)
}

application {
    mainClass.set("flagent.sample.featureflags.MainKt")
}

tasks.named<JavaExec>("run").configure { enabled = false }
tasks.register<JavaExec>("runSample") {
    group = "application"
    description = "Select a checkout implementation from a Flagent flag"
    mainClass.set(application.mainClass.get())
    classpath = sourceSets.main.get().runtimeClasspath
}

kotlin {
    jvmToolchain(25)
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
}

plugins {
    kotlin("jvm")
    `maven-publish`
}

group = "com.flagent"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation("com.google.devtools.ksp:symbol-processing-api:2.3.16")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "flagent-ksp"
        }
    }
}

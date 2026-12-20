pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://packages.jetbrains.team/maven/p/cmp/dev")
    }
}

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("../../gradle/libs.versions.toml"))
        }
    }
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        google()
        mavenCentral()
        maven("https://packages.jetbrains.team/maven/p/cmp/dev")
    }
}

rootProject.name = "Flagent Ktor Sample"

// Include shared (required by ktor-flagent)
include(":shared")
project(":shared").projectDir = file("../../shared")

// Include ktor-flagent plugin
include(":ktor-flagent")
project(":ktor-flagent").projectDir = file("../../ktor-flagent")

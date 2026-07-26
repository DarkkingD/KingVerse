rootProject.name = "darkking1"

include(":extension-sdk")
project(":extension-sdk").projectDir = file("../kingverse_project/extension-sdk")

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

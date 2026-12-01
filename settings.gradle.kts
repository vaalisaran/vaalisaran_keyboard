pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "NeonGlassKeyboard"

include(":app")
include(":privacy")
include(":security")
include(":themes")
include(":settings")
include(":keyboard-layouts")
include(":dictionary")
include(":language-engine")
include(":suggestion-engine")
include(":emoji")
include(":keyboard-engine")
include(":keyboard-ui")


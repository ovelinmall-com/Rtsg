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
        // FreeReflection (hidden-API access used by the virtualization engine) is only published here.
        maven {
            url = uri("https://jitpack.io")
            content { includeGroup("com.github.tiann") }
        }
        // Official Guardian Project repository for the embedded Tor Android service.
        maven {
            url = uri("https://raw.githubusercontent.com/guardianproject/gpmaven/master")
            content { includeGroup("info.guardianproject") }
        }
    }
}

rootProject.name = "OVELIN-SPACE"
include(":app")
include(":Bcore")
include(":black-reflection")
include(":compiler")

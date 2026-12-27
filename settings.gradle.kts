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
        // Prefer the mirror for both large Robolectric downloads to avoid Maven Central rate limits.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") {
            content {
                includeModule("org.robolectric", "android-all-instrumented")
                includeModule("org.robolectric", "nativeruntime-dist-compat")
            }
        }
        mavenCentral()
        maven("https://jitpack.io")
    }
}
rootProject.name = "BBMTube"
include(":app")

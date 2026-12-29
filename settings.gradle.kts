pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Local AARs (libv2ray.aar is downloaded into app/libs by CI).
        flatDir { dirs(file("app/libs")) }
    }
}
rootProject.name = "DropDPI"
include(":app")

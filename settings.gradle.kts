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
rootProject.name = "dsh-remotedesk"
include(":app")
include(":freeRDPCore")
project(":freeRDPCore").projectDir =
    file("third_party/FreeRDP/client/Android/Studio/freeRDPCore")

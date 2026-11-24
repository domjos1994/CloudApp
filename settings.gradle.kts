pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "CloudApp"
include(":app")
include(":app-sync")

include(":Core-Dav")
include(":Core-REST")
include(":Core-UI")
include(":Core-DB")
include(":Core-Data")

include(":Feature-Notification")
include(":Feature-Calendar")
include(":Feature-Contact")
include(":Feature-Data")
include(":Feature-Chat")
include(":Feature-Notes")
include(":Feature-ToDo")
include(":Feature-Export")
include(":Feature-Bookmark")
include(":Feature-Administration")
include(":Feature-Polls")

rootProject.name = "fa2"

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
    maven("https://jitpack.io")
  }
}

include(":shared")

include(":desktopApp")

include(":androidApp")

includeBuild(providers.gradleProperty("dddKtPath").orElse("../ddd-kt").get()) {
  dependencySubstitution {
    listOf("platform", "ui", "translation").forEach { name ->
      substitute(module("ddd.kt:$name")).using(project(":$name"))
    }
  }
}

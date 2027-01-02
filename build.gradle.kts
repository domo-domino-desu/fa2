import me.domino.fa2.build.registerGenerateAppIconsTask

plugins {
  alias(libs.plugins.androidApplication) apply false
  alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
  alias(libs.plugins.composeCompiler) apply false
  alias(libs.plugins.composeMultiplatform) apply false
  alias(libs.plugins.kotlinMultiplatform) apply false
  alias(libs.plugins.kotlinx.serialization) apply false
}

registerGenerateAppIconsTask()

tasks.register("qualityCheck") {
  group = "verification"
  description = "Runs the repository-wide architecture, unit, desktop, and Android quality gates."
  dependsOn(
      ":shared:check",
      ":desktopApp:check",
      ":androidApp:check",
  )
}

// Root project build file for the Firebase-free F-Droid variant.
// Replaces the previous module-style root file (which duplicated
// app/build.gradle.kts and referenced the removed secrets plugin).
// Plugin versions come from gradle/libs.versions.toml; each plugin is
// applied only in the :app module.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.android) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
}

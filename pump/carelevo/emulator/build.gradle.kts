plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    id("android-module-dependencies")
    id("test-module-dependencies")
    id("jacoco-module-dependencies")
}

android {
    namespace = "app.gmaaps.pump.carelevo.emulator"
}
repositories {
    mavenCentral()
    google()
}
dependencies {
    implementation(project(":core:interfaces"))
    implementation(project(":pump:carelevo:protocol"))

    testImplementation(project(":shared:tests"))
}


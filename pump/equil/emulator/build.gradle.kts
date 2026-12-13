plugins {
    alias(libs.plugins.android.library)
    id("android-module-dependencies")
    id("test-module-dependencies")
    id("jacoco-module-dependencies")
}
repositories {
    mavenCentral()
    google()
}
android {
    namespace = "app.gmaaps.pump.equil.emulator"
}

dependencies {
    implementation(project(":core:interfaces"))
    implementation(project(":pump:equil:protocol"))
    implementation(libs.kotlinx.datetime)

    testImplementation(project(":shared:tests"))

}


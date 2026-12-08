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
    namespace = "app.gmaaps.pump.danar.emulator"
}

dependencies {
    implementation(project(":core:interfaces"))
    implementation(project(":pump:dana:common"))

    testImplementation(project(":shared:tests"))

}


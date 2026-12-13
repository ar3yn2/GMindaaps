plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.metro)
    id("android-module-dependencies")
    id("test-module-dependencies")
    id("jacoco-module-dependencies")
}
repositories {
    mavenCentral()
    google()
}
android {
    namespace = "app.gmaaps.pump.danars"
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:interfaces"))
    implementation(project(":core:keys"))
    implementation(project(":core:objects"))
    implementation(project(":core:utils"))
    implementation(project(":core:ui"))
    implementation(project(":pump:dana:common"))
    implementation(project(":pump:dana:danars:emulator"))

    testImplementation(project(":shared:tests"))

}


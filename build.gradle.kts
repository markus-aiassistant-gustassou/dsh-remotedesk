plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Valores lidos pelo build herdado do módulo freeRDPCore, na configuração
// mínima arm64 provada na Etapa 3.
extra["compileApi"] = 37
extra["targetApi"] = 37
extra["minApi"] = 33
extra["toolsVersion"] = "37.0.0"
extra["ndkVersion"] = "27.3.13750724"
extra["cmakeVersion"] = "3.31.6"
extra["abiFilters"] = arrayOf("arm64-v8a")
extra["splitArchs"] = arrayOf("arm64-v8a")
extra["splitEnabled"] = false
extra["universal"] = false
extra["cmakeArguments"] = arrayOf(
    "-DWITH_FFMPEG=OFF",
    "-DWITH_OPENH264=OFF",
    "-DWITH_OPUS=OFF",
    "-DWITH_WEBP=OFF",
    "-DWITH_JPEG=OFF",
    "-DWITH_PNG=OFF",
    "-DWITH_CJSON=ON",
    "-DWITH_OPENSSL=ON",
)
extra["versionName"] = "0.1.0"
extra["versionCode"] = 1

subprojects {
    if (name == "freeRDPCore") {
        plugins.withId("com.android.library") {
            extensions.configure<com.android.build.gradle.LibraryExtension> {
                namespace = "com.freerdp.freerdpcore"
            }
        }
    }
}

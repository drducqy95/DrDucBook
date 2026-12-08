plugins {
    alias(libs.plugins.android.library)
}

val audioCppSourceAvailable = file("src/main/cpp/third_party/audio.cpp/CMakeLists.txt").isFile

android {
    namespace = "io.legado.app.vieneu"
    compileSdk = 37
    ndkVersion = "27.0.12077973"

    defaultConfig {
        minSdk = 26
        consumerProguardFiles += file("consumer-rules.pro")
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                targets += listOf("legado_vieneu_tts")
            }
        }
    }

    if (audioCppSourceAvailable) {
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
    }
}

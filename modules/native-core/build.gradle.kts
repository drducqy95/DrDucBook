plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.legado.app.nativecore"
    compileSdk = 37
    ndkVersion = "27.0.12077973"

    defaultConfig {
        minSdk = 26
        consumerProguardFiles += file("consumer-rules.pro")
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

tasks.withType<Test>().configureEach {
    val hostReleaseDir = rootProject.file("native/drduc-rust/target/release")
    if (hostReleaseDir.isDirectory) {
        systemProperty("java.library.path", hostReleaseDir.absolutePath)
    }
    if (project.findProperty("requireNativeParity") == "true") {
        systemProperty("drduc.requireNativeParity", "true")
    }
}

dependencies {
    implementation(libs.androidx.annotation)
    testImplementation(libs.junit)
}

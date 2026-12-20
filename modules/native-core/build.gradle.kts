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

val verifyDrDucNativeLibs = tasks.register("verifyDrDucNativeLibs") {
    doLast {
        val arm64 = file("src/main/jniLibs/arm64-v8a/libdrduc_native.so")
        val x8664 = file("src/main/jniLibs/x86_64/libdrduc_native.so")
        if (!arm64.isFile || !x8664.isFile) {
            logger.warn(
                "[native-core] Missing prebuilt libdrduc_native.so (arm64=${arm64.isFile}, x86_64=${x8664.isFile}). " +
                    "Run scripts/setup-drduc-rust-core.sh (Linux/CI with cargo-ndk) for full Rust acceleration; " +
                    "app will safely fall back to Kotlin implementations in this local build."
            )
        }
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(verifyDrDucNativeLibs)
}

dependencies {
    implementation(libs.androidx.annotation)
    testImplementation(libs.junit)
}

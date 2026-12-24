import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseStoreFile = System.getenv("HESABKHANE_RELEASE_STORE_FILE")
val releaseStorePassword = System.getenv("HESABKHANE_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("HESABKHANE_RELEASE_KEY_ALIAS")
val releaseKeyPassword = System.getenv("HESABKHANE_RELEASE_KEY_PASSWORD")
val releaseSigningConfigured = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { !it.isNullOrBlank() }

val launcherIconBase64File = layout.projectDirectory.file("src/main/launcher-icon/ic_launcher_artwork.webp.base64")
val generatedLauncherIconRes = layout.buildDirectory.dir("generated/launcher-icon-res")
val generateLauncherIcon = tasks.register("generateLauncherIcon") {
    inputs.file(launcherIconBase64File)
    outputs.file(generatedLauncherIconRes.map { it.file("drawable-nodpi/ic_launcher_artwork.webp") })
    doLast {
        val iconOutput = generatedLauncherIconRes.get()
            .file("drawable-nodpi/ic_launcher_artwork.webp").asFile
        iconOutput.parentFile.mkdirs()
        iconOutput.writeBytes(
            Base64.getDecoder().decode(launcherIconBase64File.asFile.readText().trim())
        )
    }
}

android {
    namespace = "ir.hesabkhane.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "ir.hesabkhane.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "1.4.2"
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile!!)
                storePassword = releaseStorePassword!!
                keyAlias = releaseKeyAlias!!
                keyPassword = releaseKeyPassword!!
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

android.sourceSets.getByName("main").res.directories.add(generatedLauncherIconRes.get().asFile.absolutePath)
tasks.named("preBuild").configure {
    dependsOn(generateLauncherIcon)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.04.01")
    implementation(composeBom)

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-process:2.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

}

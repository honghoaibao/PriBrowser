import java.net.URI
import java.security.MessageDigest
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// uBlock Origin is fetched at build time and pinned by hash, so no binary lives in git.
// To upgrade: take version, url and hash from
// https://addons.mozilla.org/api/v5/addons/addon/ublock-origin/
val ublockVersion = "1.78.2"
val ublockUrl = "https://addons.mozilla.org/firefox/downloads/file/5456990/ublock_origin-1.78.2.xpi"
val ublockSha256 = "8e2ab7a53250b3543318fe5bf98c5017333296b5d24d6070add67142818d10fe"

android {
    namespace = "io.github.honghoaibao.pribrowser"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.honghoaibao.pribrowser"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "0.3.0"
    }

    // The release key is supplied by the environment (CI secrets), never by the repository.
    // Without it, release builds are signed with a debug key and are only for testing.
    val keystorePath = System.getenv("PRIBROWSER_KEYSTORE")
    if (!keystorePath.isNullOrEmpty()) {
        signingConfigs {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("PRIBROWSER_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PRIBROWSER_KEY_ALIAS")
                keyPassword = System.getenv("PRIBROWSER_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    // Compress native libraries inside the APK: a much smaller download, at the cost
    // of extracting them at install time.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        // The UI is Vietnamese; drop the other translations shipped by libraries.
        localeFilters += listOf("vi", "en")
        // AAPT's default pattern drops directories starting with "_", which would
        // silently remove the extension's _locales folder and break uBlock Origin.
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~"
    }
}

abstract class PrepareUblockTask @Inject constructor(
    private val files: FileSystemOperations,
    private val archives: ArchiveOperations,
) : DefaultTask() {
    @get:Input
    abstract val version: Property<String>

    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun prepare() {
        val xpi = temporaryDir.resolve("ublock-${version.get()}.xpi")
        val connection = URI(url.get()).toURL().openConnection().apply {
            connectTimeout = 30_000
            readTimeout = 60_000
        }
        connection.getInputStream().use { input -> xpi.outputStream().use { input.copyTo(it) } }

        val actual = MessageDigest.getInstance("SHA-256")
            .digest(xpi.readBytes())
            .joinToString("") { "%02x".format(it) }
        check(actual == sha256.get()) {
            "uBlock Origin checksum mismatch: expected ${sha256.get()}, got $actual"
        }

        files.sync {
            from(archives.zipTree(xpi)) {
                // The AMO signature is not used by built-in extensions.
                exclude("META-INF/**")
                into("ublock")
            }
            into(outputDir)
        }
    }
}

androidComponents {
    onVariants { variant ->
        val suffix = variant.name.replaceFirstChar { it.uppercase() }
        val prepare = tasks.register<PrepareUblockTask>("prepare${suffix}Ublock") {
            version.set(ublockVersion)
            url.set(ublockUrl)
            sha256.set(ublockSha256)
        }
        variant.sources.assets?.addGeneratedSourceDirectory(prepare, PrepareUblockTask::outputDir)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.geckoview)

    testImplementation(libs.junit)
}

import com.android.build.api.variant.VariantOutputConfiguration
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

abstract class SyncAppVersionTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    @get:Internal
    abstract val versionPropertiesFile: RegularFileProperty

    @get:OutputFile
    abstract val outputVersionCodeFile: RegularFileProperty

    @get:OutputFile
    abstract val outputVersionNameFile: RegularFileProperty

    @TaskAction
    fun syncVersion() {
        val digest = MessageDigest.getInstance("SHA-256")
        val sortedFiles = sourceFiles.files
            .filter { it.isFile }
            .sortedBy { it.invariantSeparatorsPath }

        val textExtensions = setOf("kt", "kts", "java", "xml", "json", "properties", "txt", "md", "pro", "cfg")
        for (file in sortedFiles) {
            digest.update(file.name.toByteArray(Charsets.UTF_8))
            val rawBytes = file.readBytes()
            val normalizedBytes = if (file.extension.lowercase() in textExtensions) {
                String(rawBytes, Charsets.UTF_8)
                    .replace("\r\n", "\n")
                    .toByteArray(Charsets.UTF_8)
            } else {
                rawBytes
            }
            digest.update(normalizedBytes.size.toString().toByteArray(Charsets.UTF_8))
            digest.update(normalizedBytes)
        }
        val currentHash = digest.digest().joinToString("") { "%02x".format(it) }

        val propsFile = versionPropertiesFile.get().asFile
        val props = Properties()
        if (propsFile.exists()) {
            propsFile.inputStream().use { props.load(it) }
        }

        var code = props.getProperty("versionCode")?.toIntOrNull() ?: 1
        var name = props.getProperty("versionName")?.takeIf { it.isNotBlank() } ?: "$code.0"
        val previousHash = props.getProperty("lastSourceHash").orEmpty()

        if (previousHash.isBlank()) {
            props.setProperty("versionCode", code.toString())
            props.setProperty("versionName", name)
            props.setProperty("lastSourceHash", currentHash)
            propsFile.outputStream().use { props.store(it, "Auto-managed app version") }
        } else if (previousHash != currentHash) {
            code += 1
            val parts = name.trim()
                .removePrefix("v")
                .removePrefix("V")
                .split(".")
                .mapNotNull { it.trim().toIntOrNull() }
            val major = parts.getOrElse(0) { 1 }
            val minor = parts.getOrElse(1) { 0 }
            val nextMinor = minor + 1
            name = if (nextMinor >= 10) "${major + 1}.0" else "$major.$nextMinor"
            props.setProperty("versionCode", code.toString())
            props.setProperty("versionName", name)
            props.setProperty("lastSourceHash", currentHash)
            propsFile.outputStream().use { props.store(it, "Auto-managed app version") }
        }

        outputVersionCodeFile.get().asFile.apply {
            parentFile?.mkdirs()
            writeText(code.toString())
        }
        outputVersionNameFile.get().asFile.apply {
            parentFile?.mkdirs()
            writeText(name)
        }
    }
}

val syncAppVersionTask = tasks.register<SyncAppVersionTask>("syncAppVersion") {
    group = "versioning"
    description = "Synchronizes app versionCode and versionName when source files change."
    sourceFiles.from(fileTree("src"))
    versionPropertiesFile.set(layout.projectDirectory.file("version.properties"))
    outputVersionCodeFile.set(layout.buildDirectory.file("generated/versioning/versionCode.txt"))
    outputVersionNameFile.set(layout.buildDirectory.file("generated/versioning/versionName.txt"))
    outputs.upToDateWhen { false }
}

android {
    namespace = "com.uom.vvdmc.dr"
    compileSdk {
        version = release(37)
    }

    val versionPropsProvider = providers.fileContents(
        layout.projectDirectory.file("version.properties")
    ).asText
    val initialVersionProps = Properties().apply {
        val text = versionPropsProvider.orNull
        if (!text.isNullOrBlank()) {
            load(text.reader())
        }
    }
    val initialVersionCode = initialVersionProps.getProperty("versionCode")?.toIntOrNull() ?: 1
    val initialVersionName = initialVersionProps.getProperty("versionName")
        ?.takeIf { it.isNotBlank() }
        ?: "$initialVersionCode.0"

    defaultConfig {
        applicationId = "com.uom.vvdmc.dr"
        minSdk = 29
        targetSdk = 37
        versionCode = initialVersionCode
        versionName = initialVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "role"
    productFlavors {
        create("admin") {
            dimension = "role"
            buildConfigField("boolean", "ALLOW_ADMIN_ACCESS", "true")
            buildConfigField("String", "APP_ROLE_FLAVOR", "\"admin\"")
        }
        create("employee") {
            dimension = "role"
            buildConfigField("boolean", "ALLOW_ADMIN_ACCESS", "false")
            buildConfigField("String", "APP_ROLE_FLAVOR", "\"employee\"")
        }
    }

    val keystorePropsProvider = providers.fileContents(
        rootProject.layout.projectDirectory.file("keystore.properties")
    ).asText
    val keystoreProps = Properties().apply {
        val text = keystorePropsProvider.orNull
        if (!text.isNullOrBlank()) {
            load(text.reader())
        }
    }
    val releaseKeystorePath = providers.environmentVariable("ANDROID_KEYSTORE_FILE").orNull
        ?: keystoreProps.getProperty("storeFile")
    val releaseStorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
        ?: keystoreProps.getProperty("storePassword")
    val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
        ?: keystoreProps.getProperty("keyAlias")
    val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
        ?: keystoreProps.getProperty("keyPassword")
    val releaseKeystoreFile = releaseKeystorePath?.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
    val hasReleaseSigning = releaseKeystoreFile?.exists() == true &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

androidComponents {
    onVariants { variant ->
        val mainOutput = variant.outputs.singleOrNull {
            it.outputType == VariantOutputConfiguration.OutputType.SINGLE
        } ?: return@onVariants
        mainOutput.versionCode.set(
            syncAppVersionTask.flatMap { task ->
                task.outputVersionCodeFile.map { it.asFile.readText().trim().toInt() }
            }
        )
        mainOutput.versionName.set(
            syncAppVersionTask.flatMap { task ->
                task.outputVersionNameFile.map { it.asFile.readText().trim() }
            }
        )
        val roleFlavor = variant.flavorName?.takeIf { it.isNotBlank() }
        val apkName = when {
            variant.buildType == "release" && roleFlavor != null -> "Daily-Reports-$roleFlavor.apk"
            roleFlavor != null -> "Daily-Reports-$roleFlavor-${variant.buildType}.apk"
            variant.buildType == "release" -> "Daily-Reports.apk"
            else -> "Daily-Reports-${variant.buildType}.apk"
        }
        (mainOutput as? com.android.build.api.variant.impl.VariantOutputImpl)
            ?.outputFileName
            ?.set(apkName)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
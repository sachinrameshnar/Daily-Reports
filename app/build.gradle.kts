import com.android.build.api.variant.VariantOutputConfiguration
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

object AppVersionSupport {
    fun computeSourceFilesHash(files: Iterable<File>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val sortedFiles = files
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
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun parseSemVer(rawVersion: String?): Triple<Int, Int, Int> {
        val core = rawVersion.orEmpty()
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        val parts = core.split(".")
            .mapNotNull { it.trim().toIntOrNull() }
        val major = parts.getOrElse(0) { 1 }.coerceAtLeast(1)
        val minor = parts.getOrElse(1) { 0 }.coerceIn(0, 99)
        val patch = parts.getOrElse(2) { 0 }.coerceIn(0, 99)
        return Triple(major, minor, patch)
    }

    fun formatSemVer(major: Int, minor: Int, patch: Int): String = "$major.$minor.$patch"

    fun computeSemVerCode(major: Int, minor: Int, patch: Int): Int =
        (major * 10000) + (minor * 100) + patch

    fun bumpSemVer(major: Int, minor: Int, patch: Int, level: String): Triple<Int, Int, Int> {
        return when (level.lowercase()) {
            "major" -> Triple(major + 1, 0, 0)
            "minor" -> if (minor >= 99) Triple(major + 1, 0, 0) else Triple(major, minor + 1, 0)
            else -> {
                if (patch >= 99) {
                    if (minor >= 99) Triple(major + 1, 0, 0) else Triple(major, minor + 1, 0)
                } else {
                    Triple(major, minor, patch + 1)
                }
            }
        }
    }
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
        val currentHash = AppVersionSupport.computeSourceFilesHash(sourceFiles.files)

        val propsFile = versionPropertiesFile.get().asFile
        val props = Properties()
        if (propsFile.exists()) {
            propsFile.inputStream().use { props.load(it) }
        }

        val rawName = props.getProperty("versionName")?.takeIf { it.isNotBlank() } ?: "1.0.0"
        val (initMaj, initMin, initPat) = AppVersionSupport.parseSemVer(rawName)
        var name = AppVersionSupport.formatSemVer(initMaj, initMin, initPat)
        var code = AppVersionSupport.computeSemVerCode(initMaj, initMin, initPat)

        val storedCode = props.getProperty("versionCode")?.toIntOrNull() ?: 0
        val previousHash = props.getProperty("lastSourceHash").orEmpty()
        val lastSyncedName = props.getProperty("lastSyncedVersionName")?.takeIf { it.isNotBlank() }.orEmpty()
        val manuallyEditedVersion = lastSyncedName.isNotBlank() && name != lastSyncedName

        var shouldSave = false
        if (previousHash.isBlank()) {
            shouldSave = true
        } else if (manuallyEditedVersion) {
            shouldSave = true
        } else if (previousHash != currentHash) {
            val (bMaj, bMin, bPat) = AppVersionSupport.bumpSemVer(initMaj, initMin, initPat, "patch")
            name = AppVersionSupport.formatSemVer(bMaj, bMin, bPat)
            code = AppVersionSupport.computeSemVerCode(bMaj, bMin, bPat)
            shouldSave = true
        } else if (storedCode != code || rawName != name || lastSyncedName != name) {
            shouldSave = true
        }

        if (shouldSave) {
            props.setProperty("versionCode", code.toString())
            props.setProperty("versionName", name)
            props.setProperty("lastSyncedVersionName", name)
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

abstract class BumpAppVersionTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    @get:Internal
    abstract val versionPropertiesFile: RegularFileProperty

    @get:Input
    abstract val bumpLevel: Property<String>

    @TaskAction
    fun bumpVersion() {
        val currentHash = AppVersionSupport.computeSourceFilesHash(sourceFiles.files)
        val propsFile = versionPropertiesFile.get().asFile
        val props = Properties()
        if (propsFile.exists()) {
            propsFile.inputStream().use { props.load(it) }
        }

        val rawName = props.getProperty("versionName")?.takeIf { it.isNotBlank() } ?: "1.0.0"
        val (maj, min, pat) = AppVersionSupport.parseSemVer(rawName)
        val (newMaj, newMin, newPat) = AppVersionSupport.bumpSemVer(maj, min, pat, bumpLevel.get())
        val newName = AppVersionSupport.formatSemVer(newMaj, newMin, newPat)
        val newCode = AppVersionSupport.computeSemVerCode(newMaj, newMin, newPat)

        props.setProperty("versionCode", newCode.toString())
        props.setProperty("versionName", newName)
        props.setProperty("lastSyncedVersionName", newName)
        props.setProperty("lastSourceHash", currentHash)
        propsFile.outputStream().use { props.store(it, "Auto-managed app version") }
        println("Bumped app version (${bumpLevel.get()}): v$newName (Build $newCode)")
    }
}

val syncAppVersionTask = tasks.register<SyncAppVersionTask>("syncAppVersion") {
    group = "versioning"
    description = "Synchronizes SemVer (MAJOR.MINOR.PATCH) and versionCode (MAJOR*10000 + MINOR*100 + PATCH)."
    sourceFiles.from(fileTree("src"))
    versionPropertiesFile.set(layout.projectDirectory.file("version.properties"))
    outputVersionCodeFile.set(layout.buildDirectory.file("generated/versioning/versionCode.txt"))
    outputVersionNameFile.set(layout.buildDirectory.file("generated/versioning/versionName.txt"))
    outputs.upToDateWhen { false }
}

listOf(
    "bumpMajor" to "major",
    "bumpMinor" to "minor",
    "bumpPatch" to "patch"
).forEach { (taskName, level) ->
    tasks.register<BumpAppVersionTask>(taskName) {
        group = "versioning"
        description = "Bumps the $level version number and recalculates versionCode."
        sourceFiles.from(fileTree("src"))
        versionPropertiesFile.set(layout.projectDirectory.file("version.properties"))
        bumpLevel.set(level)
    }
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
    val initialVersionNameRaw = initialVersionProps.getProperty("versionName")
        ?.takeIf { it.isNotBlank() }
        ?: "1.0.0"
    val (initMaj, initMin, initPat) = AppVersionSupport.parseSemVer(initialVersionNameRaw)
    val initialVersionName = AppVersionSupport.formatSemVer(initMaj, initMin, initPat)
    val initialVersionCode = initialVersionProps.getProperty("versionCode")?.toIntOrNull()
        ?: AppVersionSupport.computeSemVerCode(initMaj, initMin, initPat)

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
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.datastore.preferences.core)
    implementation("androidx.biometric:biometric-ktx:1.2.0-alpha05")
    implementation("androidx.fragment:fragment-ktx:1.8.6")
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
package com.uom.vvdmc.dr.update

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import com.uom.vvdmc.dr.BuildConfig
import com.uom.vvdmc.dr.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class ApkAssetInfo(
    val downloadUrl: String,
    val name: String,
    val sizeBytes: Long
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseTitle: String,
        val releaseNotes: String,
        val apkDownloadUrl: String?,
        val apkName: String?,
        val apkSizeBytes: Long,
        val releasePageUrl: String,
        val adminApkUrl: String? = null,
        val adminApkName: String? = null,
        val adminApkSizeBytes: Long = 0L,
        val employeeApkUrl: String? = null,
        val employeeApkName: String? = null,
        val employeeApkSizeBytes: Long = 0L
    ) : UpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
        val latestRelease: UpdateAvailable? = null
    ) : UpdateCheckResult()

    data class Error(
        val message: String,
        val noReleasePublished: Boolean = false
    ) : UpdateCheckResult()
}

data class PushedAppUpdate(
    val repo: String,
    val version: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long,
    val releasePageUrl: String,
    val pushedAt: Long
) {
    fun toUpdateAvailable(currentVersion: String): UpdateCheckResult.UpdateAvailable {
        return UpdateCheckResult.UpdateAvailable(
            currentVersion = currentVersion,
            latestVersion = version,
            releaseTitle = releaseTitle,
            releaseNotes = releaseNotes,
            apkDownloadUrl = apkDownloadUrl?.takeIf { it.isNotBlank() },
            apkName = apkName?.takeIf { it.isNotBlank() },
            apkSizeBytes = apkSizeBytes,
            releasePageUrl = releasePageUrl
        )
    }
}

data class ParsedUpdateSource(
    val repo: String,
    val directApkUrl: String?,
    val releaseTag: String?,
    val guessedVersion: String?,
    val apkName: String?
)

object AppUpdateManager {
    private const val PREFS_UPDATE = "app_update_prefs"
    private const val KEY_GITHUB_REPO = "github_repo"
    private const val KEY_LAST_ADMIN_INPUT = "last_admin_update_input"
    private const val KEY_PUSHED_REPO = "pushed_update_repo"
    private const val KEY_PUSHED_VERSION = "pushed_update_version"
    private const val KEY_PUSHED_TITLE = "pushed_update_title"
    private const val KEY_PUSHED_NOTES = "pushed_update_notes"
    private const val KEY_PUSHED_APK_URL = "pushed_update_apk_url"
    private const val KEY_PUSHED_APK_NAME = "pushed_update_apk_name"
    private const val KEY_PUSHED_APK_SIZE = "pushed_update_apk_size"
    private const val KEY_PUSHED_PAGE_URL = "pushed_update_page_url"
    private const val KEY_PUSHED_AT = "pushed_update_pushed_at"
    private const val KEY_NOTIFIED_PUSHED_AT = "notified_update_pushed_at"

    private const val UPDATE_CHANNEL_ID = "app_update_alerts_v2"
    private const val LEGACY_UPDATE_CHANNEL_ID = "app_update_alerts"
    private const val UPDATE_NOTIFICATION_ID = 3101

    // Default GitHub repo in "owner/repo" format (can also be updated from the App Update dialog)
    const val DEFAULT_GITHUB_REPO_URL = "https://github.com/sachinrameshnar/Daily-Reports.git"
    const val DEFAULT_GITHUB_REPO = "sachinrameshnar/Daily-Reports"

    fun getCurrentAppVersionName(context: Context): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    fun getCurrentAppVersionCode(context: Context): Long {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            PackageInfoCompat.getLongVersionCode(info)
        } catch (_: Exception) {
            1L
        }
    }

    fun deriveBuildCode(versionName: String): Long {
        val parts = parseVersionParts(versionName)
        if (parts.isEmpty()) return 10000L
        val major = parts.getOrElse(0) { 1 }.toLong().coerceAtLeast(1L)
        val minor = parts.getOrElse(1) { 0 }.toLong().coerceIn(0L, 99L)
        val patch = parts.getOrElse(2) { 0 }.toLong().coerceIn(0L, 99L)
        return (major * 10000L + minor * 100L + patch).coerceAtLeast(1L)
    }

    fun suggestNextVersionName(currentVersion: String): String {
        val parts = parseVersionParts(currentVersion)
        val major = parts.getOrElse(0) { 1 }.coerceAtLeast(1)
        val minor = parts.getOrElse(1) { 0 }.coerceIn(0, 99)
        val patch = parts.getOrElse(2) { 0 }.coerceIn(0, 99)
        return if (patch >= 99) {
            if (minor >= 99) "${major + 1}.0.0" else "$major.${minor + 1}.0"
        } else {
            "$major.$minor.${patch + 1}"
        }
    }

    fun getLastAdminInput(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LAST_ADMIN_INPUT, null).orEmpty().trim()
        if (saved.isNotBlank()) return saved
        val pushedUrl = getPushedUpdate(context)?.apkDownloadUrl.orEmpty()
        if (pushedUrl.isNotBlank()) return pushedUrl
        val repo = getConfiguredRepo(context)
        return if (repo.equals(DEFAULT_GITHUB_REPO, ignoreCase = true) || repo.isBlank()) {
            DEFAULT_GITHUB_REPO_URL
        } else {
            "https://github.com/$repo"
        }
    }

    fun saveLastAdminInput(context: Context, rawInput: String) {
        val prefs = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        prefs.edit {
            val trimmed = rawInput.trim()
            if (trimmed.isNotBlank()) {
                putString(KEY_LAST_ADMIN_INPUT, trimmed)
            } else {
                remove(KEY_LAST_ADMIN_INPUT)
            }
        }
    }

    fun parseUpdateSource(rawInput: String): ParsedUpdateSource {
        val cleaned = rawInput.trim()
        if (cleaned.isBlank()) {
            return ParsedUpdateSource(
                repo = "",
                directApkUrl = null,
                releaseTag = null,
                guessedVersion = null,
                apkName = null
            )
        }

        val repo = normalizeGitHubRepo(cleaned)
        val isHttpUrl = cleaned.startsWith("https://", ignoreCase = true) ||
            cleaned.startsWith("http://", ignoreCase = true)

        val uriPath = try {
            if (isHttpUrl) URL(cleaned).path.orEmpty() else cleaned
        } catch (_: Exception) {
            cleaned
        }
        val pathSegments = uriPath.split("/").filter { it.isNotBlank() }

        // Check for /releases/download/<tag>/<file.apk> or direct .apk URL
        val downloadIdx = pathSegments.indexOfFirst { it.equals("download", ignoreCase = true) }
        val tagFromDownload = if (downloadIdx > 0 &&
            pathSegments[downloadIdx - 1].equals("releases", ignoreCase = true) &&
            downloadIdx + 1 < pathSegments.size
        ) {
            pathSegments[downloadIdx + 1]
        } else {
            null
        }

        val tagIdx = pathSegments.indexOfFirst { it.equals("tag", ignoreCase = true) }
        val tagFromReleasePage = if (tagIdx > 0 &&
            pathSegments[tagIdx - 1].equals("releases", ignoreCase = true) &&
            tagIdx + 1 < pathSegments.size
        ) {
            pathSegments[tagIdx + 1]
        } else {
            null
        }

        val releaseTag = tagFromDownload ?: tagFromReleasePage
        val lastSegment = pathSegments.lastOrNull()?.substringBefore("?")?.substringBefore("#")
        val isDirectApk = isHttpUrl && (
            lastSegment?.endsWith(".apk", ignoreCase = true) == true ||
                tagFromDownload != null
            )

        val guessedFromTag = releaseTag
            ?.removePrefix("v")
            ?.removePrefix("V")
            ?.trim()
            ?.takeIf { it.any(Char::isDigit) }

        val guessedFromFile = if (lastSegment != null && lastSegment.endsWith(".apk", ignoreCase = true)) {
            Regex("(?:v|ver|version)?(\\d+(?:\\.\\d+){0,2})", RegexOption.IGNORE_CASE)
                .find(lastSegment)
                ?.groupValues
                ?.getOrNull(1)
        } else {
            null
        }

        val guessedVersion = guessedFromTag ?: guessedFromFile

        return ParsedUpdateSource(
            repo = repo,
            directApkUrl = if (isDirectApk) cleaned else null,
            releaseTag = releaseTag,
            guessedVersion = guessedVersion,
            apkName = if (isDirectApk && lastSegment?.endsWith(".apk", ignoreCase = true) == true) lastSegment else null
        )
    }

    fun normalizeGitHubRepo(rawInput: String): String {
        var cleaned = rawInput.trim()
        if (cleaned.isBlank()) return ""
        cleaned = cleaned
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = cleaned.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val owner = parts[0].trim()
        val repo = parts[1].trim()
        val validRegex = Regex("^[A-Za-z0-9_.-]+$")
        return if (validRegex.matches(owner) && validRegex.matches(repo)) {
            "$owner/$repo"
        } else {
            ""
        }
    }

    fun getConfiguredRepo(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_GITHUB_REPO, null).orEmpty()
        return normalizeGitHubRepo(saved).ifBlank { normalizeGitHubRepo(DEFAULT_GITHUB_REPO) }
    }

    fun saveConfiguredRepo(context: Context, rawInput: String): String {
        val normalized = normalizeGitHubRepo(rawInput)
        val prefs = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        prefs.edit {
            if (normalized.isNotBlank()) {
                putString(KEY_GITHUB_REPO, normalized)
            } else {
                remove(KEY_GITHUB_REPO)
            }
        }
        return normalized
    }

    const val FLAVOR_ADMIN = "admin"
    const val FLAVOR_EMPLOYEE = "employee"

    private val empTokenRegex = Regex("(^|[^a-z0-9])emp([^a-z0-9]|$)", RegexOption.IGNORE_CASE)

    fun currentFlavor(): String = BuildConfig.APP_ROLE_FLAVOR

    internal fun hasAdminMarker(nameOrFile: String): Boolean {
        return nameOrFile.contains("admin", ignoreCase = true)
    }

    internal fun hasEmployeeMarker(nameOrFile: String): Boolean {
        return nameOrFile.contains("employee", ignoreCase = true) ||
            empTokenRegex.containsMatchIn(nameOrFile)
    }

    fun isApkAllowedForFlavor(
        apkNameOrUrl: String?,
        targetFlavor: String = currentFlavor()
    ): Boolean {
        val fileName = apkNameOrUrl.orEmpty()
            .substringBefore("?")
            .substringBefore("#")
            .substringAfterLast("/")
            .trim()
        if (fileName.isBlank()) return true
        val isAdminApk = hasAdminMarker(fileName)
        val isEmpApk = hasEmployeeMarker(fileName)
        return when (targetFlavor.trim().lowercase()) {
            FLAVOR_EMPLOYEE -> !(isAdminApk && !isEmpApk)
            FLAVOR_ADMIN -> !(isEmpApk && !isAdminApk)
            else -> true
        }
    }

    fun selectApkAsset(
        assets: List<ApkAssetInfo>,
        targetFlavor: String = currentFlavor()
    ): ApkAssetInfo? {
        val validApks = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) && it.downloadUrl.isNotBlank()
        }
        if (validApks.isEmpty()) return null

        val flavor = targetFlavor.trim().lowercase()
        val adminMatches = validApks.filter { hasAdminMarker(it.name) && !hasEmployeeMarker(it.name) }
        val employeeMatches = validApks.filter { hasEmployeeMarker(it.name) && !hasAdminMarker(it.name) }
        val genericMatches = validApks.filter { !hasAdminMarker(it.name) && !hasEmployeeMarker(it.name) }

        fun pickPreferred(candidates: List<ApkAssetInfo>): ApkAssetInfo? {
            if (candidates.isEmpty()) return null
            return candidates.firstOrNull { it.name.contains("release", ignoreCase = true) }
                ?: candidates.firstOrNull { it.name.contains("daily-reports", ignoreCase = true) }
                ?: candidates.first()
        }

        return when (flavor) {
            FLAVOR_ADMIN -> pickPreferred(adminMatches) ?: pickPreferred(genericMatches)
            FLAVOR_EMPLOYEE -> pickPreferred(employeeMatches) ?: pickPreferred(genericMatches)
            else -> pickPreferred(genericMatches) ?: pickPreferred(validApks)
        }
    }

    private fun parseApkAssets(assetsJson: JSONArray?): List<ApkAssetInfo> {
        if (assetsJson == null) return emptyList()
        val list = mutableListOf<ApkAssetInfo>()
        for (i in 0 until assetsJson.length()) {
            val asset = assetsJson.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").trim()
            val url = asset.optString("browser_download_url", "").trim()
            val size = asset.optLong("size", 0L)
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                list.add(ApkAssetInfo(downloadUrl = url, name = name, sizeBytes = size))
            }
        }
        return list
    }

    suspend fun checkForUpdate(
        context: Context,
        repoOverride: String? = null,
        tagOverride: String? = null,
        targetFlavor: String = currentFlavor()
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = normalizeGitHubRepo(repoOverride ?: getConfiguredRepo(context))
        if (repo.isBlank()) {
            return@withContext UpdateCheckResult.Error(
                "GitHub Repository is not configured."
            )
        }

        val currentVersion = getCurrentAppVersionName(context)
        val cleanTag = tagOverride?.trim()?.takeIf { it.isNotBlank() }
        val apiUrl = if (cleanTag != null) {
            "https://api.github.com/repos/$repo/releases/tags/$cleanTag"
        } else {
            "https://api.github.com/repos/$repo/releases?per_page=20"
        }
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "DailyReports-Android")
            }

            val code = connection.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.Error(
                    message = "No release found on GitHub for '$repo'. Please publish a Release with an APK or verify the repository name.",
                    noReleasePublished = true
                )
            }
            if (code == 403 || code == 429) {
                return@withContext UpdateCheckResult.Error(
                    "GitHub API rate limit reached. Please try again in a few minutes."
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "GitHub server error (HTTP $code). Please try again."
                )
            }

            val bodyText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = if (cleanTag != null) {
                JSONObject(bodyText)
            } else {
                val releasesArray = JSONArray(bodyText)
                val candidates = mutableListOf<JSONObject>()
                for (i in 0 until releasesArray.length()) {
                    val obj = releasesArray.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft", false)) continue
                    candidates.add(obj)
                }
                if (candidates.isEmpty()) {
                    return@withContext UpdateCheckResult.Error(
                        message = "No release found on GitHub for '$repo'. Please publish a Release with an APK or verify the repository name.",
                        noReleasePublished = true
                    )
                }
                val stableCandidates = candidates.filterNot { it.optBoolean("prerelease", false) }
                val nonPrePool = stableCandidates.ifEmpty { candidates }
                val flavorApkCandidates = nonPrePool.filter { releaseObj ->
                    val parsedAssets = parseApkAssets(releaseObj.optJSONArray("assets"))
                    selectApkAsset(parsedAssets, targetFlavor) != null
                }
                val anyApkCandidates = nonPrePool.filter { releaseObj ->
                    parseApkAssets(releaseObj.optJSONArray("assets")).isNotEmpty()
                }
                val pool = flavorApkCandidates.ifEmpty { anyApkCandidates }.ifEmpty { nonPrePool }
                pool.reduce { best, current ->
                    val bestVer = best.optString("tag_name", "").trim().removePrefix("v").removePrefix("V")
                    val currVer = current.optString("tag_name", "").trim().removePrefix("v").removePrefix("V")
                    if (currVer.isNotBlank() && isNewerVersion(currVer, bestVer)) current else best
                }
            }

            val rawTag = json.optString("tag_name", "").trim()
            val latestVersion = rawTag.removePrefix("v").removePrefix("V").ifBlank { rawTag }
            val releaseTitle = json.optString("name", "").ifBlank { "v$latestVersion" }
            val releaseNotes = json.optString("body", "").trim()
            val releasePageUrl = json.optString("html_url", "https://github.com/$repo/releases/latest")

            if (latestVersion.isBlank()) {
                return@withContext UpdateCheckResult.Error("Version tag not found in GitHub Release.")
            }

            val parsedAssets = parseApkAssets(json.optJSONArray("assets"))
            val chosenAsset = selectApkAsset(parsedAssets, targetFlavor)
            val adminAsset = selectApkAsset(parsedAssets, FLAVOR_ADMIN)
            val employeeAsset = selectApkAsset(parsedAssets, FLAVOR_EMPLOYEE)

            val releaseInfo = UpdateCheckResult.UpdateAvailable(
                currentVersion = currentVersion,
                latestVersion = latestVersion,
                releaseTitle = releaseTitle,
                releaseNotes = releaseNotes,
                apkDownloadUrl = chosenAsset?.downloadUrl,
                apkName = chosenAsset?.name,
                apkSizeBytes = chosenAsset?.sizeBytes ?: 0L,
                releasePageUrl = releasePageUrl,
                adminApkUrl = adminAsset?.downloadUrl,
                adminApkName = adminAsset?.name,
                adminApkSizeBytes = adminAsset?.sizeBytes ?: 0L,
                employeeApkUrl = employeeAsset?.downloadUrl,
                employeeApkName = employeeAsset?.name,
                employeeApkSizeBytes = employeeAsset?.sizeBytes ?: 0L
            )

            if (isNewerVersion(latestVersion, currentVersion)) {
                releaseInfo
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestVersion = latestVersion,
                    latestRelease = releaseInfo
                )
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(
                "Unable to check for updates. Check your internet connection (${e.localizedMessage ?: "Network error"})."
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var currentUrl = downloadUrl
        var connection: HttpURLConnection? = null
        try {
            var redirects = 0
            while (redirects < 6) {
                connection?.disconnect()
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "DailyReports-Android")
                }
                val code = connection.responseCode
                if (code in 300..399) {
                    val nextLocation = connection.getHeaderField("Location")
                        ?: return@withContext Result.failure(IllegalStateException("Redirect location missing"))
                    currentUrl = URL(URL(currentUrl), nextLocation).toString()
                    redirects++
                } else {
                    break
                }
            }

            val finalConn = connection ?: return@withContext Result.failure(IllegalStateException("Connection error"))
            val code = finalConn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("APK download failed (HTTP $code)"))
            }

            val totalBytes = finalConn.contentLengthLong
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            val apkFile = File(updatesDir, "DailyReports-update.apk")
            if (apkFile.exists()) apkFile.delete()

            val digest = MessageDigest.getInstance("SHA-256")
            finalConn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var bytesRead: Int
                    var lastReportTime = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        digest.update(buffer, 0, bytesRead)
                        downloaded += bytesRead
                        val now = System.currentTimeMillis()
                        if (now - lastReportTime >= 100L || (totalBytes > 0 && downloaded == totalBytes)) {
                            lastReportTime = now
                            val fraction = if (totalBytes > 0) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                -1f
                            }
                            withContext(Dispatchers.Main) {
                                onProgress(fraction, downloaded, totalBytes)
                            }
                        }
                    }
                    output.flush()
                }
            }

            // Verify SHA-256 computed and file is a valid APK zip archive (starts with 'PK')
            val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }
            val header = ByteArray(2)
            val validZip = apkFile.length() > 10_000L && apkFile.inputStream().use {
                it.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
            if (!validZip || sha256Hex.isBlank()) {
                apkFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Downloaded file is not a valid APK. Please verify the GitHub APK link.")
                )
            }
            Result.success(apkFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openUnknownSourcesSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun savePushedUpdate(context: Context, update: PushedAppUpdate): Boolean {
        val prefs = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        val normalizedRepo = normalizeGitHubRepo(update.repo)
        val prevRepo = prefs.getString(KEY_PUSHED_REPO, null).orEmpty()
        val prevVersion = prefs.getString(KEY_PUSHED_VERSION, null).orEmpty()
        val prevTitle = prefs.getString(KEY_PUSHED_TITLE, null).orEmpty()
        val prevNotes = prefs.getString(KEY_PUSHED_NOTES, null).orEmpty()
        val prevUrl = prefs.getString(KEY_PUSHED_APK_URL, null).orEmpty()
        val prevName = prefs.getString(KEY_PUSHED_APK_NAME, null).orEmpty()
        val prevSize = prefs.getLong(KEY_PUSHED_APK_SIZE, 0L)
        val prevPage = prefs.getString(KEY_PUSHED_PAGE_URL, null).orEmpty()
        val prevPushedAt = prefs.getLong(KEY_PUSHED_AT, 0L)

        val newApkUrl = update.apkDownloadUrl.orEmpty()
        val newApkName = update.apkName.orEmpty()

        val changed = prevRepo != normalizedRepo ||
            prevVersion != update.version ||
            prevTitle != update.releaseTitle ||
            prevNotes != update.releaseNotes ||
            prevUrl != newApkUrl ||
            prevName != newApkName ||
            prevSize != update.apkSizeBytes ||
            prevPage != update.releasePageUrl ||
            prevPushedAt != update.pushedAt

        if (changed) {
            prefs.edit {
                putString(KEY_PUSHED_REPO, normalizedRepo)
                putString(KEY_PUSHED_VERSION, update.version)
                putString(KEY_PUSHED_TITLE, update.releaseTitle)
                putString(KEY_PUSHED_NOTES, update.releaseNotes)
                putString(KEY_PUSHED_APK_URL, newApkUrl)
                putString(KEY_PUSHED_APK_NAME, newApkName)
                putLong(KEY_PUSHED_APK_SIZE, update.apkSizeBytes)
                putString(KEY_PUSHED_PAGE_URL, update.releasePageUrl)
                putLong(KEY_PUSHED_AT, update.pushedAt)
                if (normalizedRepo.isNotBlank()) {
                    putString(KEY_GITHUB_REPO, normalizedRepo)
                }
            }
        }
        return changed
    }

    fun getPushedUpdate(context: Context): PushedAppUpdate? {
        val prefs = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        val version = prefs.getString(KEY_PUSHED_VERSION, null)?.trim().orEmpty()
        val pushedAt = prefs.getLong(KEY_PUSHED_AT, 0L)
        if (version.isBlank() || pushedAt <= 0L) return null

        val repo = normalizeGitHubRepo(prefs.getString(KEY_PUSHED_REPO, null).orEmpty())
            .ifBlank { getConfiguredRepo(context) }
        return PushedAppUpdate(
            repo = repo,
            version = version,
            releaseTitle = prefs.getString(KEY_PUSHED_TITLE, null).orEmpty().ifBlank { "v$version" },
            releaseNotes = prefs.getString(KEY_PUSHED_NOTES, null).orEmpty(),
            apkDownloadUrl = prefs.getString(KEY_PUSHED_APK_URL, null)?.takeIf { it.isNotBlank() },
            apkName = prefs.getString(KEY_PUSHED_APK_NAME, null)?.takeIf { it.isNotBlank() },
            apkSizeBytes = prefs.getLong(KEY_PUSHED_APK_SIZE, 0L),
            releasePageUrl = prefs.getString(KEY_PUSHED_PAGE_URL, null).orEmpty()
                .ifBlank { if (repo.isNotBlank()) "https://github.com/$repo/releases/latest" else "" },
            pushedAt = pushedAt
        )
    }

    fun getPendingPushedUpdateForCurrentApp(context: Context): PushedAppUpdate? {
        val pushed = getPushedUpdate(context) ?: return null
        val currentVersion = getCurrentAppVersionName(context)
        if (!isNewerVersion(pushed.version, currentVersion)) return null
        val apkCandidate = pushed.apkName ?: pushed.apkDownloadUrl
        if (!isApkAllowedForFlavor(apkCandidate, currentFlavor())) return null
        return pushed
    }

    fun notifyIfNewPushedUpdate(context: Context, update: PushedAppUpdate) {
        if (update.pushedAt <= 0L || update.version.isBlank()) return
        val currentVersion = getCurrentAppVersionName(context)
        if (!isNewerVersion(update.version, currentVersion)) return
        val apkCandidate = update.apkName ?: update.apkDownloadUrl
        if (!isApkAllowedForFlavor(apkCandidate, currentFlavor())) return

        val authPrefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val sessionRole = authPrefs.getString("session_role", "NONE") ?: "NONE"
        if (sessionRole != "EMPLOYEE") return

        val prefs = context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
        val lastNotified = prefs.getLong(KEY_NOTIFIED_PUSHED_AT, 0L)
        if (lastNotified == update.pushedAt) return

        showUpdateNotification(context, update)
        prefs.edit { putLong(KEY_NOTIFIED_PUSHED_AT, update.pushedAt) }
    }

    private fun ensureUpdateChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.deleteNotificationChannel(LEGACY_UPDATE_CHANNEL_ID)
        if (nm.getNotificationChannel(UPDATE_CHANNEL_ID) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                UPDATE_CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for new app updates pushed by Admin"
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            nm.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    private fun showUpdateNotification(context: Context, update: PushedAppUpdate) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureUpdateChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "Admin pushed Daily Reports v${update.version}. Tap to download and install."
        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("New App Update Available (v${update.version})")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
    }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = parseVersionParts(remote)
        val currentParts = parseVersionParts(current)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return remote.trim() != current.trim()
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        val core = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return core.split(".")
            .mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
    }
}

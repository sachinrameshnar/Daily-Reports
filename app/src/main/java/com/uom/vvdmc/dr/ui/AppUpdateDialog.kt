package com.uom.vvdmc.dr.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.update.AppUpdateManager
import com.uom.vvdmc.dr.update.PushedAppUpdate
import com.uom.vvdmc.dr.update.UpdateCheckResult
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private sealed class UpdateDialogState {
    data object AdminPanel : UpdateDialogState()
    data object Checking : UpdateDialogState()
    data class UpToDate(val currentVersion: String) : UpdateDialogState()
    data class Available(val info: UpdateCheckResult.UpdateAvailable) : UpdateDialogState()
    data class Downloading(val info: UpdateCheckResult.UpdateAvailable) : UpdateDialogState()
    data class ReadyToInstall(val info: UpdateCheckResult.UpdateAvailable, val apkFile: File) : UpdateDialogState()
    data class Failed(val message: String) : UpdateDialogState()
}

@Composable
fun AppUpdateDialog(
    isAdmin: Boolean,
    preloadedAvailable: UpdateCheckResult.UpdateAvailable? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val effectiveIsAdmin = isAdmin && RoleAccessController.isAdminSession(context)
    val coroutineScope = rememberCoroutineScope()
    val currentVersion = remember { AppUpdateManager.getCurrentAppVersionName(context) }
    val currentVersionCode = remember { AppUpdateManager.getCurrentAppVersionCode(context) }
    val appUpdateSyncVersion by FirestoreSyncManager.appUpdateSyncVersion.collectAsState()

    var lastPushedVersion by remember {
        mutableStateOf(AppUpdateManager.getPushedUpdate(context)?.version.orEmpty())
    }

    // Admin inputs
    val savedPushed = remember { AppUpdateManager.getPushedUpdate(context) }
    var adminLinkInput by remember { mutableStateOf(AppUpdateManager.getLastAdminInput(context)) }
    val suggestedNextVersion = remember(currentVersion) {
        AppUpdateManager.suggestNextVersionName(currentVersion)
    }
    var adminVersionInput by remember {
        mutableStateOf(
            savedPushed?.version?.takeIf { it.isNotBlank() }
                ?: AppUpdateManager.parseUpdateSource(adminLinkInput).guessedVersion
                ?: suggestedNextVersion
        )
    }
    var adminNotesInput by remember {
        mutableStateOf(savedPushed?.releaseNotes.orEmpty())
    }
    var fetchedApkSize by remember { mutableLongStateOf(savedPushed?.apkSizeBytes ?: 0L) }
    var fetchedApkName by remember { mutableStateOf(savedPushed?.apkName) }
    var fetchedPageUrl by remember { mutableStateOf(savedPushed?.releasePageUrl.orEmpty()) }
    var fetchedAdminApkUrl by remember { mutableStateOf<String?>(null) }
    var fetchedAdminApkName by remember { mutableStateOf<String?>(null) }
    var fetchedAdminApkSize by remember { mutableLongStateOf(0L) }
    var fetchedAdminVersion by remember { mutableStateOf<String?>(null) }
    var isFetchingGitHub by remember { mutableStateOf(false) }
    var isPushingUpdate by remember { mutableStateOf(false) }
    var adminStatusMsg by remember { mutableStateOf<String?>(null) }
    var adminErrorMsg by remember { mutableStateOf<String?>(null) }

    var state by remember {
        mutableStateOf<UpdateDialogState>(
            when {
                preloadedAvailable != null -> UpdateDialogState.Available(preloadedAvailable)
                effectiveIsAdmin -> UpdateDialogState.AdminPanel
                else -> UpdateDialogState.Checking
            }
        )
    }

    var downloadProgress by remember { mutableFloatStateOf(-1f) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(0L) }
    var needsInstallPermission by remember { mutableStateOf(false) }

    LaunchedEffect(appUpdateSyncVersion) {
        lastPushedVersion = AppUpdateManager.getPushedUpdate(context)?.version.orEmpty()
    }

    fun checkEmployeeUpdates() {
        state = UpdateDialogState.Checking
        coroutineScope.launch {
            FirestoreSyncManager.refreshAppUpdateFromCloud(context)
            val pushed = AppUpdateManager.getPendingPushedUpdateForCurrentApp(context)
            if (pushed != null) {
                state = UpdateDialogState.Available(pushed.toUpdateAvailable(currentVersion))
                return@launch
            }

            val repo = AppUpdateManager.getConfiguredRepo(context)
            if (repo.isBlank()) {
                state = UpdateDialogState.UpToDate(currentVersion)
                return@launch
            }

            state = when (val res = AppUpdateManager.checkForUpdate(context, repo)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    if (!RoleAccessController.isAdminFlavor() && res.apkDownloadUrl.isNullOrBlank()) {
                        UpdateDialogState.UpToDate(currentVersion)
                    } else {
                        UpdateDialogState.Available(res)
                    }
                }
                is UpdateCheckResult.UpToDate -> UpdateDialogState.UpToDate(res.currentVersion)
                is UpdateCheckResult.Error -> {
                    if (res.noReleasePublished) {
                        UpdateDialogState.UpToDate(currentVersion)
                    } else {
                        UpdateDialogState.Failed(
                            "Unable to check for updates. Please check your internet connection."
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!effectiveIsAdmin && preloadedAvailable == null) {
            checkEmployeeUpdates()
        }
    }

    fun startDownloadAndInstall(info: UpdateCheckResult.UpdateAvailable) {
        val url = info.apkDownloadUrl
        if (url.isNullOrBlank()) {
            if (RoleAccessController.isAdminFlavor() && info.releasePageUrl.isNotBlank()) {
                val intent = Intent(Intent.ACTION_VIEW, info.releasePageUrl.toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } else {
                state = UpdateDialogState.Failed("APK download link is not available for this app build.")
            }
            return
        }

        state = UpdateDialogState.Downloading(info)
        downloadProgress = -1f
        downloadedBytes = 0L
        totalBytes = info.apkSizeBytes

        coroutineScope.launch {
            val result = AppUpdateManager.downloadApk(context, url) { progress, dlBytes, totBytes ->
                downloadProgress = progress
                downloadedBytes = dlBytes
                totalBytes = totBytes
            }
            result.onSuccess { apkFile ->
                state = UpdateDialogState.ReadyToInstall(info, apkFile)
                if (AppUpdateManager.canInstallPackages(context)) {
                    needsInstallPermission = false
                    if (!AppUpdateManager.installApk(context, apkFile)) {
                        Toast.makeText(context, "Could not open APK installer.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    needsInstallPermission = true
                }
            }.onFailure { e ->
                state = UpdateDialogState.Failed(
                    "APK download failed: ${e.localizedMessage ?: "Error"}"
                )
            }
        }
    }

    fun fetchFromGitHubForAdmin(rawLink: String) {
        if (!RoleAccessController.isAdminSession(context)) return
        val parsed = AppUpdateManager.parseUpdateSource(rawLink)
        val repoToCheck = parsed.repo.ifBlank { AppUpdateManager.getConfiguredRepo(context) }
        if (repoToCheck.isBlank()) {
            adminErrorMsg = "Please enter a valid GitHub link or owner/repo."
            return
        }
        isFetchingGitHub = true
        adminErrorMsg = null
        adminStatusMsg = null
        coroutineScope.launch {
            // Always fetch the latest release from GitHub and resolve Employee APK for push + Admin APK for self-update
            val res = AppUpdateManager.checkForUpdate(
                context = context,
                repoOverride = repoToCheck,
                tagOverride = null,
                targetFlavor = AppUpdateManager.FLAVOR_EMPLOYEE
            )
            if (res is UpdateCheckResult.Error) {
                adminErrorMsg = res.message
            } else {
                val release = when (res) {
                    is UpdateCheckResult.UpdateAvailable -> res
                    is UpdateCheckResult.UpToDate -> res.latestRelease
                    is UpdateCheckResult.Error -> null
                }
                if (release != null) {
                    val empApkUrl = release.employeeApkUrl
                        ?: release.apkDownloadUrl?.takeIf {
                            AppUpdateManager.isApkAllowedForFlavor(
                                release.apkName ?: it,
                                AppUpdateManager.FLAVOR_EMPLOYEE
                            )
                        }
                    if (!empApkUrl.isNullOrBlank()) {
                        adminLinkInput = empApkUrl
                    }
                    adminVersionInput = release.latestVersion
                    adminNotesInput = release.releaseNotes
                    fetchedApkSize = if (release.employeeApkUrl != null) {
                        release.employeeApkSizeBytes
                    } else {
                        release.apkSizeBytes
                    }
                    fetchedApkName = release.employeeApkName ?: release.apkName
                    fetchedPageUrl = release.releasePageUrl
                    fetchedAdminApkUrl = release.adminApkUrl
                    fetchedAdminApkName = release.adminApkName
                    fetchedAdminApkSize = release.adminApkSizeBytes
                    fetchedAdminVersion = release.latestVersion

                    if (empApkUrl.isNullOrBlank()) {
                        adminErrorMsg = "GitHub Release v${release.latestVersion} was found, but no Employee APK is attached."
                    } else {
                        val isNewForPush = lastPushedVersion.isBlank() ||
                            AppUpdateManager.isNewerVersion(release.latestVersion, lastPushedVersion)
                        val empLabel = fetchedApkName ?: "Employee APK"
                        val adminLabel = fetchedAdminApkName?.let { " | Admin: $it" }.orEmpty()
                        adminStatusMsg = if (isNewForPush) {
                            "New update v${release.latestVersion} fetched ($empLabel$adminLabel)! Tap below to push to Employees."
                        } else {
                            "GitHub Release v${release.latestVersion} fetched ($empLabel$adminLabel)."
                        }
                    }
                } else if (res is UpdateCheckResult.UpToDate) {
                    adminStatusMsg = "Release v${res.latestVersion} found."
                }
            }
            isFetchingGitHub = false
        }
    }

    fun pushResolvedUpdate(
        repo: String,
        version: String,
        releaseTitle: String,
        releaseNotes: String,
        apkUrl: String,
        apkName: String?,
        apkSizeBytes: Long,
        releasePageUrl: String
    ) {
        val pushed = PushedAppUpdate(
            repo = repo,
            version = version,
            releaseTitle = releaseTitle,
            releaseNotes = releaseNotes,
            apkDownloadUrl = apkUrl,
            apkName = apkName,
            apkSizeBytes = apkSizeBytes,
            releasePageUrl = releasePageUrl,
            pushedAt = System.currentTimeMillis()
        )
        AppUpdateManager.saveLastAdminInput(context, apkUrl)
        if (repo.isNotBlank()) {
            AppUpdateManager.saveConfiguredRepo(context, repo)
        }
        adminErrorMsg = null
        isPushingUpdate = true
        FirestoreSyncManager.pushAppUpdateToEmployees(
            update = pushed,
            onSuccess = {
                isPushingUpdate = false
                lastPushedVersion = version
                adminStatusMsg = "Update v$version pushed to Employees successfully!"
                Toast.makeText(
                    context,
                    "Update v$version pushed to Employees!",
                    Toast.LENGTH_LONG
                ).show()
            },
            onQueuedOffline = {
                isPushingUpdate = false
                lastPushedVersion = version
                adminStatusMsg = "Update v$version will be sent to Employees once online."
            }
        )
    }

    fun pushAdminUpdate() {
        if (!RoleAccessController.isAdminSession(context)) {
            adminErrorMsg = "Admin permission required."
            return
        }
        val rawLink = adminLinkInput.trim()
        val parsed = AppUpdateManager.parseUpdateSource(rawLink)
        val cleanVersion = adminVersionInput.trim().removePrefix("v").removePrefix("V")

        if (rawLink.isBlank()) {
            adminErrorMsg = "Please enter a GitHub APK download link or Repo URL."
            return
        }
        if (cleanVersion.isBlank()) {
            adminErrorMsg = "Please enter the new App Version (e.g., 3.0)."
            return
        }

        // If Admin pasted a repo URL (not a direct .apk link), fetch Employee APK from GitHub first
        if (parsed.directApkUrl == null) {
            if (parsed.repo.isBlank()) {
                adminErrorMsg = "Please enter a valid GitHub APK link (https://github.com/.../*.apk)."
                return
            }
            isFetchingGitHub = true
            adminErrorMsg = null
            coroutineScope.launch {
                val res = AppUpdateManager.checkForUpdate(
                    context = context,
                    repoOverride = parsed.repo,
                    tagOverride = parsed.releaseTag,
                    targetFlavor = AppUpdateManager.FLAVOR_EMPLOYEE
                )
                isFetchingGitHub = false
                val release = when (res) {
                    is UpdateCheckResult.UpdateAvailable -> res
                    is UpdateCheckResult.UpToDate -> res.latestRelease
                    is UpdateCheckResult.Error -> {
                        adminErrorMsg = res.message
                        null
                    }
                } ?: return@launch

                fetchedAdminApkUrl = release.adminApkUrl
                fetchedAdminApkName = release.adminApkName
                fetchedAdminApkSize = release.adminApkSizeBytes
                fetchedAdminVersion = release.latestVersion

                val empApkUrl = release.employeeApkUrl
                    ?: release.apkDownloadUrl?.takeIf {
                        AppUpdateManager.isApkAllowedForFlavor(
                            release.apkName ?: it,
                            AppUpdateManager.FLAVOR_EMPLOYEE
                        )
                    }
                if (empApkUrl.isNullOrBlank()) {
                    adminErrorMsg = "No Employee .apk file found in this GitHub Release. Please attach Daily-Reports-employee.apk."
                    return@launch
                }

                adminLinkInput = empApkUrl
                adminVersionInput = release.latestVersion
                val finalNotes = adminNotesInput.trim().ifBlank { release.releaseNotes }
                pushResolvedUpdate(
                    repo = parsed.repo,
                    version = release.latestVersion,
                    releaseTitle = release.releaseTitle,
                    releaseNotes = finalNotes,
                    apkUrl = empApkUrl,
                    apkName = release.employeeApkName ?: release.apkName,
                    apkSizeBytes = if (release.employeeApkUrl != null) release.employeeApkSizeBytes else release.apkSizeBytes,
                    releasePageUrl = release.releasePageUrl
                )
            }
            return
        }

        // Direct APK link flow: never push an Admin-only APK to Employees
        val directApkUrl = parsed.directApkUrl
        if (!AppUpdateManager.isApkAllowedForFlavor(parsed.apkName ?: directApkUrl, AppUpdateManager.FLAVOR_EMPLOYEE)) {
            if (parsed.repo.isNotBlank()) {
                isFetchingGitHub = true
                adminErrorMsg = null
                coroutineScope.launch {
                    val res = AppUpdateManager.checkForUpdate(
                        context = context,
                        repoOverride = parsed.repo,
                        tagOverride = parsed.releaseTag,
                        targetFlavor = AppUpdateManager.FLAVOR_EMPLOYEE
                    )
                    isFetchingGitHub = false
                    val release = when (res) {
                        is UpdateCheckResult.UpdateAvailable -> res
                        is UpdateCheckResult.UpToDate -> res.latestRelease
                        is UpdateCheckResult.Error -> {
                            adminErrorMsg = res.message
                            null
                        }
                    } ?: return@launch

                    val empApkUrl = release.employeeApkUrl
                        ?: release.apkDownloadUrl?.takeIf {
                            AppUpdateManager.isApkAllowedForFlavor(
                                release.apkName ?: it,
                                AppUpdateManager.FLAVOR_EMPLOYEE
                            )
                        }
                    if (empApkUrl.isNullOrBlank()) {
                        adminErrorMsg = "The pasted link is for the Admin APK, and no Employee APK was found in this GitHub release."
                        return@launch
                    }

                    fetchedAdminApkUrl = release.adminApkUrl ?: directApkUrl
                    fetchedAdminApkName = release.adminApkName ?: parsed.apkName
                    fetchedAdminApkSize = release.adminApkSizeBytes
                    fetchedAdminVersion = release.latestVersion

                    adminLinkInput = empApkUrl
                    val buildCode = AppUpdateManager.deriveBuildCode(cleanVersion)
                    val notes = adminNotesInput.trim().ifBlank {
                        release.releaseNotes.ifBlank {
                            "Update v$cleanVersion (build $buildCode) is ready to install."
                        }
                    }
                    pushResolvedUpdate(
                        repo = parsed.repo,
                        version = cleanVersion,
                        releaseTitle = "v$cleanVersion",
                        releaseNotes = notes,
                        apkUrl = empApkUrl,
                        apkName = release.employeeApkName ?: release.apkName,
                        apkSizeBytes = if (release.employeeApkUrl != null) release.employeeApkSizeBytes else release.apkSizeBytes,
                        releasePageUrl = release.releasePageUrl
                    )
                }
                return
            } else {
                adminErrorMsg = "Cannot push an Admin APK to Employees. Please paste the Employee APK link."
                return
            }
        }

        val buildCode = AppUpdateManager.deriveBuildCode(cleanVersion)
        val notes = adminNotesInput.trim().ifBlank {
            "Update v$cleanVersion (build $buildCode) is ready to install."
        }
        val pageUrl = fetchedPageUrl.ifBlank {
            if (parsed.repo.isNotBlank()) "https://github.com/${parsed.repo}/releases/latest" else directApkUrl
        }
        pushResolvedUpdate(
            repo = parsed.repo,
            version = cleanVersion,
            releaseTitle = "v$cleanVersion",
            releaseNotes = notes,
            apkUrl = directApkUrl,
            apkName = parsed.apkName ?: fetchedApkName,
            apkSizeBytes = fetchedApkSize,
            releasePageUrl = pageUrl
        )
    }

    AlertDialog(
        onDismissRequest = {
            if (state !is UpdateDialogState.Downloading) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 520.dp),
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            when (val s = state) {
                is UpdateDialogState.Available -> {
                    Text(
                        text = "Update Available – v${s.info.latestVersion}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is UpdateDialogState.AdminPanel -> {
                    Text(
                        text = "Push App Update (Admin)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    Text(
                        text = "App Update Check",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (val s = state) {
                    UpdateDialogState.AdminPanel -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Installed: v$currentVersion ($currentVersionCode)",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (lastPushedVersion.isNotBlank()) {
                                    Text(
                                        text = "Currently pushed to Employees: v$lastPushedVersion",
                                        fontSize = 12.sp,
                                        color = Color(0xFF2E7D32),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = adminLinkInput,
                            onValueChange = { newValue ->
                                adminLinkInput = newValue
                                adminErrorMsg = null
                                adminStatusMsg = null
                                fetchedAdminApkUrl = null
                                fetchedAdminApkName = null
                                fetchedAdminApkSize = 0L
                                fetchedAdminVersion = null
                                val parsed = AppUpdateManager.parseUpdateSource(newValue)
                                if (!parsed.guessedVersion.isNullOrBlank()) {
                                    adminVersionInput = parsed.guessedVersion
                                }
                            },
                            label = { Text("GitHub Employee APK Link or Repo URL") },
                            placeholder = {
                                Text("https://github.com/.../releases/download/v2.0/Daily-Reports-employee.apk")
                            },
                            minLines = 1,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = adminVersionInput,
                                onValueChange = {
                                    adminVersionInput = it
                                    adminErrorMsg = null
                                },
                                label = { Text("New Version") },
                                placeholder = { Text(suggestedNextVersion) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            val parsedRepo = AppUpdateManager.parseUpdateSource(adminLinkInput).repo
                                .ifBlank { AppUpdateManager.getConfiguredRepo(context) }
                            if (parsedRepo.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        fetchFromGitHubForAdmin(adminLinkInput)
                                    },
                                    enabled = !isFetchingGitHub && !isPushingUpdate
                                ) {
                                    if (isFetchingGitHub) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Check GitHub", fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = adminNotesInput,
                            onValueChange = { adminNotesInput = it },
                            label = { Text("What's New (Optional)") },
                            placeholder = { Text("Write release notes or changes here...") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!adminErrorMsg.isNullOrBlank()) {
                            Text(
                                text = adminErrorMsg!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.5.sp
                            )
                        }

                        if (!adminStatusMsg.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = adminStatusMsg!!,
                                    color = Color(0xFF2E7D32),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Button(
                            onClick = {
                                AppHaptics.trigger(context)
                                pushAdminUpdate()
                            },
                            enabled = !isPushingUpdate && !isFetchingGitHub,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isPushingUpdate) "Pushing..." else "Push Update to Employees"
                            )
                        }

                        // If Admin entered a newer version than Admin's own installed app, allow updating this Admin phone using the Admin APK
                        val cleanVer = adminVersionInput.trim().removePrefix("v").removePrefix("V")
                        val parsedForSelf = AppUpdateManager.parseUpdateSource(adminLinkInput)
                        val directApk = parsedForSelf.directApkUrl
                        val selfApkUrl = fetchedAdminApkUrl?.takeIf { fetchedAdminVersion == cleanVer }
                            ?: directApk?.takeIf {
                                AppUpdateManager.isApkAllowedForFlavor(
                                    parsedForSelf.apkName ?: it,
                                    AppUpdateManager.currentFlavor()
                                )
                            }
                        val canSelfUpdateFromRepo = parsedForSelf.repo.isNotBlank()
                        if (cleanVer.isNotBlank() &&
                            AppUpdateManager.isNewerVersion(cleanVer, currentVersion) &&
                            (!selfApkUrl.isNullOrBlank() || canSelfUpdateFromRepo)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    AppHaptics.trigger(context)
                                    val buildCode = AppUpdateManager.deriveBuildCode(cleanVer)
                                    val fallbackNotes = adminNotesInput.trim().ifBlank {
                                        "Update v$cleanVer (build $buildCode) is ready to install."
                                    }
                                    if (!selfApkUrl.isNullOrBlank()) {
                                        val info = UpdateCheckResult.UpdateAvailable(
                                            currentVersion = currentVersion,
                                            latestVersion = cleanVer,
                                            releaseTitle = "v$cleanVer",
                                            releaseNotes = fallbackNotes,
                                            apkDownloadUrl = selfApkUrl,
                                            apkName = fetchedAdminApkName ?: AppUpdateManager.parseUpdateSource(selfApkUrl).apkName,
                                            apkSizeBytes = if (selfApkUrl == fetchedAdminApkUrl) fetchedAdminApkSize else fetchedApkSize,
                                            releasePageUrl = fetchedPageUrl.ifBlank { selfApkUrl }
                                        )
                                        startDownloadAndInstall(info)
                                    } else {
                                        isFetchingGitHub = true
                                        adminErrorMsg = null
                                        coroutineScope.launch {
                                            val res = AppUpdateManager.checkForUpdate(
                                                context = context,
                                                repoOverride = parsedForSelf.repo,
                                                tagOverride = parsedForSelf.releaseTag,
                                                targetFlavor = AppUpdateManager.currentFlavor()
                                            )
                                            isFetchingGitHub = false
                                            val release = when (res) {
                                                is UpdateCheckResult.UpdateAvailable -> res
                                                is UpdateCheckResult.UpToDate -> res.latestRelease
                                                is UpdateCheckResult.Error -> {
                                                    adminErrorMsg = res.message
                                                    null
                                                }
                                            } ?: return@launch

                                            val resolvedAdminUrl = release.adminApkUrl ?: release.apkDownloadUrl
                                            if (resolvedAdminUrl.isNullOrBlank()) {
                                                adminErrorMsg = "Admin APK was not found in GitHub release v${release.latestVersion}."
                                            } else {
                                                startDownloadAndInstall(
                                                    release.copy(
                                                        apkDownloadUrl = resolvedAdminUrl,
                                                        apkName = release.adminApkName ?: release.apkName,
                                                        apkSizeBytes = if (release.adminApkUrl != null) release.adminApkSizeBytes else release.apkSizeBytes
                                                    )
                                                )
                                            }
                                        }
                                    }
                                },
                                enabled = !isFetchingGitHub && !isPushingUpdate,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Update This Phone (v$cleanVer)")
                            }
                        }
                    }

                    UpdateDialogState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Checking for updates...",
                                fontSize = 14.sp
                            )
                        }
                    }

                    is UpdateDialogState.UpToDate -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "Your app is already up to date (v${s.currentVersion})!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    is UpdateDialogState.Available -> {
                        val info = s.info
                        val newBuildCode = AppUpdateManager.deriveBuildCode(info.latestVersion)
                        val notesText = info.releaseNotes.trim().ifBlank {
                            "Update v${info.latestVersion} (build $newBuildCode) is ready to install."
                        }

                        Text(
                            text = "Installed: v$currentVersion ($currentVersionCode) \u2192 New: v${info.latestVersion} ($newBuildCode)",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "What's New",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = notesText,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 19.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "SHA-256 verification enabled",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is UpdateDialogState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Downloading v${s.info.latestVersion}...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (downloadProgress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val dlMb = downloadedBytes / (1024.0 * 1024.0)
                                val totMb = totalBytes / (1024.0 * 1024.0)
                                val pct = (downloadProgress * 100).toInt()
                                Text(
                                    text = String.format(Locale.US, "%d%% (%.2f / %.2f MB)", pct, dlMb, totMb),
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }

                    is UpdateDialogState.ReadyToInstall -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "APK downloaded and SHA-256 verified (v${s.info.latestVersion}).",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (needsInstallPermission || !AppUpdateManager.canInstallPackages(context)) {
                                Text(
                                    text = "Please allow 'Install unknown apps' permission to install the update, then tap Install Update.",
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        AppUpdateManager.openUnknownSourcesSettings(context)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Open Permission Settings")
                                }
                            }
                        }
                    }

                    is UpdateDialogState.Failed -> {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = s.message,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (val s = state) {
                is UpdateDialogState.Available -> {
                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            startDownloadAndInstall(s.info)
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Now")
                    }
                }

                is UpdateDialogState.ReadyToInstall -> {
                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            if (AppUpdateManager.canInstallPackages(context)) {
                                needsInstallPermission = false
                                AppUpdateManager.installApk(context, s.apkFile)
                            } else {
                                needsInstallPermission = true
                                AppUpdateManager.openUnknownSourcesSettings(context)
                            }
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Install Update")
                    }
                }

                is UpdateDialogState.UpToDate,
                is UpdateDialogState.Failed -> {
                    if (!effectiveIsAdmin) {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                checkEmployeeUpdates()
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Again")
                        }
                    } else if (s is UpdateDialogState.Failed && preloadedAvailable != null) {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                startDownloadAndInstall(preloadedAvailable)
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }

                else -> Unit
            }
        },
        dismissButton = {
            if (state !is UpdateDialogState.Downloading) {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    onDismiss()
                }) {
                    Text(
                        when (state) {
                            is UpdateDialogState.Available -> "Later"
                            else -> "Close"
                        }
                    )
                }
            }
        }
    )
}

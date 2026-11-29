package dev.anilbeesetti.nextplayer.feature.iptv.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import dev.anilbeesetti.nextplayer.core.ui.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

// ── In-app updater (GitHub Releases) ──────────────────────────────────────────
// Same flow as Overclock's: checks github.com/SeveriT/Overtime-Android for a newer release when the
// app comes on screen (at most once a day), downloads the APK in the background and offers
// "Update ready". Release APKs are all signed with the Overtime key, so the update installs over the
// existing app and keeps its data. Releases carry one APK per ABI plus a universal one; the one for
// this phone's ABI is picked.

private const val RELEASES_API = "https://api.github.com/repos/SeveriT/Overtime-Android/releases/latest"
private const val USER_AGENT = "Overtime-Android" // GitHub requires a User-Agent
private const val PREFS = "app_updater"
private const val PREF_SKIPPED = "skipped_version"
private const val PREF_LAST_AUTO_CHECK = "last_auto_check_ms"

/** Only the published app updates itself; debug builds have their own package name. */
private const val RELEASE_PACKAGE = "fi.severi.overtime"

/** Thrown when the phone is too full to download or install the update. */
class NotEnoughStorageException(val neededBytes: Long) : Exception("Not enough free storage")

/** A newer release found on GitHub. */
data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(val info: UpdateInfo, val currentVersion: String) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float, val downloadedBytes: Long) : UpdateState

    /** Downloaded in the background; waiting for the user to tap Install. */
    data class ReadyToInstall(val info: UpdateInfo, val apk: File, val currentVersion: String) : UpdateState
    data class NeedsInstallPermission(val apk: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

object AppUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    /** Automatic checks at most this often; the last one is stored, so it holds across restarts. */
    private const val AUTO_CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L

    /** Download + installer copy + unpacked app: roughly 3× the APK size. */
    private const val INSTALL_SPACE_FACTOR = 3L

    fun installedVersion(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * Automatic check whenever the app comes on screen, at most once a day. Silent on errors and
     * "up to date", and quiet about a skipped version. A newer release is downloaded right away (on
     * any network) and offered as "Update ready".
     */
    fun autoCheck(context: Context) {
        val appContext = context.applicationContext
        if (appContext.packageName != RELEASE_PACKAGE) return
        val now = System.currentTimeMillis()
        val prefs = prefs(appContext)
        if (now - prefs.getLong(PREF_LAST_AUTO_CHECK, 0L) in 0 until AUTO_CHECK_INTERVAL_MS) return
        // Don't interrupt an update dialog or download that's already on screen
        if (_state.value !is UpdateState.Idle) return
        prefs.edit().putLong(PREF_LAST_AUTO_CHECK, now).apply()
        scope.launch {
            val info = runCatching { fetchLatest() }.getOrNull() ?: return@launch
            val current = installedVersion(appContext)
            if (!isNewer(info.version, current) || prefs.getString(PREF_SKIPPED, null) == info.version) return@launch
            try {
                val apk = downloadApk(appContext, info, reportProgress = false)
                _state.value = UpdateState.ReadyToInstall(info, apk, current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AppUpdater", "Background update download failed", e)
                _state.value = UpdateState.Available(info, current) // fall back to asking
            }
        }
    }

    /** Manual check from Settings: always hits GitHub and always reports the result. */
    fun checkNow(context: Context) {
        val appContext = context.applicationContext
        _state.value = UpdateState.Checking
        scope.launch {
            val current = installedVersion(appContext)
            _state.value = try {
                val info = fetchLatest()
                if (info != null && isNewer(info.version, current)) {
                    UpdateState.Available(info, current)
                } else {
                    UpdateState.UpToDate(current)
                }
            } catch (e: Exception) {
                Log.e("AppUpdater", "Update check failed", e)
                UpdateState.Failed(appContext.getString(R.string.update_failed_offline))
            }
        }
    }

    fun skip(context: Context, version: String) {
        prefs(context).edit().putString(PREF_SKIPPED, version).apply()
        dismiss()
    }

    fun dismiss() {
        downloadJob?.cancel()
        _state.value = UpdateState.Idle
    }

    /** Downloads the APK with progress, then opens the installer (or asks for permission first). */
    fun downloadAndInstall(context: Context, info: UpdateInfo) {
        val appContext = context.applicationContext
        downloadJob?.cancel()
        downloadJob = scope.launch {
            try {
                _state.value = UpdateState.Downloading(info, 0f, 0L)
                val apk = downloadApk(appContext, info, reportProgress = true)
                if (!isActive) return@launch
                install(appContext, apk)
            } catch (e: CancellationException) {
                throw e
            } catch (e: NotEnoughStorageException) {
                _state.value = UpdateState.Failed(storageMessage(appContext, e.neededBytes))
            } catch (e: Exception) {
                Log.e("AppUpdater", "Update download failed", e)
                _state.value = UpdateState.Failed(appContext.getString(R.string.update_failed_download))
            }
        }
    }

    /**
     * Downloads the release APK into cache/updates (older downloads are removed). An already complete
     * download of the same version is reused, so "Later" doesn't mean downloading again.
     */
    private suspend fun downloadApk(context: Context, info: UpdateInfo, reportProgress: Boolean): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(dir, "Overtime-${info.version}.apk")
        if (apk.exists() && info.apkSizeBytes > 0 && apk.length() == info.apkSizeBytes) return apk
        dir.listFiles()?.forEach { it.delete() }
        // Room for the download itself plus what the installer needs afterwards
        if (info.apkSizeBytes > 0) {
            val needed = info.apkSizeBytes * INSTALL_SPACE_FACTOR
            if (!hasFreeSpace(context, needed)) throw NotEnoughStorageException(needed)
        }
        val part = File(dir, apk.name + ".part")

        val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", USER_AGENT)
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
        val ctx = currentCoroutineContext()
        conn.inputStream.use { input ->
            part.outputStream().use { output ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (ctx.isActive) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    done += n
                    if (reportProgress) {
                        _state.value = UpdateState.Downloading(
                            info,
                            if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f,
                            done,
                        )
                    }
                }
            }
        }
        if (!ctx.isActive) {
            part.delete()
            throw CancellationException("Download cancelled")
        }
        // Only a complete file gets the final name, so a half download is never offered for install
        if (!part.renameTo(apk)) error("Couldn't finish saving the update")
        return apk
    }

    /** Opens Android's installer for [apk]; if installs from this app aren't allowed yet, says so. */
    fun install(context: Context, apk: File) {
        // Android may clear the cache folder when storage runs low, taking the download with it
        if (!apk.exists()) {
            _state.value = UpdateState.Failed(context.getString(R.string.update_failed_cleared))
            return
        }
        // The installer copies and unpacks the APK; with too little space it just closes without
        // saying why, so check first.
        val needed = apk.length() * (INSTALL_SPACE_FACTOR - 1)
        if (!hasFreeSpace(context, needed)) {
            _state.value = UpdateState.Failed(storageMessage(context, needed))
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            _state.value = UpdateState.NeedsInstallPermission(apk)
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        _state.value = UpdateState.Idle
    }

    /** Opens the "Install unknown apps" switch for Overtime. */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    // ── Storage ─────────────────────────────────────────────────────────────

    /** Space the system can give us, counting cache it's allowed to clear (same check the installer makes). */
    private fun hasFreeSpace(context: Context, bytes: Long): Boolean = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@runCatching true
        val sm = context.getSystemService(StorageManager::class.java)
        sm.getAllocatableBytes(sm.getUuidForPath(context.dataDir)) >= bytes
    }.getOrDefault(true) // can't tell: let the installer try

    private fun storageMessage(context: Context, neededBytes: Long): String =
        context.getString(R.string.update_failed_storage, (neededBytes + 999_999) / 1_000_000)

    // ── GitHub API ──────────────────────────────────────────────────────────

    private fun fetchLatest(): UpdateInfo? {
        val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        if (conn.responseCode == 404) return null // no releases published
        if (conn.responseCode !in 200..299) error("GitHub API ${conn.responseCode}")
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val assets = json.optJSONArray("assets") ?: return null
        val apks = (0 until assets.length()).map { assets.getJSONObject(it) }
            .filter { it.optString("name").endsWith(".apk", ignoreCase = true) }
        val apk = pickApk(apks.map { it.optString("name") })?.let { name -> apks.first { it.optString("name") == name } }
            ?: return null
        return UpdateInfo(
            version = json.optString("tag_name").removePrefix("v").trim(),
            notes = cleanNotes(json.optString("body")),
            apkUrl = apk.getString("browser_download_url"),
            apkSizeBytes = apk.optLong("size"),
        )
    }

    /**
     * The APK for this phone: "Overtime-X-arm64-v8a.apk" for an arm64 phone, else the universal one.
     * [abis] defaults to the phone's own, most preferred first.
     */
    internal fun pickApk(names: List<String>, abis: List<String> = Build.SUPPORTED_ABIS.toList()): String? =
        abis.firstNotNullOfOrNull { abi -> names.firstOrNull { it.contains("-$abi.", ignoreCase = true) } }
            ?: names.firstOrNull { it.contains("universal", ignoreCase = true) }
            ?: names.firstOrNull()

    /** "1.10.0" > "1.9.3": compares numeric parts, missing parts count as 0. */
    internal fun isNewer(remote: String, current: String): Boolean {
        fun parts(v: String) = v.removePrefix("v").split('.', '-').map { it.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val c = parts(current)
        for (i in 0 until maxOf(r.size, c.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = c.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    /**
     * Release body as plain text: only the "New in X" part (the Download section is about picking an
     * APK, which the updater does itself), markdown stripped.
     */
    internal fun cleanNotes(body: String): String =
        body.lines()
            .map { it.trim() }
            .takeWhile { !it.startsWith("## Download", ignoreCase = true) }
            .filterNot { it.isBlank() || it.startsWith("**Full Changelog**") || it.startsWith("## New in", ignoreCase = true) }
            .map { it.removePrefix("## ").removePrefix("### ").removePrefix("* ").removePrefix("- ") }
            .map { it.replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1").replace("**", "") } // [text](url) → text
            .joinToString("\n")
            .take(1200)
}

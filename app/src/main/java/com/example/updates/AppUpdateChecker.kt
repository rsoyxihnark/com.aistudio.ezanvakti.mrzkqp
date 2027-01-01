package com.example.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.domain.debugWarn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
private val BUILD_CODE_REGEX = Regex("build[\\s_-]*(\\d+)", RegexOption.IGNORE_CASE)
private val VERSION_PART_REGEX = Regex("\\d+")

data class ParsedReleaseVersion(
    val parts: List<Int>,
    val buildCode: Int?
)

data class GithubReleaseInfo(
    val tagName: String,
    val versionLabel: String,
    val notes: String,
    val downloadUrl: String,
    val isDirectApk: Boolean
)

sealed interface UpdateCheckOutcome {
    data object PlayUpdateLaunched : UpdateCheckOutcome
    data class GithubUpdateAvailable(val release: GithubReleaseInfo) : UpdateCheckOutcome
    data object UpToDate : UpdateCheckOutcome
    data object NoGithubRepoConfigured : UpdateCheckOutcome
    data class Failed(val reason: String) : UpdateCheckOutcome
}

internal fun sanitizeGithubRepo(raw: String): String? {
    var cleaned = raw.trim()
    if (cleaned.isEmpty()) return null
    cleaned = cleaned
        .removePrefix("https://github.com/")
        .removePrefix("http://github.com/")
        .removePrefix("github.com/")
        .removeSuffix(".git")
        .trim('/')
    return cleaned.takeIf { REPO_SLUG_REGEX.matches(it) }
}

internal fun parseReleaseVersion(
    tagName: String,
    releaseName: String = "",
    assetName: String? = null
): ParsedReleaseVersion {
    val cleanTag = tagName.trim().removePrefix("v").removePrefix("V")
    val tagParts = VERSION_PART_REGEX.findAll(cleanTag).mapNotNull { it.value.toIntOrNull() }.toList()
    val buildCode = listOfNotNull(assetName, releaseName, tagName)
        .firstNotNullOfOrNull { source ->
            BUILD_CODE_REGEX.find(source)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
    return ParsedReleaseVersion(parts = tagParts, buildCode = buildCode)
}

internal fun isRemoteNewer(
    currentVersionName: String,
    currentVersionCode: Int,
    remote: ParsedReleaseVersion
): Boolean {
    val remoteBuild = remote.buildCode
    if (remoteBuild != null && remoteBuild > 0) {
        if (remoteBuild > currentVersionCode) return true
        if (remoteBuild < currentVersionCode) return false
    }
    val localParts = VERSION_PART_REGEX
        .findAll(currentVersionName.trim().removePrefix("v").removePrefix("V"))
        .mapNotNull { it.value.toIntOrNull() }
        .toList()
    if (remote.parts.isEmpty() || localParts.isEmpty()) return false
    val maxLen = maxOf(localParts.size, remote.parts.size)
    for (i in 0 until maxLen) {
        val localVal = localParts.getOrElse(i) { 0 }
        val remoteVal = remote.parts.getOrElse(i) { 0 }
        if (remoteVal != localVal) return remoteVal > localVal
    }
    return false
}

internal fun isAllowedGithubHttpsUrl(url: String): Boolean {
    if (!url.startsWith("https://")) return false
    val host = url.removePrefix("https://").substringBefore('/').substringBefore('?').lowercase()
    return host == "github.com" ||
        host.endsWith(".github.com") ||
        host == "githubusercontent.com" ||
        host.endsWith(".githubusercontent.com")
}

suspend fun checkGithubLatestRelease(
    client: OkHttpClient,
    rawRepo: String,
    currentVersionName: String,
    currentVersionCode: Int
): UpdateCheckOutcome {
    val repo = sanitizeGithubRepo(rawRepo) ?: return UpdateCheckOutcome.NoGithubRepoConfigured
    return withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repo/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckOutcome.Failed("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext UpdateCheckOutcome.Failed("Empty response")
                }
                val json = JSONObject(body)
                if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }
                val tagName = json.optString("tag_name").trim()
                val releaseName = json.optString("name").trim()
                val htmlUrl = json.optString("html_url").trim()
                val releaseNotes = json.optString("body").trim().take(500)

                var apkUrl: String? = null
                var apkName: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name").trim()
                        val downloadUrl = asset.optString("browser_download_url").trim()
                        if (name.endsWith(".apk", ignoreCase = true) && isAllowedGithubHttpsUrl(downloadUrl)) {
                            apkUrl = downloadUrl
                            apkName = name
                            break
                        }
                    }
                }

                val parsed = parseReleaseVersion(tagName, releaseName, apkName)
                if (!isRemoteNewer(currentVersionName, currentVersionCode, parsed)) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                val targetUrl = apkUrl ?: htmlUrl.takeIf { isAllowedGithubHttpsUrl(it) }
                    ?: return@withContext UpdateCheckOutcome.Failed("Missing release URL")
                val versionLabel = buildString {
                    append(tagName.ifBlank { releaseName.ifBlank { "New" } })
                    if (parsed.buildCode != null) {
                        append(" (Build ${parsed.buildCode})")
                    }
                }
                UpdateCheckOutcome.GithubUpdateAvailable(
                    GithubReleaseInfo(
                        tagName = tagName,
                        versionLabel = versionLabel,
                        notes = releaseNotes,
                        downloadUrl = targetUrl,
                        isDirectApk = apkUrl != null
                    )
                )
            }
        } catch (e: Exception) {
            debugWarn("AppUpdateChecker", "GitHub release check failed", e)
            UpdateCheckOutcome.Failed(e.message ?: "Network error")
        }
    }
}

fun openUpdateUrlInBrowser(context: Context, url: String): Boolean {
    if (!isAllowedGithubHttpsUrl(url)) return false
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
        true
    }.onFailure { err ->
        debugWarn("AppUpdateChecker", "Failed to open update URL", err)
    }.getOrDefault(false)
}

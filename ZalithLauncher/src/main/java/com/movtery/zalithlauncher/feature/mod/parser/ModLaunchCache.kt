package com.movtery.zalithlauncher.feature.mod.parser

import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.feature.log.Logging
import com.movtery.zalithlauncher.feature.version.Version
import com.movtery.zalithlauncher.task.Task
import com.movtery.zalithlauncher.utils.path.PathManager
import net.kdt.pojavlaunch.Tools
import java.io.File
import java.security.MessageDigest

/** Persistent launch-time cache for the small compatibility result, not mod contents. */
object ModLaunchCache {
    private const val EMPTY_SIGNATURE = "empty"

    private data class Snapshot(
        val cacheVersion: Int,
        val signature: String,
        val result: ModChecker.ModCheckResult
    )

    @JvmStatic
    fun get(version: Version): ModChecker.ModCheckResult? = get(version, signature(version))

    @JvmStatic
    fun get(version: Version, signature: String): ModChecker.ModCheckResult? {
        val file = cacheFile(version)
        if (!file.isFile) return null
        return runCatching {
            val snapshot = Tools.GLOBAL_GSON.fromJson(Tools.read(file), Snapshot::class.java)
            snapshot?.takeIf {
                it.cacheVersion == BuildConfig.VERSION_CODE && it.signature == signature
            }?.result
        }.getOrElse { e ->
            Logging.e("ModLaunchCache", "Unable to read launch cache", e)
            null
        }
    }

    @JvmStatic
    fun put(version: Version, result: ModChecker.ModCheckResult, signature: String = signature(version)) {
        Task.runTask {
            runCatching {
                val file = cacheFile(version)
                file.parentFile?.mkdirs()
                val snapshot = Snapshot(BuildConfig.VERSION_CODE, signature, result)
                Tools.write(file.absolutePath, Tools.GLOBAL_GSON.toJson(snapshot))
            }.onFailure { e ->
                Logging.e("ModLaunchCache", "Unable to write launch cache", e)
            }
        }.execute()
    }

    @JvmStatic
    fun signature(version: Version): String {
        val modsDir = File(version.getGameDir(), "mods")
        val files = modsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("jar", true) }
            ?.sortedBy { it.name }
            ?: emptyList()
        if (files.isEmpty()) return EMPTY_SIGNATURE

        val fingerprint = buildString {
            append(version.getGameDir().absolutePath)
            append('\n')
            files.forEach { file ->
                append(file.name).append(':')
                    .append(file.length()).append(':')
                    .append(file.lastModified()).append('\n')
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(fingerprint.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun cacheFile(version: Version): File {
        val key = sha256(version.getGameDir().absolutePath)
        return File(PathManager.DIR_ADDONS_INFO_CACHE, "modcheck-$key.json")
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

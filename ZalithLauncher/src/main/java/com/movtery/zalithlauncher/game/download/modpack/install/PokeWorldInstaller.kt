/*
 * POKE WORLD Launcher
 * Based on Zalith Launcher 2. Original project copyright belongs to its authors.
 * Licensed under the GNU General Public License v3.0 or later.
 */

package com.movtery.zalithlauncher.game.download.modpack.install

import android.content.Context
import org.json.JSONObject
import com.movtery.zalithlauncher.game.path.getGameHome
import com.movtery.zalithlauncher.game.path.getVersionsHome
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

const val POKE_WORLD_VERSION_NAME = "PokeWorld (Fabric) 1.21.1"

private const val ARCHIVE_ROOT = "PokeWorld (Fabric) 1.21.1/"
private const val ARCHIVE_JSON_NAME = "PokeWorld (Fabric) 1.21.1.json"
private const val RELEASE_URL =
    "https://github.com/kanksatrriel-creator/PokeWorld-/releases/download/PokeWorld/PokeWorld.Fabric.1.21.1.zip"
private const val RELEASE_SIZE = 849_176_179L
private const val RELEASE_SHA256 =
    "b150ed556c43b2bacae1fd2428e7a4215e777273d93d7b06f6c2651ed03490b9"

object PokeWorldInstaller {
    /**
     * Downloads, verifies and installs the published POKE WORLD archive as an isolated
     * Zalith version. An existing version directory is never overwritten.
     */
    suspend fun install(
        context: Context,
        onProgress: suspend (Float, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val versionsDirectory = File(getVersionsHome(getGameHome()))
        check(versionsDirectory.exists() || versionsDirectory.mkdirs()) {
            "Не удалось создать папку игровых версий."
        }

        val destination = File(versionsDirectory, POKE_WORLD_VERSION_NAME)
        if (destination.exists()) {
            val json = File(destination, "$POKE_WORLD_VERSION_NAME.json")
            check(json.isFile) {
                "Папка POKE WORLD уже существует, но профиль не найден. Она не была изменена."
            }
            val existingVersion = VersionsManager.loadVersion(getGameHome(), POKE_WORLD_VERSION_NAME)
            check(existingVersion?.isValid() == true) {
                "Папка POKE WORLD найдена, но лаунчер не распознал игровой профиль."
            }
            onProgress(1f, "POKE WORLD уже установлена.")
            return@withContext
        }

        val archive = File(appContext.cacheDir, "pokeworld-$RELEASE_SHA256.zip")
        val partialArchive = File(appContext.cacheDir, "pokeworld-$RELEASE_SHA256.zip.part")
        val alreadyDownloaded = partialArchive.takeIf { it.isFile }
            ?.length()?.coerceAtMost(RELEASE_SIZE) ?: 0L
        val remainingDownload = RELEASE_SIZE - alreadyDownloaded
        check(appContext.cacheDir.usableSpace >= remainingDownload + 64L * 1024L * 1024L) {
            "Недостаточно места для оставшейся загрузки. Освободи место и попробуй снова."
        }
        val staging = File(versionsDirectory, ".pokeworld-installing-${System.currentTimeMillis()}")
        var installed = false

        try {
            // Keep an incomplete .part file after a network failure so the next attempt can resume.
            downloadArchive(partialArchive, onProgress)
            check(partialArchive.renameTo(archive)) {
                "Не удалось сохранить загруженный архив."
            }

            check(staging.mkdirs()) { "Не удалось подготовить папку установки." }
            onProgress(0.88f, "Проверяем содержимое архива…")
            extractArchive(archive, staging, versionsDirectory, onProgress)

            val versionJson = File(staging, ARCHIVE_JSON_NAME)
            check(versionJson.isFile) { "В архиве отсутствует JSON-профиль Minecraft." }

            // The folder and JSON file keep the archive's native version name.
            // Normalize only the JSON id so that the installed Zalith version is consistent.
            val metadata = JSONObject(versionJson.readText())
            metadata.put("id", POKE_WORLD_VERSION_NAME)
            versionJson.writeText(metadata.toString(2))

            check(File(staging, "ZalithLauncher/version.config").isFile) {
                "В архиве отсутствует конфигурация Zalith Launcher."
            }
            check(File(staging, "mods").isDirectory) {
                "В архиве отсутствует папка модификаций."
            }
            check(File(staging, "config").isDirectory) {
                "В архиве отсутствует папка конфигурации игры."
            }

            File(staging, "ZalithLauncher/pokeworld-release.sha256")
                .writeText(RELEASE_SHA256)

            onProgress(0.98f, "Регистрируем игровую версию…")
            check(staging.renameTo(destination)) {
                "Не удалось переместить сборку в папку игровых версий."
            }
            installed = true

            val installedVersion = VersionsManager.loadVersion(getGameHome(), POKE_WORLD_VERSION_NAME)
            check(installedVersion?.isValid() == true) {
                "Файлы установлены, но Zalith не смог распознать профиль POKE WORLD."
            }

            onProgress(1f, "POKE WORLD успешно установлена.")
        } catch (throwable: Throwable) {
            staging.deleteRecursively()
            if (installed) destination.deleteRecursively()
            throw throwable
        } finally {
            // An unfinished .part file is intentionally retained for resumable retry.
            archive.delete()
        }
    }

    private suspend fun downloadArchive(
        destination: File,
        onProgress: suspend (Float, String) -> Unit
    ) {
        // A previous process may have completed the file but exited before the rename.
        if (destination.exists() && destination.length() > RELEASE_SIZE) {
            destination.delete()
        }
        if (destination.isFile && destination.length() == RELEASE_SIZE) {
            val completedHash = sha256(destination)
            if (completedHash == RELEASE_SHA256) {
                onProgress(0.86f, "Архив уже загружен и проверен.")
                return
            }
            destination.delete()
        }

        val maxAttempts = 4
        var lastFailure: IOException? = null

        for (attempt in 0 until maxAttempts) {
            currentCoroutineContext().ensureActive()
            val existingBytes = if (destination.isFile) destination.length() else 0L
            val connection = (URL(RELEASE_URL).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 30_000
                readTimeout = 120_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "POKE-WORLD-Launcher")
                if (existingBytes > 0L) {
                    setRequestProperty("Range", "bytes=$existingBytes-")
                }
            }

            try {
                val response = connection.responseCode
                if (response == 416 && existingBytes > 0L) {
                    destination.delete()
                    throw IOException("Сервер отклонил продолжение загрузки. Начинаем заново.")
                }
                if (response >= 500) {
                    throw IOException("GitHub временно недоступен: HTTP $response.")
                }

                val append = when {
                    existingBytes > 0L && response == 206 -> {
                        val contentRange = connection.getHeaderField("Content-Range").orEmpty()
                        if (!contentRange.startsWith("bytes $existingBytes-")) {
                            destination.delete()
                            throw IOException("Сервер вернул некорректный диапазон данных.")
                        }
                        true
                    }
                    response == 200 -> false
                    response == 206 -> throw IOException("Сервер неожиданно вернул частичный архив.")
                    else -> {
                        check(response in 200..299) {
                            "GitHub вернул ошибку загрузки: HTTP $response."
                        }
                        false
                    }
                }

                val initialBytes = if (append) existingBytes else 0L
                val digest = MessageDigest.getInstance("SHA-256")
                if (append) {
                    // Include the retained prefix in the final checksum before appending new bytes.
                    FileInputStream(destination).buffered().use { prefix ->
                        val prefixBuffer = ByteArray(128 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = prefix.read(prefixBuffer)
                            if (count < 0) break
                            digest.update(prefixBuffer, 0, count)
                        }
                    }
                }

                var downloaded = initialBytes
                var lastReported = initialBytes
                connection.inputStream.buffered().use { input ->
                    FileOutputStream(destination, append).buffered().use { output ->
                        val buffer = ByteArray(256 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            digest.update(buffer, 0, count)
                            downloaded += count
                            if (downloaded - lastReported >= 8L * 1024L * 1024L) {
                                lastReported = downloaded
                                val progress = (downloaded.toDouble() / RELEASE_SIZE)
                                    .toFloat().coerceIn(0f, 0.85f)
                                onProgress(progress, "Загружаем POKE WORLD…")
                            }
                            if (downloaded > RELEASE_SIZE) {
                                destination.delete()
                                error("Размер загруженного архива превышает опубликованный размер.")
                            }
                        }
                    }
                }

                if (downloaded < RELEASE_SIZE) {
                    throw IOException(
                        "Соединение прервалось на $downloaded из $RELEASE_SIZE байт. " +
                            "Повторяем загрузку с места остановки."
                    )
                }

                val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                if (actualHash != RELEASE_SHA256) {
                    destination.delete()
                    throw IOException("Проверка SHA-256 не пройдена. Повторяем загрузку архива.")
                }
                onProgress(0.86f, "Архив загружен и проверен.")
                return
            } catch (error: IOException) {
                lastFailure = error
                if (attempt == maxAttempts - 1) {
                    throw IOException(
                        "Не удалось загрузить POKE WORLD после $maxAttempts попыток. " +
                            "Частично загруженные данные сохранены для продолжения.",
                        error
                    )
                }
                onProgress(
                    (if (destination.isFile) destination.length().toDouble() / RELEASE_SIZE else 0.0)
                        .toFloat().coerceIn(0f, 0.85f),
                    "Связь прервалась. Продолжаем загрузку…"
                )
                delay(700L * (attempt + 1))
            } finally {
                connection.disconnect()
            }
        }

        throw IOException("Не удалось загрузить POKE WORLD.", lastFailure)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).buffered().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private suspend fun extractArchive(
        archive: File,
        destination: File,
        versionsDirectory: File,
        onProgress: suspend (Float, String) -> Unit
    ) {
        ZipFile(archive).use { zip ->
            val entries = mutableListOf<ZipEntry>()
            val enumeration = zip.entries()
            while (enumeration.hasMoreElements()) {
                val entry = enumeration.nextElement()
                if (entry.name.startsWith(ARCHIVE_ROOT) && !entry.isDirectory) {
                    entries += entry
                }
            }
            check(entries.isNotEmpty()) { "В архиве не найдена папка POKE WORLD." }

            val expandedBytes = entries.sumOf { it.size.coerceAtLeast(0L) }
            check(versionsDirectory.usableSpace >= expandedBytes + 128L * 1024L * 1024L) {
                "Недостаточно свободного места для распаковки POKE WORLD."
            }

            val totalBytes = expandedBytes.coerceAtLeast(1L)
            var extractedBytes = 0L
            var lastReported = 0L
            val rootCanonical = destination.canonicalPath + File.separator
            // Reuse one transfer buffer for all archive entries to reduce allocation/GC churn.
            val buffer = ByteArray(128 * 1024)

            for (entry in entries) {
                currentCoroutineContext().ensureActive()
                val relativePath = entry.name.removePrefix(ARCHIVE_ROOT)
                    .replace('\\', '/')
                check(relativePath.isNotBlank()) { "В архиве обнаружен пустой путь." }
                check(relativePath.split('/').none { it == ".." || it == "." }) {
                    "Архив содержит небезопасный путь."
                }

                val outputFile = File(destination, relativePath)
                check(outputFile.canonicalPath.startsWith(rootCanonical)) {
                    "Архив пытается записать данные за пределами папки установки."
                }
                outputFile.parentFile?.let { parent ->
                    check(parent.exists() || parent.mkdirs()) {
                        "Не удалось создать папку ${parent.name}."
                    }
                }

                zip.getInputStream(entry).buffered().use { input ->
                    FileOutputStream(outputFile).buffered().use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            extractedBytes += count
                            if (extractedBytes - lastReported >= 32L * 1024L * 1024L) {
                                lastReported = extractedBytes
                                val progress = 0.88f +
                                    (extractedBytes.toDouble() / totalBytes * 0.09).toFloat()
                                onProgress(
                                    progress.coerceIn(0.88f, 0.97f),
                                    "Распаковываем POKE WORLD…"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

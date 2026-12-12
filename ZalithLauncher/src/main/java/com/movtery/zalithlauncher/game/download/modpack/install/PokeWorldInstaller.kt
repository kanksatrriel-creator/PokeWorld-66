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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

const val POKE_WORLD_VERSION_NAME = "POKE WORLD 1.21.1"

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
            VersionsManager.refresh("POKE WORLD already exists", POKE_WORLD_VERSION_NAME)
            VersionsManager.waitForRefresh()
            check(VersionsManager.versions.value.any {
                it.getVersionName() == POKE_WORLD_VERSION_NAME && it.isValid()
            }) {
                "Папка POKE WORLD найдена, но лаунчер не распознал игровой профиль."
            }
            onProgress(1f, "POKE WORLD уже установлена.")
            return@withContext
        }

        check(appContext.cacheDir.usableSpace >= RELEASE_SIZE + 64L * 1024L * 1024L) {
            "Недостаточно места для загрузки архива. Освободи не менее 900 МиБ."
        }

        val archive = File(appContext.cacheDir, "pokeworld-$RELEASE_SHA256.zip")
        val partialArchive = File(appContext.cacheDir, "pokeworld-$RELEASE_SHA256.zip.part")
        val staging = File(versionsDirectory, ".pokeworld-installing-${System.currentTimeMillis()}")
        var installed = false

        try {
            partialArchive.delete()
            downloadArchive(partialArchive, onProgress)
            check(partialArchive.renameTo(archive)) {
                "Не удалось сохранить загруженный архив."
            }

            check(staging.mkdirs()) { "Не удалось подготовить папку установки." }
            onProgress(0.88f, "Проверяем содержимое архива…")
            extractArchive(archive, staging, versionsDirectory, onProgress)

            val sourceJson = File(staging, ARCHIVE_JSON_NAME)
            check(sourceJson.isFile) { "В архиве отсутствует JSON-профиль Minecraft." }

            val targetJson = File(staging, "$POKE_WORLD_VERSION_NAME.json")
            check(sourceJson.renameTo(targetJson)) {
                "Не удалось переименовать JSON-профиль."
            }

            val metadata = JSONObject(targetJson.readText())
            metadata.put("id", POKE_WORLD_VERSION_NAME)
            targetJson.writeText(metadata.toString(2))

            val oldJar = File(staging, "PokeWorld (Fabric) 1.21.1.jar")
            val newJar = File(staging, "$POKE_WORLD_VERSION_NAME.jar")
            if (oldJar.isFile) {
                check(oldJar.renameTo(newJar)) { "Не удалось переименовать клиентский JAR." }
            }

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

            VersionsManager.refresh("POKE WORLD installer", POKE_WORLD_VERSION_NAME)
            VersionsManager.waitForRefresh()
            check(VersionsManager.versions.value.any {
                it.getVersionName() == POKE_WORLD_VERSION_NAME && it.isValid()
            }) {
                "Файлы установлены, но Zalith не смог распознать профиль POKE WORLD."
            }

            onProgress(1f, "POKE WORLD успешно установлена.")
        } catch (throwable: Throwable) {
            staging.deleteRecursively()
            if (installed) destination.deleteRecursively()
            throw throwable
        } finally {
            partialArchive.delete()
            archive.delete()
        }
    }

    private suspend fun downloadArchive(
        destination: File,
        onProgress: suspend (Float, String) -> Unit
    ) {
        val connection = (URL(RELEASE_URL).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 30_000
            readTimeout = 120_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "POKE-WORLD-Launcher")
        }

        try {
            val response = connection.responseCode
            check(response in 200..299) {
                "GitHub вернул ошибку загрузки: HTTP $response."
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastReported = 0L
            connection.inputStream.buffered().use { input ->
                FileOutputStream(destination).buffered().use { output ->
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        downloaded += count
                        if (downloaded - lastReported >= 2L * 1024L * 1024L) {
                            lastReported = downloaded
                            val progress = (downloaded.toDouble() / RELEASE_SIZE)
                                .toFloat().coerceIn(0f, 0.85f)
                            onProgress(progress, "Загружаем POKE WORLD…")
                        }
                    }
                }
            }

            check(downloaded == RELEASE_SIZE) {
                "Размер архива не совпадает с опубликованным релизом."
            }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            check(actualHash == RELEASE_SHA256) {
                "Проверка SHA-256 не пройдена. Архив повреждён."
            }
            onProgress(0.86f, "Архив загружен и проверен.")
        } finally {
            connection.disconnect()
        }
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
                        val buffer = ByteArray(128 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            extractedBytes += count
                            if (extractedBytes - lastReported >= 8L * 1024L * 1024L) {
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

package ru.example.salary

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class AppRelease(
    val version: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val pageUrl: String,
)

private suspend fun loadLatestRelease(): AppRelease? = withContext(Dispatchers.IO) {
    val connection = (URL("https://api.github.com/repos/oraleeashe016-spec/salary-app/releases/latest").openConnection() as HttpURLConnection)
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "DNS-Salary-Android")
        if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return@withContext null
        if (connection.responseCode !in 200..299) error("GitHub вернул код ${connection.responseCode}")
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val assets = json.optJSONArray("assets") ?: org.json.JSONArray()
        var apk = ""
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                apk = asset.optString("browser_download_url")
                break
            }
        }
        AppRelease(
            version = json.optString("tag_name").removePrefix("v"),
            title = json.optString("name", json.optString("tag_name")),
            notes = json.optString("body").take(2500),
            apkUrl = apk,
            pageUrl = json.optString("html_url"),
        )
    } finally {
        connection.disconnect()
    }
}

private fun compareVersions(first: String, second: String): Int {
    val a = first.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
    val b = second.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val diff = (a.getOrNull(i) ?: 0).compareTo(b.getOrNull(i) ?: 0)
        if (diff != 0) return diff
    }
    return 0
}

@Composable
fun AppUpdateScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<AppRelease?>(null) }
    var downloadedId by remember { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf("Нажмите кнопку, чтобы проверить наличие новой версии.") }
    var hasError by remember { mutableStateOf(false) }

    val currentVersion = BuildConfig.VERSION_NAME
    val hasUpdate = release?.let { compareVersions(it.version, currentVersion) > 0 } == true

    fun checkUpdates() {
        if (checking || downloading) return
        checking = true
        hasError = false
        message = "Проверяем GitHub Releases…"
        scope.launch {
            try {
                release = loadLatestRelease()
                message = when {
                    release == null -> "Опубликованных релизов пока нет. Новые версии появятся здесь после публикации."
                    compareVersions(release!!.version, currentVersion) > 0 -> "Доступна новая версия."
                    compareVersions(release!!.version, currentVersion) == 0 -> "Установлена последняя версия."
                    else -> "В GitHub опубликована версия ${release!!.version}, но она старее установленной."
                }
            } catch (e: Exception) {
                hasError = true
                message = "Не удалось проверить обновления: ${e.message ?: "ошибка сети"}"
            } finally {
                checking = false
            }
        }
    }

    fun installDownloaded(uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            message = "Разрешите установку неизвестных приложений для DNS Зарплата, затем нажмите «Установить» ещё раз."
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Текущая версия", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(currentVersion, style = MaterialTheme.typography.headlineSmall)
                Text("Проверка выполняется через официальный GitHub API проекта.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Проверка обновлений", style = MaterialTheme.typography.titleMedium)
                Text(message, style = MaterialTheme.typography.bodyMedium, color = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                if (checking || downloading) LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { checkUpdates() }, enabled = !checking && !downloading, modifier = Modifier.weight(1f)) {
                        Text(if (checking) "Проверяем…" else "Проверить")
                    }
                    if (downloadedId != null) {
                        OutlinedButton(onClick = {
                            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                            manager.getUriForDownloadedFile(downloadedId!!)?.let { installDownloaded(it) }
                        }) { Text("Установить") }
                    }
                }
            }
        }
        release?.let { item ->
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text("Версия ${item.version}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodySmall)
                    when {
                        hasUpdate && item.apkUrl.isBlank() -> Text("В релизе пока нет APK-файла.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        hasUpdate -> Button(
                            onClick = {
                                if (downloading) return@Button
                                downloading = true
                                hasError = false
                                message = "Загружаем APK…"
                                scope.launch {
                                    try {
                                        val request = DownloadManager.Request(Uri.parse(item.apkUrl))
                                            .setTitle("DNS Зарплата ${item.version}")
                                            .setDescription("Загрузка обновления приложения")
                                            .setMimeType("application/vnd.android.package-archive")
                                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "dns-salary-update.apk")
                                        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                        val id = manager.enqueue(request)
                                        downloadedId = id
                                        var finished = false
                                        var attempts = 0
                                        while (!finished && attempts < 600) {
                                            delay(500)
                                            attempts++
                                            val query = DownloadManager.Query().setFilterById(id)
                                            val cursor = manager.query(query)
                                            cursor.use {
                                                if (it.moveToFirst()) {
                                                    when (it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                                                        DownloadManager.STATUS_SUCCESSFUL -> finished = true
                                                        DownloadManager.STATUS_FAILED -> throw IllegalStateException("Не удалось загрузить APK.")
                                                    }
                                                }
                                            }
                                        }
                                        if (!finished) throw IllegalStateException("Загрузка заняла слишком много времени.")
                                        val uri = manager.getUriForDownloadedFile(id) ?: error("Не удалось открыть загруженный APK.")
                                        message = "APK загружен. Можно переходить к установке."
                                        installDownloaded(uri)
                                    } catch (e: Exception) {
                                        hasError = true
                                        message = e.message ?: "Ошибка загрузки."
                                    } finally {
                                        downloading = false
                                    }
                                }
                            },
                            enabled = !downloading,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (downloading) "Загрузка…" else "Скачать и установить") }
                        else -> Text("Новых обновлений нет.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Важно: Android установит обновление только если APK подписан тем же ключом, что и установленное приложение.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

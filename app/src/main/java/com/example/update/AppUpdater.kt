package com.example.update

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val RELEASES_API =
    "https://api.github.com/repos/shikx565-dotcom/Matchday-arena/releases/latest"

data class UpdateInfo(val versionCode: Int, val downloadUrl: String)

/** Reads the latest GitHub Release. Tags look like "v1.0.<buildNumber>". */
private suspend fun fetchLatestUpdate(): UpdateInfo? = withContext(Dispatchers.IO) {
    try {
        val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        if (conn.responseCode != 200) return@withContext null
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val code = json.getString("tag_name").substringAfterLast('.').toIntOrNull()
            ?: return@withContext null

        var apkUrl: String? = null
        val assets = json.getJSONArray("assets")
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (asset.getString("name").endsWith(".apk")) {
                apkUrl = asset.getString("browser_download_url")
                break
            }
        }
        UpdateInfo(code, apkUrl ?: json.getString("html_url"))
    } catch (_: Exception) {
        null
    }
}

/** Shows an update dialog when a newer release exists. Put it once at the top of the app. */
@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var dismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val latest = fetchLatestUpdate()
        if (latest != null && latest.versionCode > BuildConfig.VERSION_CODE) {
            update = latest
        }
    }

    val info = update
    if (info != null && !dismissed) {
        AlertDialog(
            onDismissRequest = { dismissed = true },
            title = { Text("فيه تحديث جديد 🚀") },
            text = {
                Text(
                    "MatchDay Arena — الإصدار 1.0.${info.versionCode}\n" +
                        "النسخة الحالية: 1.0.${BuildConfig.VERSION_CODE}\n\n" +
                        "حمّل النسخة الجديدة وثبّتها فوق القديمة، وبياناتك هتفضل زي ما هي."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                    dismissed = true
                }) {
                    Text("تحديث الآن")
                }
            },
            dismissButton = {
                TextButton(onClick = { dismissed = true }) {
                    Text("لاحقاً")
                }
            }
        )
    }
}

package com.iseohyun.hub

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** 앱 목록 주소. 홈페이지 저장소(C:\git\html)의 apps/apps.json */
const val CATALOG_URL = "https://iseohyun.com/apps/apps.json"

/** apps.json의 앱 한 줄 */
data class HubApp(
    val packageName: String,
    val name: String,
    val description: String,
    val icon: String,          // 이모지 한 글자
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,        // 비어 있으면 아직 배포 전
    val sha256: String,        // 받은 APK 확인용 (소문자 16진수)
    val minSdk: Int
) {
    val isPublished get() = apkUrl.isNotBlank() && sha256.isNotBlank()
}

enum class AppStatus { NOT_PUBLISHED, UNSUPPORTED, NOT_INSTALLED, UPDATE_AVAILABLE, UP_TO_DATE }

data class AppState(val app: HubApp, val status: AppStatus, val installedVersionName: String?)

class Catalog(private val context: Context) {
    private val prefs = context.getSharedPreferences("hub", Context.MODE_PRIVATE)

    /** 마지막으로 받은 목록 (신호가 없을 때 보여 줌) */
    fun cached(): List<HubApp> = prefs.getString(KEY_JSON, null)?.let { runCatching { parse(it) }.getOrNull() } ?: emptyList()

    /** 목록을 새로 받는다. 실패하면 예외 */
    suspend fun fetch(): List<HubApp> = withContext(Dispatchers.IO) {
        val conn = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            if (conn.responseCode != 200) error("목록을 받지 못했습니다 (HTTP ${conn.responseCode})")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val apps = parse(text)
            prefs.edit { putString(KEY_JSON, text) }
            apps
        } finally {
            conn.disconnect()
        }
    }

    fun stateOf(app: HubApp): AppState {
        val installed = try {
            context.packageManager.getPackageInfo(app.packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        val installedCode = installed?.let { PackageInfoCompat.getLongVersionCode(it) }
        val status = when {
            installedCode != null && installedCode >= app.versionCode -> AppStatus.UP_TO_DATE
            !app.isPublished -> AppStatus.NOT_PUBLISHED
            Build.VERSION.SDK_INT < app.minSdk -> AppStatus.UNSUPPORTED
            installedCode == null -> AppStatus.NOT_INSTALLED
            else -> AppStatus.UPDATE_AVAILABLE
        }
        return AppState(app, status, installed?.versionName)
    }

    companion object {
        private const val KEY_JSON = "catalog_json"

        fun parse(text: String): List<HubApp> {
            val root = JSONObject(text)
            val arr = root.getJSONArray("apps")
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HubApp(
                    packageName = o.getString("packageName"),
                    name = o.getString("name"),
                    description = o.optString("description"),
                    icon = o.optString("icon", "📱"),
                    versionCode = o.optLong("versionCode", 0),
                    versionName = o.optString("versionName"),
                    apkUrl = o.optString("apkUrl"),
                    sha256 = o.optString("sha256").lowercase(),
                    minSdk = o.optInt("minSdk", 26)
                )
            }
        }
    }
}

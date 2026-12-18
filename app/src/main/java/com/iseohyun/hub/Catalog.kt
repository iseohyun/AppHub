package com.iseohyun.hub

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
    val icon: String,          // 이모지 한 글자: 아이콘 주소가 없거나 받지 못할 때
    val iconUrl: String,       // 대표 아이콘(홈페이지 홍보 페이지의 source/… svg · png)
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,        // 비어 있으면 아직 배포 전
    val sha256: String,        // 받은 APK 확인용 (소문자 16진수)
    val minSdk: Int,
    val selfUpdate: Boolean = false   // 설치 · 업데이트를 앱이 스스로 함(허브는 열기만)
) {
    val isPublished get() = apkUrl.isNotBlank() && sha256.isNotBlank()
}

enum class AppStatus { NOT_PUBLISHED, SELF_MANAGED_MISSING, UNSUPPORTED, NOT_INSTALLED, UPDATE_AVAILABLE, UP_TO_DATE }

/** 웹앱: 누르면 브라우저로 연다 */
data class WebApp(val id: String, val name: String, val description: String, val icon: String, val iconUrl: String, val url: String)

/** 분류 한 칸의 항목: 설치하는 앱 또는 웹앱 */
sealed interface GroupItem {
    data class App(val app: HubApp) : GroupItem
    data class Web(val web: WebApp) : GroupItem
}

data class AppGroup(val name: String, val items: List<GroupItem>)

/** 익스텐션(PC 크롬 확장): 폰에는 설치할 수 없어 설명과 소개 주소만 */
data class ExtApp(
    val id: String,
    val name: String,
    val description: String,
    val version: String,
    val platform: String,
    val iconUrl: String,
    val url: String
)

data class ExtGroup(val name: String, val items: List<ExtApp>)

/**
 * 목록 전체. `apps`는 설치 · 업데이트할 앱(1.1.0 이하 허브도 이것만 읽음),
 * `groups`는 분류(서랍의 페이지 하나씩)와 그 안의 순서(웹앱 포함).
 * `others`는 어느 분류에도 없는 앱(앱 허브 자신 등): 업데이트가 있을 때만 페이지 맨 위에 보인다.
 */
data class CatalogData(
    val apps: List<HubApp>,
    val groups: List<AppGroup>,
    val others: List<HubApp>,
    val extensions: List<ExtGroup> = emptyList()   // 레일의 「익스텐션」 목록(1.4.0부터)
) {
    companion object { val EMPTY = CatalogData(emptyList(), emptyList(), emptyList()) }
}

/** https 주소만 받는다 */
private fun httpsOrEmpty(url: String) = if (url.startsWith("https://")) url else ""

data class AppState(val app: HubApp, val status: AppStatus, val installedVersionName: String?)

class Catalog(private val context: Context) {
    private val prefs = context.getSharedPreferences("hub", Context.MODE_PRIVATE)

    /** 마지막으로 받은 목록 (신호가 없을 때 보여 줌) */
    fun cached(): CatalogData = prefs.getString(KEY_JSON, null)?.let { runCatching { parse(it) }.getOrNull() } ?: CatalogData.EMPTY

    /** 목록을 새로 받는다. 실패하면 예외 */
    suspend fun fetch(): CatalogData = withContext(Dispatchers.IO) {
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
            app.selfUpdate -> if (installed != null) AppStatus.UP_TO_DATE else AppStatus.SELF_MANAGED_MISSING
            installedCode != null && installedCode >= app.versionCode -> AppStatus.UP_TO_DATE
            !app.isPublished -> AppStatus.NOT_PUBLISHED
            Build.VERSION.SDK_INT < app.minSdk -> AppStatus.UNSUPPORTED
            installedCode == null -> AppStatus.NOT_INSTALLED
            else -> AppStatus.UPDATE_AVAILABLE
        }
        return AppState(app, status, installed?.versionName)
    }

    /**
     * 이 주소의 웹앱이 폰에 설치돼 있으면(크롬이 만든 WebAPK) 그 패키지 이름.
     * WebAPK는 자기 사이트 주소를 여는 앱으로 등록되므로, 주소를 열 수 있는 앱 중 WebAPK를 찾는다.
     */
    fun installedWebApk(url: String): String? = runCatching {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
        context.packageManager.queryIntentActivities(view, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
            .firstOrNull { it.startsWith(WEBAPK_PREFIX) }
    }.getOrNull()

    companion object {
        private const val KEY_JSON = "catalog_json"
        private const val WEBAPK_PREFIX = "org.chromium.webapk."

        fun parse(text: String): CatalogData {
            val root = JSONObject(text)
            val arr = root.getJSONArray("apps")
            val apps = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HubApp(
                    packageName = o.getString("packageName"),
                    name = o.getString("name"),
                    description = o.optString("description"),
                    icon = o.optString("icon", "📱"),
                    iconUrl = httpsOrEmpty(o.optString("iconUrl")),
                    versionCode = o.optLong("versionCode", 0),
                    versionName = o.optString("versionName"),
                    apkUrl = o.optString("apkUrl"),
                    sha256 = o.optString("sha256").lowercase(),
                    minSdk = o.optInt("minSdk", 26),
                    selfUpdate = o.optBoolean("selfUpdate", false)
                )
            }
            val byPackage = apps.associateBy { it.packageName }
            val used = mutableSetOf<String>()
            val groups = mutableListOf<AppGroup>()
            root.optJSONArray("groups")?.let { ga ->
                for (g in 0 until ga.length()) {
                    val go = ga.getJSONObject(g)
                    val ia = go.optJSONArray("items") ?: continue
                    val items = (0 until ia.length()).mapNotNull { i ->
                        val io = ia.getJSONObject(i)
                        val pkg = io.optString("app")
                        when {
                            pkg.isNotBlank() -> byPackage[pkg]?.let { used += pkg; GroupItem.App(it) }
                            io.optString("url").startsWith("https://") -> GroupItem.Web(
                                WebApp(
                                    id = io.optString("id", io.getString("url")),
                                    name = io.optString("name"),
                                    description = io.optString("description"),
                                    icon = io.optString("icon", "🌐"),
                                    iconUrl = httpsOrEmpty(io.optString("iconUrl")),
                                    url = io.getString("url")
                                )
                            )
                            else -> null   // 모르는 항목 · https가 아닌 주소는 건너뜀
                        }
                    }
                    if (items.isNotEmpty()) groups += AppGroup(go.optString("name"), items)
                }
            }
            val rest = apps.filter { it.packageName !in used }
            val extensions = parseExtensions(root)
            // 분류가 없는 옛 목록: 모든 앱을 한 페이지에
            if (groups.isEmpty() && rest.isNotEmpty())
                return CatalogData(apps, listOf(AppGroup("앱 목록", rest.map { GroupItem.App(it) })), emptyList(), extensions)
            return CatalogData(apps, groups, rest, extensions)
        }

        private fun parseExtensions(root: JSONObject): List<ExtGroup> {
            val ea = root.optJSONArray("extensions") ?: return emptyList()
            return (0 until ea.length()).mapNotNull { g ->
                val go = ea.getJSONObject(g)
                val ia = go.optJSONArray("items") ?: return@mapNotNull null
                val items = (0 until ia.length()).mapNotNull { i ->
                    val io = ia.getJSONObject(i)
                    val name = io.optString("name")
                    if (name.isBlank()) null else ExtApp(
                        id = io.optString("id", name),
                        name = name,
                        description = io.optString("description"),
                        version = io.optString("version"),
                        platform = io.optString("platform", "PC 크롬 확장"),
                        iconUrl = httpsOrEmpty(io.optString("iconUrl")),
                        url = httpsOrEmpty(io.optString("url"))
                    )
                }
                if (items.isEmpty()) null else ExtGroup(go.optString("name"), items)
            }
        }
    }
}

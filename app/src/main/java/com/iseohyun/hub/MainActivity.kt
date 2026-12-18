package com.iseohyun.hub

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import coil3.compose.SubcomposeAsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iseohyun.commongui.AppInfo
import com.iseohyun.commongui.AppShell
import com.iseohyun.commongui.ChangeEntry
import com.iseohyun.commongui.GuiCard
import com.iseohyun.commongui.GuiIcon
import com.iseohyun.commongui.GuiIcons
import com.iseohyun.commongui.GuiSettings
import com.iseohyun.commongui.GuiTheme
import com.iseohyun.commongui.LocalTokens
import com.iseohyun.commongui.NavItem
import com.iseohyun.commongui.NavSection
import com.iseohyun.commongui.PageColumn
import com.iseohyun.commongui.Radius
import com.iseohyun.commongui.RailAction
import kotlinx.coroutines.launch

private val hubInfo = AppInfo(
    name = "앱 허브",
    versionName = BuildConfig.VERSION_NAME,
    buildMark = BuildConfig.BUILD_MARK,
    description = "iseohyun 안드로이드 앱들을 Play 스토어 없이 설치하고 업데이트합니다. 목록은 iseohyun.com/apps/apps.json, 앱 파일은 각 앱의 GitHub Releases에서 받고, 받은 파일의 SHA-256 지문을 목록과 맞춰 본 뒤 설치합니다.",
    shareText = "앱 허브 — iseohyun 안드로이드 앱 설치 · 업데이트\nhttps://iseohyun.com/#/promo.html",
    changelog = listOf(
        ChangeEntry(
            "1.4.0", "2026-12-19", listOf(
                "추가" to "웹앱: 폰에 설치돼 있으면 「설치됨」과 「열기」(설치된 앱으로), 아니면 「웹으로 보기」 · 「앱 설치」(크롬으로 열고 설치 방법 안내) 두 단추",
                "바꿈" to "서랍 패널 머리의 「앱 목록」 대신 앱 허브 버전. 새 판이 있으면 눌러서 업데이트",
                "추가" to "레일의 목차 밑 「익스텐션」: 크롤링(네이버페이 · 쿠팡 결제내역), 수강신청(수영장 수강신청 도우미) — PC 크롬 확장이라 설명과 소개만"
            )
        ),
        ChangeEntry(
            "1.3.0", "2026-12-19", listOf(
                "바꿈" to "분류마다 한 페이지(수영 · QuizQuiz · 취미 · 비서 · 정보), 서랍 패널 머리에 앱 허브 아이콘",
                "추가" to "정보 분류: KoreaEvent · KoreaIssue · JapanEvents",
                "바꿈" to "앱 아이콘을 홈페이지 홍보 페이지의 대표 아이콘으로"
            )
        ),
        ChangeEntry(
            "1.2.0", "2026-12-19", listOf(
                "추가" to "분류(수영 관련 · QuizQuiz · 취미 · 비서)와 웹앱: 「웹 열기」로 브라우저에서 연다",
                "추가" to "myLore Sync: 설치돼 있으면 열기만(설치 · 업데이트는 myLore Sync가 스스로)",
                "추가" to "레일 아래 「무선 디버깅 켜기」: 권한을 준 폰은 바로 켜고, 아니면 무선 디버깅 설정 화면을 연다"
            )
        ),
        ChangeEntry(
            "1.1.0", "2026-12-19", listOf(
                "바꿈" to "WebApp Common GUI 화면 틀: 헤더 · 왼쪽 서랍 · 화면별 설정 · 전체 설정 · 문서 정보",
                "추가" to "테마 11가지(밝게 · 어둡게 · 스톤 · 네이비 · 고대비 · 브라운 · 골드 · 퍼플 · 아이보리 · 핑크 · 시스템)와 글자 크기"
            )
        ),
        ChangeEntry(
            "1.0.0", "2026-12-18", listOf(
                "추가" to "앱 목록, 설치 · 업데이트 · 열기, SHA-256 지문 확인, 스스로 업데이트"
            )
        )
    ),
    sources = listOf("앱 목록" to CATALOG_URL)
)

class MainActivity : ComponentActivity() {
    /** 화면으로 돌아올 때마다 올려서 설치 상태 · 설치 허용 여부를 다시 읽게 한다 */
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = GuiSettings(this, "apphub_settings_v1")
        setContent {
            GuiTheme(settings) { HubApp(resumeTick) }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

/** 분류 이름에 맞는 서랍 아이콘 */
private fun groupIcon(name: String): ImageVector = when (name) {
    "수영" -> GuiIcons.waves
    "QuizQuiz" -> GuiIcons.help
    "취미" -> GuiIcons.heart
    "비서" -> GuiIcons.bot
    "정보" -> GuiIcons.newspaper
    "크롤링" -> GuiIcons.receipt
    "수강신청" -> GuiIcons.calendarCheck
    else -> GuiIcons.grid
}

/** 목록 받기 · 분류 페이지 · 화면 틀. 분류 하나가 서랍의 페이지 하나 */
@Composable
private fun HubApp(resumeTick: Int) {
    val context = LocalContext.current
    val catalog = remember { Catalog(context) }
    var data by remember { mutableStateOf(catalog.cached()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    // 열 때 · 새로 받기를 누를 때 목록을 받는다
    LaunchedEffect(refreshTick) {
        loading = true
        error = null
        try {
            data = catalog.fetch()
        } catch (e: Exception) {
            error = if (data.groups.isEmpty()) "목록을 받지 못했습니다. 인터넷 연결을 확인하세요."
            else "목록을 새로 받지 못해 마지막으로 받은 목록을 보여 줍니다."
        }
        loading = false
    }

    val pages = data.groups.map { NavItem(it.name, it.name, groupIcon(it.name)) }
        .ifEmpty { listOf(NavItem("앱 목록", "앱 목록", GuiIcons.grid)) }
    // 레일의 목차 밑 「익스텐션」: 익스텐션 묶음 하나가 페이지 하나(분류 이름과 겹치지 않게 앞에 EXT)
    val sections = if (data.extensions.isEmpty()) emptyList() else listOf(
        NavSection("ext", "익스텐션", GuiIcons.puzzle, data.extensions.map { NavItem(EXT + it.name, it.name, groupIcon(it.name)) })
    )

    // 앱 허브 자신: 패널 머리의 버전 · 업데이트
    val installer = remember { Installer(context) }
    val scope = rememberCoroutineScope()
    val progress by InstallEvents.progress.collectAsState()
    val self = remember(data, resumeTick, progress) {
        data.apps.firstOrNull { it.packageName == context.packageName }?.let { catalog.stateOf(it) }
    }

    AppShell(
        info = hubInfo,
        pages = pages,
        railBottom = listOf(
            RailAction("무선 디버깅 켜기", GuiIcons.wifi) {
                Toast.makeText(context, WirelessDebugging.turnOnOrOpen(context), Toast.LENGTH_SHORT).show()
            }
        ),
        panelHeader = {
            HubLogo(28.dp)
            Spacer(Modifier.width(10.dp))
            HubVersion(self, self?.let { progress[it.app.packageName] }) { app ->
                if (context.packageManager.canRequestPackageInstalls()) scope.launch { installer.install(app) }
                else context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                )
            }
        },
        sections = sections
    ) { pageId ->
        if (pageId.startsWith(EXT)) ExtPage(
            group = data.extensions.firstOrNull { EXT + it.name == pageId },
            loading = loading,
            error = error,
            onRefresh = { refreshTick++ }
        ) else GroupPage(
            group = data.groups.firstOrNull { it.name == pageId },
            others = data.others,
            apps = data.apps,
            catalog = catalog,
            resumeTick = resumeTick,
            loading = loading,
            error = error,
            onRefresh = { refreshTick++ }
        )
    }
}

private const val EXT = "ext:"

/** 패널 머리의 앱 허브 버전. 새 판이 있으면 눌러서 업데이트(설치 허용이 꺼져 있으면 그 설정을 연다) */
@Composable
private fun HubVersion(self: AppState?, progress: InstallProgress?, onUpdate: (HubApp) -> Unit) {
    val t = LocalTokens.current
    val busy = progress is InstallProgress.Downloading || progress is InstallProgress.Installing
    val update = self?.status == AppStatus.UPDATE_AVAILABLE
    Column(
        Modifier
            .clip(RoundedCornerShape(Radius.md))
            .clickable(enabled = update && !busy, role = Role.Button, onClickLabel = "앱 허브 업데이트") { self?.let { onUpdate(it.app) } }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text("v${BuildConfig.VERSION_NAME}", color = t.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        val sub = when {
            progress is InstallProgress.Downloading -> "받는 중 ${progress.percent}%"
            progress == InstallProgress.Installing -> "설치 중…"
            progress is InstallProgress.Failed -> progress.message
            update -> "v${self!!.app.versionName} 새 판 · 눌러서 업데이트"
            self?.status == AppStatus.UP_TO_DATE -> "최신"
            else -> null
        }
        sub?.let {
            Text(
                it, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (update || progress is InstallProgress.Failed) t.alert else t.muted
            )
        }
    }
}

/** 앱 허브의 런처 아이콘(파란 바탕 + 앞면 그림) */
@Composable
private fun HubLogo(size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.22f)).background(Color(0xFF0277BD)),
        contentAlignment = Alignment.Center
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(size * 1.5f))
    }
}

@Composable
private fun GroupPage(
    group: AppGroup?,
    others: List<HubApp>,
    apps: List<HubApp>,
    catalog: Catalog,
    resumeTick: Int,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val t = LocalTokens.current
    val installer = remember { Installer(context) }
    val scope = rememberCoroutineScope()
    val progress by InstallEvents.progress.collectAsState()

    val canInstall = remember(resumeTick, progress) { context.packageManager.canRequestPackageInstalls() }
    // 설치가 끝나거나 화면에 돌아오면 상태를 다시 계산한다
    val states = remember(apps, resumeTick, progress) { apps.associate { it.packageName to catalog.stateOf(it) } }
    // 분류 밖의 앱(앱 허브 자신 등)은 업데이트 · 설치 중일 때만 맨 위에
    val pending = others.mapNotNull { states[it.packageName] }
        .filter { it.status == AppStatus.UPDATE_AVAILABLE || progress[it.app.packageName] != null }

    PageColumn {
        PageTop("앱 ${group?.items?.size ?: 0}개", loading, error, onRefresh)

        if (!canInstall) AllowInstallCard()

        val appCard: @Composable (AppState) -> Unit = { state ->
            AppCard(
                state = state,
                progress = progress[state.app.packageName],
                canInstall = canInstall,
                isSelf = state.app.packageName == context.packageName,
                onInstall = { scope.launch { installer.install(state.app) } },
                onOpen = {
                    context.packageManager.getLaunchIntentForPackage(state.app.packageName)
                        ?.let { context.startActivity(it) }
                },
                onDismissMessage = { InstallEvents.set(state.app.packageName, null) }
            )
        }
        pending.forEach { appCard(it) }

        group?.items?.forEach { item ->
            when (item) {
                is GroupItem.Web -> WebCard(item.web, catalog, resumeTick)
                is GroupItem.App -> states[item.app.packageName]?.let { appCard(it) }
            }
        }
    }
}

/** 페이지 맨 위: 개수 · 새로 받기 · 받는 중 · 오류 */
@Composable
private fun PageTop(countText: String, loading: Boolean, error: String?, onRefresh: () -> Unit) {
    val t = LocalTokens.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (loading) "목록을 받는 중…" else countText, color = t.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Row(
            Modifier
                .clip(RoundedCornerShape(Radius.pill))
                .clickable(enabled = !loading, onClick = onRefresh)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GuiIcon(GuiIcons.refresh, null, size = 14.dp, tint = if (loading) t.muted else t.fg)
            Spacer(Modifier.width(6.dp))
            Text("새로 받기", fontSize = 13.sp, color = if (loading) t.muted else t.fg)
        }
    }
    if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = t.fg, trackColor = t.active)
    error?.let { Text(it, fontSize = 13.sp, color = t.alert) }
}

/** 익스텐션 묶음 한 페이지: PC 크롬 확장이라 폰에서는 설명과 소개만 */
@Composable
private fun ExtPage(group: ExtGroup?, loading: Boolean, error: String?, onRefresh: () -> Unit) {
    val t = LocalTokens.current
    PageColumn {
        PageTop("익스텐션 ${group?.items?.size ?: 0}개", loading, error, onRefresh)
        Text("PC의 크롬에 설치하는 확장 프로그램입니다. 폰에는 설치할 수 없습니다.", fontSize = 13.sp, color = t.muted)
        group?.items?.forEach { ExtCard(it) }
    }
}

@Composable
private fun ExtCard(ext: ExtApp) {
    val context = LocalContext.current
    val t = LocalTokens.current
    GuiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(ext.iconUrl, "🧩")
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ext.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = t.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(ext.version.takeIf { it.isNotBlank() }?.let { "v$it" }, ext.platform).filterNotNull().joinToString(" · "),
                    fontSize = 12.sp, color = t.muted
                )
            }
            if (ext.url.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ext.url))) }
                }) { Text("소개") }
            }
        }
        if (ext.description.isNotBlank()) {
            Spacer(Modifier.size(8.dp))
            Text(ext.description, fontSize = 13.sp, lineHeight = 18.sp, color = t.fg)
        }
    }
}

/** 앱 대표 아이콘: 주소의 svg · png를 그리고, 없거나 받지 못하면 이모지 */
@Composable
private fun AppIcon(iconUrl: String, emoji: String) {
    val t = LocalTokens.current
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(Radius.lg)).background(t.sunken),
        contentAlignment = Alignment.Center
    ) {
        if (iconUrl.isBlank()) {
            Text(emoji, fontSize = 26.sp)
        } else {
            SubcomposeAsyncImage(
                model = iconUrl,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                error = { Text(emoji, fontSize = 26.sp) }
            )
        }
    }
}

/** '이 출처의 앱 설치 허용'이 꺼져 있을 때 */
@Composable
private fun AllowInstallCard() {
    val context = LocalContext.current
    val t = LocalTokens.current
    GuiCard {
        Text("설치를 허용해 주세요", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = t.fg)
        Spacer(Modifier.size(4.dp))
        Text(
            "앱 허브가 앱을 설치하려면 설정에서 '이 출처의 앱 설치 허용'을 한 번 켜야 합니다.",
            fontSize = 13.sp, color = t.fg
        )
        Spacer(Modifier.size(8.dp))
        Button(onClick = {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            )
        }) { Text("설정 열기") }
    }
}

@Composable
private fun AppCard(
    state: AppState,
    progress: InstallProgress?,
    canInstall: Boolean,
    isSelf: Boolean,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val app = state.app
    val t = LocalTokens.current
    GuiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app.iconUrl, app.icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = t.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(versionLine(state), fontSize = 12.sp, color = t.muted)
            }
            Spacer(Modifier.width(8.dp))
            ActionButton(state, progress, canInstall, isSelf, onInstall, onOpen)
        }

        if (app.description.isNotBlank()) {
            Spacer(Modifier.size(8.dp))
            Text(app.description, fontSize = 13.sp, lineHeight = 18.sp, color = t.fg)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
            when (progress) {
                is InstallProgress.Downloading -> {
                    LinearProgressIndicator(
                        progress = { progress.percent / 100f },
                        modifier = Modifier.fillMaxWidth(), color = t.fg, trackColor = t.active
                    )
                    Text("받는 중 ${progress.percent}%", fontSize = 12.sp, color = t.muted)
                }
                InstallProgress.Installing -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = t.fg, trackColor = t.active)
                    Text("설치 중…", fontSize = 12.sp, color = t.muted)
                }
                is InstallProgress.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(progress.message, fontSize = 12.sp, color = t.alert, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = onDismissMessage) { Text("닫기", fontSize = 12.sp) }
                }
                InstallProgress.Done, null -> Unit
            }
        }
    }
}

/**
 * 웹앱 한 칸. 폰에 설치돼 있으면(크롬이 만든 웹앱) 「설치됨」과 「열기」(설치된 앱으로),
 * 아니면 두 아이콘 단추: 「웹으로 보기」(브라우저) · 「앱 설치」(크롬으로 열고 설치 방법 안내).
 * 다른 앱이 웹앱을 바로 설치할 수는 없어서 설치는 크롬 메뉴로 한다.
 */
@Composable
private fun WebCard(web: WebApp, catalog: Catalog, resumeTick: Int) {
    val context = LocalContext.current
    val t = LocalTokens.current
    val installed = remember(web.url, resumeTick) { catalog.installedWebApk(web.url) }
    var guide by remember { mutableStateOf(false) }
    val host = Uri.parse(web.url).host ?: web.url
    GuiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(web.iconUrl, web.icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(web.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = t.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (installed != null) "설치됨 · $host" else host,
                    fontSize = 12.sp, color = t.muted, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (installed != null) {
                FilledTonalButton(onClick = {
                    val launch = context.packageManager.getLaunchIntentForPackage(installed)
                        ?: Intent(Intent.ACTION_VIEW, Uri.parse(web.url)).setPackage(installed)
                    runCatching { context.startActivity(launch) }
                }) { Text("열기") }
            } else {
                Row(horizontalArrangement = spacedBy(8.dp)) {
                    IconAction(GuiIcons.globe, "웹으로 보기") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(web.url))) }
                    }
                    IconAction(GuiIcons.download, "앱 설치") { guide = true }
                }
            }
        }
        if (web.description.isNotBlank()) {
            Spacer(Modifier.size(8.dp))
            Text(web.description, fontSize = 13.sp, lineHeight = 18.sp, color = t.fg)
        }
    }
    if (guide) AlertDialog(
        onDismissRequest = { guide = false },
        title = { Text("${web.name} 앱 설치") },
        text = {
            Text(
                "크롬에서 사이트가 열리면 오른쪽 위 ⋮ 메뉴의 「앱 설치」 또는 「홈 화면에 추가」를 누르세요. " +
                    "설치한 뒤 앱 허브로 돌아오면 「설치됨」으로 바뀝니다."
            )
        },
        confirmButton = {
            TextButton(onClick = {
                guide = false
                openInChrome(context, web.url)
            }) { Text("크롬으로 열기") }
        },
        dismissButton = { TextButton(onClick = { guide = false }) { Text("취소") } }
    )
}

/** 크롬이 있으면 크롬으로(웹앱 설치는 크롬 메뉴에서), 없으면 기본 브라우저로 */
private fun openInChrome(context: android.content.Context, url: String) {
    val view = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(Intent(view).setPackage("com.android.chrome")) }
        .onFailure { runCatching { context.startActivity(view) } }
}

/** 둥근 테두리 아이콘 단추 + 아래 작은 이름 */
@Composable
private fun IconAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val t = LocalTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.dp, t.line, CircleShape)
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) { GuiIcon(icon, null, size = 20.dp) }
        Spacer(Modifier.size(2.dp))
        Text(label, fontSize = 10.sp, color = t.muted)
    }
}

private fun versionLine(state: AppState): String = when (state.status) {
    AppStatus.NOT_PUBLISHED -> "준비 중"
    AppStatus.SELF_MANAGED_MISSING -> "설치 안 됨 · 이 앱은 따로 설치합니다"
    AppStatus.UNSUPPORTED -> "이 폰의 안드로이드 버전에서는 쓸 수 없음"
    AppStatus.NOT_INSTALLED -> "v${state.app.versionName} · 설치 안 됨"
    AppStatus.UPDATE_AVAILABLE -> "v${state.installedVersionName} → v${state.app.versionName} 업데이트"
    AppStatus.UP_TO_DATE ->
        if (state.app.selfUpdate) "v${state.installedVersionName} · 스스로 업데이트" else "v${state.installedVersionName} · 최신"
}

@Composable
private fun ActionButton(
    state: AppState,
    progress: InstallProgress?,
    canInstall: Boolean,
    isSelf: Boolean,
    onInstall: () -> Unit,
    onOpen: () -> Unit
) {
    val busy = progress is InstallProgress.Downloading || progress is InstallProgress.Installing
    when (state.status) {
        AppStatus.NOT_INSTALLED -> Button(onClick = onInstall, enabled = canInstall && !busy) { Text("설치") }
        AppStatus.UPDATE_AVAILABLE -> Button(onClick = onInstall, enabled = canInstall && !busy) { Text("업데이트") }
        AppStatus.UP_TO_DATE -> if (!isSelf) FilledTonalButton(onClick = onOpen) { Text("열기") }
        AppStatus.NOT_PUBLISHED, AppStatus.SELF_MANAGED_MISSING, AppStatus.UNSUPPORTED -> Unit
    }
}

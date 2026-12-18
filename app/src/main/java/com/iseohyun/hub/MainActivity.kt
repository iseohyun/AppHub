package com.iseohyun.hub

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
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
import com.iseohyun.commongui.PageColumn
import com.iseohyun.commongui.Radius
import kotlinx.coroutines.launch

private val hubInfo = AppInfo(
    name = "앱 허브",
    versionName = BuildConfig.VERSION_NAME,
    buildMark = BuildConfig.BUILD_MARK,
    description = "iseohyun 안드로이드 앱들을 Play 스토어 없이 설치하고 업데이트합니다. 목록은 iseohyun.com/apps/apps.json, 앱 파일은 각 앱의 GitHub Releases에서 받고, 받은 파일의 SHA-256 지문을 목록과 맞춰 본 뒤 설치합니다.",
    shareText = "앱 허브 — iseohyun 안드로이드 앱 설치 · 업데이트\nhttps://iseohyun.com/#/promo.html",
    changelog = listOf(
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
            GuiTheme(settings) {
                AppShell(
                    info = hubInfo,
                    pages = listOf(NavItem("apps", "앱 목록", GuiIcons.grid))
                ) { HubScreen(resumeTick) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

@Composable
fun HubScreen(resumeTick: Int) {
    val context = LocalContext.current
    val t = LocalTokens.current
    val catalog = remember { Catalog(context) }
    val installer = remember { Installer(context) }
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf(catalog.cached()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val progress by InstallEvents.progress.collectAsState()

    // 열 때 · 새로 받기를 누를 때 목록을 받는다
    LaunchedEffect(refreshTick) {
        loading = true
        error = null
        try {
            apps = catalog.fetch()
        } catch (e: Exception) {
            error = if (apps.isEmpty()) "목록을 받지 못했습니다. 인터넷 연결을 확인하세요."
            else "목록을 새로 받지 못해 마지막으로 받은 목록을 보여 줍니다."
        }
        loading = false
    }

    val canInstall = remember(resumeTick, progress) { context.packageManager.canRequestPackageInstalls() }
    // 설치가 끝나거나 화면에 돌아오면 상태를 다시 계산한다
    val states = remember(apps, resumeTick, progress) { apps.map { catalog.stateOf(it) } }

    PageColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (loading) "목록을 받는 중…" else "앱 ${states.size}개",
                color = t.muted, fontSize = 13.sp, modifier = Modifier.weight(1f)
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(Radius.pill))
                    .clickable(enabled = !loading) { refreshTick++ }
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

        if (!canInstall) AllowInstallCard()

        states.forEach { state ->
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
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(Radius.lg)).background(t.sunken),
                contentAlignment = Alignment.Center
            ) { Text(app.icon, fontSize = 26.sp) }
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

private fun versionLine(state: AppState): String = when (state.status) {
    AppStatus.NOT_PUBLISHED -> "준비 중"
    AppStatus.UNSUPPORTED -> "이 폰의 안드로이드 버전에서는 쓸 수 없음"
    AppStatus.NOT_INSTALLED -> "v${state.app.versionName} · 설치 안 됨"
    AppStatus.UPDATE_AVAILABLE -> "v${state.installedVersionName} → v${state.app.versionName} 업데이트"
    AppStatus.UP_TO_DATE -> "v${state.installedVersionName} · 최신"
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
        AppStatus.NOT_PUBLISHED, AppStatus.UNSUPPORTED -> Unit
    }
}

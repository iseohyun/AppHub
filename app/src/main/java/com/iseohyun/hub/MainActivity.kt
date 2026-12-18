package com.iseohyun.hub

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** 화면으로 돌아올 때마다 올려서 설치 상태 · 설치 허용 여부를 다시 읽게 한다 */
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HubTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    HubScreen(resumeTick = resumeTick, modifier = Modifier.padding(padding))
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

@Composable
fun HubTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme(primary = Color(0xFF0277BD))
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun HubScreen(resumeTick: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val catalog = remember { Catalog(context) }
    val installer = remember { Installer(context) }
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf(catalog.cached()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val progress by InstallEvents.progress.collectAsState()

    // 열 때 · 새로 고침을 누를 때 목록을 받는다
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

    val canInstall = remember(resumeTick, progress) {
        context.packageManager.canRequestPackageInstalls()
    }
    // 설치가 끝나거나 화면에 돌아오면 상태를 다시 계산한다
    val states = remember(apps, resumeTick, progress) { apps.map { catalog.stateOf(it) } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "앱 허브",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = { refreshTick++ },
                enabled = !loading,
                modifier = Modifier.size(38.dp)
            ) {
                Text("↻", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.size(8.dp))
        }

        error?.let {
            Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.size(8.dp))
        }

        if (!canInstall) {
            AllowInstallCard()
            Spacer(Modifier.size(12.dp))
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(states, key = { it.app.packageName }) { state ->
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
}

/** '이 출처의 앱 설치 허용'이 꺼져 있을 때 */
@Composable
private fun AllowInstallCard() {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("설치를 허용해 주세요", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                "앱 허브가 앱을 설치하려면 설정에서 '이 출처의 앱 설치 허용'을 한 번 켜야 합니다.",
                fontSize = 13.sp
            )
            Button(onClick = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }) { Text("설정 열기") }
        }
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
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) { Text(app.icon, fontSize = 30.sp) }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(versionLine(state), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
                ActionButton(state, progress, canInstall, isSelf, onInstall, onOpen)
            }

            if (app.description.isNotBlank()) {
                Text(app.description, fontSize = 13.sp, lineHeight = 18.sp)
            }

            when (progress) {
                is InstallProgress.Downloading -> {
                    LinearProgressIndicator(
                        progress = { progress.percent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("받는 중 ${progress.percent}%", fontSize = 12.sp)
                }
                InstallProgress.Installing -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("설치 중…", fontSize = 12.sp)
                }
                is InstallProgress.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        progress.message,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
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

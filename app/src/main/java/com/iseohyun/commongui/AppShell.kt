package com.iseohyun.commongui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 서랍(레일 · 패널)의 메뉴 한 줄 = 앱의 화면 하나 */
data class NavItem(val id: String, val label: String, val icon: ImageVector)

/**
 * 레일의 목차 단추 밑에 놓는 다른 목록 하나(익스텐션 등). 레일 단추를 누르면 패널이 이 목록의 페이지들로 바뀐다.
 * header가 없으면 패널 머리에 아이콘과 이름.
 */
data class NavSection(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val pages: List<NavItem>,
    val header: (@Composable RowScope.() -> Unit)? = null
)

/** 레일 아래 그룹(문서 정보 위)에 놓는 단추 하나. 레일은 아이콘만 보이므로 label은 읽어 주는 이름 */
data class RailAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** 변경 이력 한 판. 바뀐 내용 앞의 태그: 추가 / 바꿈 / 고침 / 삭제 */
data class ChangeEntry(val version: String, val date: String, val items: List<Pair<String, String>>)

/** 문서 정보에 보이는 앱 정보 */
data class AppInfo(
    val name: String,
    val versionName: String,
    val buildMark: String,              // YYYYMMDDvN
    val description: String,
    val shareText: String,              // 헤더 공유 단추가 보내는 글
    val changelog: List<ChangeEntry>,
    val sources: List<Pair<String, String>> = emptyList()   // 참조 · 자료 출처 (이름, 내용)
)

const val PAGE_SETTINGS = "_settings"
const val PAGE_ABOUT = "_about"

/**
 * WebApp Common GUI의 화면 틀(rules/screen.md)을 폰 앱에 옮긴 것.
 * - 헤더 48: 메뉴 · 제목 | 공유 · 설정. 헤더 탭은 두지 않는다(모바일 앱 결정). 필터는 쓰는 화면이 없어 두지 않는다.
 * - 960 미만: 레일 + 패널을 왼쪽 서랍으로. 이상: 레일은 늘 보이고 패널이 본문을 밀어낸다.
 * - 톱니: 지금 화면의 설정을 헤더 아래로 펼치고, 맨 아래 「테마」 줄과 「상세」(전체 설정).
 * - 레일 아래 그룹의 정보 아이콘은 문서 정보 페이지를 부른다.
 */
@Composable
fun AppShell(
    info: AppInfo,
    pages: List<NavItem>,
    screenSettings: (pageId: String) -> (@Composable ColumnScope.() -> Unit)? = { null },
    railBottom: List<RailAction> = emptyList(),
    panelHeader: (@Composable RowScope.() -> Unit)? = null,   // 패널 머리(없으면 앱 이름)
    sections: List<NavSection> = emptyList(),                  // 레일의 목차 밑 다른 목록들
    content: @Composable (pageId: String) -> Unit
) {
    val t = LocalTokens.current
    var current by rememberSaveable { mutableStateOf(pages.first().id) }
    var lastMain by rememberSaveable { mutableStateOf(pages.first().id) }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var panelOpen by rememberSaveable { mutableStateOf(true) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var sectionId by rememberSaveable { mutableStateOf<String?>(null) }   // 패널이 보이는 목록(null = 목차)
    val context = LocalContext.current
    val allPages = pages + sections.flatMap { it.pages }
    val section = sections.firstOrNull { it.id == sectionId }

    // 페이지 목록이 바뀌어(목록을 새로 받는 등) 지금 페이지가 없어지면 첫 페이지로
    if (current != PAGE_SETTINGS && current != PAGE_ABOUT && allPages.none { it.id == current }) current = pages.first().id
    if (allPages.none { it.id == lastMain }) lastMain = pages.first().id

    val go: (String) -> Unit = { id ->
        if (id != PAGE_SETTINGS && id != PAGE_ABOUT) lastMain = id
        current = id
        drawerOpen = false
        settingsOpen = false
    }

    // 뒤로: 열린 판 · 서랍부터 닫고, 보조 페이지면 마지막 화면으로
    BackHandler(enabled = settingsOpen || drawerOpen || current == PAGE_SETTINGS || current == PAGE_ABOUT) {
        when {
            settingsOpen -> settingsOpen = false
            drawerOpen -> drawerOpen = false
            else -> current = lastMain
        }
    }

    val title = when (current) {
        PAGE_SETTINGS -> "전체 설정"
        PAGE_ABOUT -> "문서 정보"
        else -> allPages.firstOrNull { it.id == current }?.label ?: info.name
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(t.bg)) {
        val wide = maxWidth >= Frame.wide

        Column(Modifier.fillMaxSize()) {
            // 헤더
            Column(Modifier.background(t.sunken).statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(Frame.headerH).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SysIconButton(GuiIcons.menu, "메뉴", pressed = if (wide) panelOpen else drawerOpen) {
                        if (wide) panelOpen = !panelOpen else drawerOpen = true
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        title, color = t.fg, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    SysIconButton(GuiIcons.share, "공유") {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, info.shareText)
                        context.startActivity(Intent.createChooser(send, "${info.name} 공유"))
                    }
                    Spacer(Modifier.width(4.dp))
                    SysIconButton(GuiIcons.gear, "이 화면 설정", pressed = settingsOpen) { settingsOpen = !settingsOpen }
                }
                HorizontalDivider(color = t.line)
            }

            // 화면별 설정 판 (헤더 아래로 펼침)
            AnimatedVisibility(
                visible = settingsOpen,
                enter = expandVertically(tween(Motion.base)) + fadeIn(tween(Motion.base)),
                exit = shrinkVertically(tween(Motion.base)) + fadeOut(tween(Motion.base))
            ) {
                val maxH = (LocalConfiguration.current.screenHeightDp * 0.7f).dp
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxH)
                        .background(t.bg)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    val own = if (current == PAGE_SETTINGS || current == PAGE_ABOUT) null else screenSettings(current)
                    if (own != null) own() else {
                        Text("이 화면에만 해당하는 설정은 없습니다", color = t.muted, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                    }
                    RowDivider()
                    ThemeRow(showDetail = true, onDetail = { go(PAGE_SETTINGS) })
                }
            }
            if (settingsOpen) HorizontalDivider(color = t.line)

            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (wide) {
                    // 넓은 화면: 보고 있는 목록의 단추를 다시 누르면 패널을 닫고, 다른 목록이면 그 목록으로 연다
                    val pick: (String?) -> Unit = { id ->
                        if (panelOpen && sectionId == id) panelOpen = false else { sectionId = id; panelOpen = true }
                    }
                    Rail(current, railBottom, sections, shown = if (panelOpen) sectionId ?: RAIL_LIST else null, onPick = pick, onAbout = { go(PAGE_ABOUT) })
                    AnimatedVisibility(
                        visible = panelOpen,
                        enter = expandHorizontally(tween(Motion.base)),
                        exit = shrinkHorizontally(tween(Motion.base))
                    ) {
                        Panel(info, section?.pages ?: pages, current, panelHeaderOf(section, panelHeader), onPick = go, onClose = { panelOpen = false }, showClose = true)
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight().navigationBarsPadding()) {
                    when (current) {
                        PAGE_SETTINGS -> SettingsPage()
                        PAGE_ABOUT -> AboutPage(info)
                        else -> content(current)
                    }
                }
            }
        }

        // 좁은 화면: 서랍
        if (!wide) {
            AnimatedVisibility(drawerOpen, enter = fadeIn(tween(Motion.slow)), exit = fadeOut(tween(Motion.slow))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(t.scrim)
                        .clickable(remember { MutableInteractionSource() }, indication = null) { drawerOpen = false }
                )
            }
            AnimatedVisibility(
                drawerOpen,
                enter = slideInHorizontally(tween(Motion.slow)) { -it },
                exit = slideOutHorizontally(tween(Motion.slow)) { -it }
            ) {
                Row(Modifier.fillMaxHeight().background(t.sunken).statusBarsPadding().navigationBarsPadding()) {
                    Rail(current, railBottom, sections, shown = sectionId ?: RAIL_LIST, onPick = { sectionId = it }, onAbout = { go(PAGE_ABOUT) })
                    Panel(info, section?.pages ?: pages, current, panelHeaderOf(section, panelHeader), onPick = go, onClose = { drawerOpen = false }, showClose = false)
                }
            }
        }
    }
}

private const val RAIL_LIST = "_list"

/** 패널 머리: 목차면 앱이 준 머리, 다른 목록이면 그 목록의 머리(없으면 아이콘 + 이름) */
private fun panelHeaderOf(section: NavSection?, main: (@Composable RowScope.() -> Unit)?): (@Composable RowScope.() -> Unit)? =
    if (section == null) main else section.header ?: {
        val t = LocalTokens.current
        GuiIcon(section.icon, null, size = 22.dp)
        Spacer(Modifier.width(10.dp))
        Text(section.label, color = t.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }

/** 헤더 시스템 아이콘: 32 정사각, 열려 있으면 채운 모양 */
@Composable
private fun SysIconButton(icon: ImageVector, label: String, pressed: Boolean = false, onClick: () -> Unit) {
    val t = LocalTokens.current
    Box(
        Modifier
            .size(Frame.sysIcon)
            .clip(RoundedCornerShape(Radius.md))
            .background(if (pressed) t.active else t.sunken)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { GuiIcon(icon, null, size = 20.dp) }
}

@Composable
private fun Rail(
    current: String,
    bottom: List<RailAction>,
    sections: List<NavSection>,
    shown: String?,                 // 패널이 보이는 목록(RAIL_LIST · 목록 id), 닫혔으면 null
    onPick: (String?) -> Unit,      // null = 목차
    onAbout: () -> Unit
) {
    val t = LocalTokens.current
    Column(
        Modifier.width(Frame.railW).fillMaxHeight().background(t.sunken).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RailButton(GuiIcons.list, "목차", shown == RAIL_LIST) { onPick(null) }
        sections.forEach { s ->
            Spacer(Modifier.height(6.dp))
            RailButton(s.icon, s.label, shown == s.id) { onPick(s.id) }
        }
        Spacer(Modifier.weight(1f))
        bottom.forEach { a ->
            RailButton(a.icon, a.label, false, a.onClick)
            Spacer(Modifier.height(6.dp))
        }
        RailButton(GuiIcons.info, "문서 정보", current == PAGE_ABOUT, onAbout)
    }
}

@Composable
private fun RailButton(icon: ImageVector, label: String, pressed: Boolean, onClick: () -> Unit) {
    val t = LocalTokens.current
    Box(
        Modifier
            .size(Frame.railBtn)
            .clip(CircleShape)
            .background(if (pressed) t.active else t.sunken)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { GuiIcon(icon, null, size = 24.dp) }
}

@Composable
private fun Panel(
    info: AppInfo,
    pages: List<NavItem>,
    current: String,
    header: (@Composable RowScope.() -> Unit)?,
    onPick: (String) -> Unit,
    onClose: () -> Unit,
    showClose: Boolean
) {
    val t = LocalTokens.current
    Column(Modifier.width(Frame.panelW).fillMaxHeight().background(t.sunken)) {
        Row(
            Modifier.fillMaxWidth().height(Frame.headerH).padding(start = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (header != null) Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { header() }
            else Text(info.name, color = t.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (showClose) SysIconButton(GuiIcons.x, "목차 닫기", onClick = onClose)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            pages.forEach { p ->
                val on = p.id == current
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.md))
                        .background(if (on) t.active else t.sunken)
                        .clickable { onPick(p.id) }
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GuiIcon(p.icon, null, size = 20.dp, tint = if (on) t.fg else t.muted)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        p.label, color = t.fg, fontSize = 15.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        // 하단 블록: 버전
        HorizontalDivider(color = t.line)
        Text(
            "v${info.versionName} · ${info.buildMark}",
            color = t.muted, fontSize = 12.sp, modifier = Modifier.padding(14.dp)
        )
    }
}

/* ---------- 설정 줄 · 고르기 단추 (화면별 설정 · 전체 설정 · 문서 정보가 같이 씀) ---------- */

/** 설정 한 줄: 왼쪽 76 항목 이름(0.8rem 굵게), 오른쪽 내용 */
@Composable
fun SettingRow(label: String, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Text(
            label, color = t.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.width(76.dp).padding(top = 6.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), content = content)
    }
}

/** 설정 줄 사이의 선(점선 대신 옅은 선) */
@Composable
fun RowDivider() {
    HorizontalDivider(color = LocalTokens.current.line.copy(alpha = 0.6f))
}

/** 고르기 단추: 알약형. 켜지면 글자색으로 채운 면 */
@Composable
fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val t = LocalTokens.current
    Box(
        Modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(if (selected) t.fg else t.surface)
            .border(1.dp, if (selected) t.fg else t.line, RoundedCornerShape(Radius.pill))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label, fontSize = 13.sp, color = if (selected) t.surface else t.fg,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** 「테마」 줄. 화면별 설정의 맨 아래에서는 「상세」(전체 설정)를 함께 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeRow(showDetail: Boolean, onDetail: () -> Unit = {}) {
    val settings = LocalGuiSettings.current
    SettingRow("테마") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Skin.entries.forEach { s ->
                OptionChip(s.label, settings.skin == s) { settings.updateSkin(s) }
            }
            if (showDetail) {
                val t = LocalTokens.current
                Text(
                    "상세 ›", color = t.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .clickable(onClick = onDetail)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** 카드: 표면 위에 둥근 모서리 12, 선 테두리 */
@Composable
fun GuiCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .background(t.surface)
            .border(1.dp, t.line, RoundedCornerShape(Radius.lg))
            .padding(14.dp),
        content = content
    )
}

/** 카드 제목 */
@Composable
fun CardTitle(text: String) {
    val t = LocalTokens.current
    Text(text, color = t.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
}

/** 본문 영역: 세로로 굴리고, 좌우 16 여백, 넓은 화면에서는 가운데 최대 폭 */
@Composable
fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/* ---------- 전체 설정 · 문서 정보 ---------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPage() {
    val settings = LocalGuiSettings.current
    val t = LocalTokens.current
    PageColumn {
        GuiCard {
            ThemeRow(showDetail = false)
            RowDivider()
            SettingRow("글자 크기") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontSize.entries.forEach { f -> OptionChip(f.label, settings.fontSize == f) { settings.updateFontSize(f) } }
                }
            }
            RowDivider()
            SettingRow("되돌리기") {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .border(1.dp, t.line, RoundedCornerShape(Radius.pill))
                        .clickable { settings.reset() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GuiIcon(GuiIcons.reset, null, size = 14.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("처음 값으로", fontSize = 13.sp, color = t.fg)
                }
                Text("테마와 글자 크기를 처음 값으로 돌립니다.", fontSize = 12.sp, color = t.muted, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun AboutPage(info: AppInfo) {
    val t = LocalTokens.current
    PageColumn {
        GuiCard {
            CardTitle("이 문서")
            Text(info.description, color = t.fg, fontSize = 14.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(6.dp))
            SettingRow("정식 버전") { InfoText("v${info.versionName}") }
            RowDivider()
            SettingRow("빌드 표시") { InfoText(info.buildMark) }
            RowDivider()
            SettingRow("화면 규칙") { InfoText("WebApp Common GUI $COMMON_GUI_VERSION") }
            info.sources.forEach { (k, v) ->
                RowDivider()
                SettingRow(k) { InfoText(v) }
            }
        }
        GuiCard {
            CardTitle("변경 이력")
            info.changelog.forEachIndexed { i, e ->
                if (i > 0) RowDivider()
                Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("v${e.version} · ${e.date}", color = t.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    e.items.forEach { (tag, text) ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                tag, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = t.fg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.sm))
                                    .background(t.active)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text, color = t.fg, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoText(text: String) {
    Text(text, color = LocalTokens.current.fg, fontSize = 14.sp, modifier = Modifier.padding(top = 5.dp))
}

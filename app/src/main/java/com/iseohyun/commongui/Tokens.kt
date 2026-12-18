package com.iseohyun.commongui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * WebApp Common GUI v0.6.4 토큰을 안드로이드(Compose)로 옮긴 것.
 * 원본: C:\git\html\sh-standard\webapp-common-gui\tokens.css, rules/screen.md 「색과 테마」「토큰 목록」
 * 화면 코드는 색 값을 직접 쓰지 않고 이 역할 이름만 쓴다.
 * 이 commongui 패키지는 앱마다 같은 파일을 복사해 쓴다(.agents/rules/common-gui.md에 판 기록).
 */

const val COMMON_GUI_VERSION = "v0.6.4"

@Immutable
data class Tokens(
    val bg: Color,
    val surface: Color,
    val sunken: Color,
    val line: Color,
    val fg: Color,
    val muted: Color,
    val active: Color,
    val scrim: Color,
    val daySun: Color,
    val daySat: Color,
    val heat: Color,
    val alert: Color,
    val accentTheme: Color,
    val isDark: Boolean
) {
    /** 앱은 강조색을 따로 두지 않으면 테마 강조를 쓴다 */
    val accent: Color get() = accentTheme
    /** 문서 본문 바탕: 밝게 · 스톤은 흰색, 그 밖은 표면 */
    val paper: Color get() = surface
}

/** 테마. 설정의 테마 줄에 이 순서로 놓는다(시스템은 맨 끝, 처음 값). */
enum class Skin(val key: String, val label: String) {
    LIGHT("light", "밝게"),
    DARK("dark", "어둡게"),
    GRAY("gray", "스톤"),
    NAVY("navy", "네이비"),
    CONTRAST("contrast", "고대비"),
    BROWN("brown", "브라운"),
    GOLD("gold", "골드"),
    PURPLE("purple", "퍼플"),
    IVORY("ivory", "아이보리"),
    PINK("pink", "핑크"),
    SYSTEM("system", "시스템");

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

private fun c(hex: Long) = Color(0xFF000000 or hex)
private fun ca(rgb: Long, alpha: Float) = c(rgb).copy(alpha = alpha)

private val LightTokens = Tokens(
    bg = c(0xf5f6f5), surface = c(0xffffff), sunken = c(0xe9eceb), line = c(0xd5dad7),
    fg = c(0x1b1e1d), muted = c(0x5c6461), active = c(0xdce1de), scrim = ca(0x141816, 0.42f),
    daySun = c(0xb3261e), daySat = c(0x2456a6), heat = c(0xe8590c), alert = c(0xd32f2f),
    accentTheme = c(0x1b1e1d), isDark = false
)

private val DarkTokens = Tokens(
    bg = c(0x141615), surface = c(0x1c1f1e), sunken = c(0x0f1110), line = c(0x303533),
    fg = c(0xe8ebe9), muted = c(0x9aa39f), active = c(0x2c312f), scrim = ca(0x000000, 0.6f),
    daySun = c(0xf0958d), daySat = c(0x8fb4ef), heat = c(0xff8a4c), alert = c(0xff7a70),
    accentTheme = c(0xe8ebe9), isDark = true
)

fun tokensFor(skin: Skin, systemDark: Boolean): Tokens = when (skin) {
    Skin.SYSTEM -> if (systemDark) DarkTokens else LightTokens
    Skin.LIGHT -> LightTokens
    Skin.DARK -> DarkTokens
    Skin.GRAY -> Tokens(
        bg = c(0xe6e6e6), surface = c(0xf3f3f3), sunken = c(0xd6d6d6), line = c(0xbcbcbc),
        fg = c(0x1f1f1f), muted = c(0x575757), active = c(0xc8c8c8), scrim = ca(0x000000, 0.45f),
        daySun = c(0x1f1f1f), daySat = c(0x575757), heat = c(0x1f1f1f), alert = c(0x1f1f1f),
        accentTheme = c(0x1f1f1f), isDark = false
    )
    Skin.NAVY -> Tokens(
        bg = c(0x0f1b2d), surface = c(0x16263d), sunken = c(0x0a1322), line = c(0x2a3d5a),
        fg = c(0xe6edf7), muted = c(0x9db0c9), active = c(0x233652), scrim = ca(0x000000, 0.6f),
        daySun = c(0xff9d94), daySat = c(0x9cc4ff), heat = c(0xffa35c), alert = c(0xff7a70),
        accentTheme = c(0xe6edf7), isDark = true
    )
    Skin.CONTRAST -> Tokens(
        bg = c(0x000000), surface = c(0x0e0e0e), sunken = c(0x121212), line = c(0xb0b0b0),
        fg = c(0xffffff), muted = c(0xd4d4d4), active = c(0x3a3a3a), scrim = ca(0x000000, 0.75f),
        daySun = c(0xff9a9a), daySat = c(0x9cc8ff), heat = c(0xffd400), alert = c(0xff8a80),
        accentTheme = c(0xffd400), isDark = true
    )
    Skin.BROWN -> Tokens(
        bg = c(0xf2e9dd), surface = c(0xfbf6ef), sunken = c(0xe6d8c5), line = c(0xd4c0a8),
        fg = c(0x2b1f16), muted = c(0x69513f), active = c(0xdfcbb3), scrim = ca(0x2b1f16, 0.45f),
        daySun = c(0xa4301b), daySat = c(0x28528c), heat = c(0xa0612a), alert = c(0xa9331d),
        accentTheme = c(0x875122), isDark = false
    )
    Skin.GOLD -> Tokens(
        bg = c(0xf6eed8), surface = c(0xfdfaf0), sunken = c(0xebdfba), line = c(0xdacb98),
        fg = c(0x29220f), muted = c(0x65562c), active = c(0xe6d6a4), scrim = ca(0x29220f, 0.45f),
        daySun = c(0xa3301c), daySat = c(0x28508a), heat = c(0xa07408), alert = c(0xb1351e),
        accentTheme = c(0x7e5c04), isDark = false
    )
    Skin.PURPLE -> Tokens(
        bg = c(0xf3eff9), surface = c(0xfcfaff), sunken = c(0xe5ddf2), line = c(0xd2c6e7),
        fg = c(0x231a33), muted = c(0x5c5174), active = c(0xdcd0ee), scrim = ca(0x231a33, 0.45f),
        daySun = c(0xad2638), daySat = c(0x2a51a6), heat = c(0x7c4ddb), alert = c(0xba2626),
        accentTheme = c(0x6941b6), isDark = false
    )
    Skin.IVORY -> Tokens(
        bg = c(0xf8f4e8), surface = c(0xfffdf6), sunken = c(0xece5d0), line = c(0xdcd2b8),
        fg = c(0x25211a), muted = c(0x5f5848), active = c(0xe5dcc3), scrim = ca(0x25211a, 0.42f),
        daySun = c(0xa8301c), daySat = c(0x285296), heat = c(0xc0612b), alert = c(0xb83729),
        accentTheme = c(0x2c5a8a), isDark = false
    )
    Skin.PINK -> Tokens(
        bg = c(0xfbf0f3), surface = c(0xfffafb), sunken = c(0xf1dce3), line = c(0xe4c5cf),
        fg = c(0x2b1820), muted = c(0x6b5060), active = c(0xecd2db), scrim = ca(0x2b1820, 0.45f),
        daySun = c(0xad2420), daySat = c(0x2953a6), heat = c(0xc93f72), alert = c(0xb2370e),
        accentTheme = c(0xb2305f), isDark = false
    )
}

val LocalTokens = staticCompositionLocalOf { LightTokens }

/** 모서리 세 단계와 알약형 */
object Radius {
    val sm = 4.dp
    val md = 8.dp
    val lg = 12.dp
    val pill = 999.dp
}

/** 화면 틀 치수 */
object Frame {
    val railW = 60.dp
    val panelW = 240.dp
    val headerH = 48.dp
    val wide = 960.dp          // 이 폭부터 레일 · 패널을 서랍이 아닌 고정으로
    val sysIcon = 32.dp        // 헤더 시스템 아이콘 버튼
    val railBtn = 42.dp
}

/** 전환 시간(ms): 호버 · 색 0.15s, 패널 0.3s, 서랍 0.5s */
object Motion {
    const val fast = 150
    const val base = 300
    const val slow = 500
}

package com.iseohyun.commongui

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.edit
import org.json.JSONObject

/** 글자 크기(전체 설정) */
enum class FontSize(val key: String, val label: String, val scale: Float) {
    SMALL("small", "작게", 0.9f),
    NORMAL("normal", "보통", 1.0f),
    LARGE("large", "크게", 1.15f);

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

/**
 * 전체 설정 값. 기기에 `<앱>_settings_v1` 키로 JSON 하나로 둔다(rules/screen.md 「기억하기」).
 * 읽을 때 항목마다 허용된 값인지 보고, 어긋난 항목만 처음 값으로 둔다. 읽기 · 쓰기가 실패해도 처음 값으로 동작한다.
 */
class GuiSettings(context: Context, private val storageKey: String) {
    private val prefs = context.getSharedPreferences("commongui", Context.MODE_PRIVATE)

    var skin by mutableStateOf(Skin.SYSTEM)
        private set
    var fontSize by mutableStateOf(FontSize.NORMAL)
        private set

    init {
        try {
            prefs.getString(storageKey, null)?.let {
                val o = JSONObject(it)
                skin = Skin.of(o.optString("skin"))
                fontSize = FontSize.of(o.optString("fontSize"))
            }
        } catch (e: Exception) {
            Log.w("commongui", "설정을 읽지 못해 처음 값으로 둡니다", e)
        }
    }

    fun updateSkin(value: Skin) { skin = value; save() }
    fun updateFontSize(value: FontSize) { fontSize = value; save() }
    fun reset() { skin = Skin.SYSTEM; fontSize = FontSize.NORMAL; save() }

    private fun save() {
        try {
            prefs.edit {
                putString(storageKey, JSONObject().put("skin", skin.key).put("fontSize", fontSize.key).toString())
            }
        } catch (e: Exception) {
            Log.w("commongui", "설정을 저장하지 못했습니다", e)
        }
    }
}

val LocalGuiSettings = staticCompositionLocalOf<GuiSettings> { error("GuiTheme 밖에서 설정을 읽었습니다") }

/**
 * 테마를 적용한다: 역할 토큰, 그 토큰에 맞춘 Material 색, 글자 크기, 폰 시스템 막대.
 * 시스템 막대는 투명하게 두고 아이콘 밝기만 테마에 맞춘다(헤더가 그 아래까지 이어져 보인다).
 */
@Composable
fun GuiTheme(settings: GuiSettings, content: @Composable () -> Unit) {
    val tokens = tokensFor(settings.skin, isSystemInDarkTheme())
    val context = LocalContext.current

    LaunchedEffect(tokens.isDark, tokens.sunken) {
        (context as? ComponentActivity)?.let { activity ->
            val style = if (tokens.isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            @Suppress("DEPRECATION")
            (activity as Activity).window.navigationBarColor = tokens.bg.toArgb()
        }
    }

    val base = if (tokens.isDark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = tokens.accent,
        onPrimary = tokens.surface,
        primaryContainer = tokens.active,
        onPrimaryContainer = tokens.fg,
        secondary = tokens.muted,
        onSecondary = tokens.surface,
        secondaryContainer = tokens.active,
        onSecondaryContainer = tokens.fg,
        tertiary = tokens.accent,
        tertiaryContainer = tokens.active,
        onTertiaryContainer = tokens.fg,
        background = tokens.bg,
        onBackground = tokens.fg,
        surface = tokens.surface,
        onSurface = tokens.fg,
        surfaceVariant = tokens.sunken,
        onSurfaceVariant = tokens.muted,
        surfaceContainerLowest = tokens.surface,
        surfaceContainerLow = tokens.surface,
        surfaceContainer = tokens.surface,
        surfaceContainerHigh = tokens.surface,
        surfaceContainerHighest = tokens.sunken,
        outline = tokens.line,
        outlineVariant = tokens.line,
        error = tokens.alert,
        onError = tokens.surface,
        scrim = tokens.scrim
    )
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalTokens provides tokens,
        LocalGuiSettings provides settings,
        LocalDensity provides Density(density.density, density.fontScale * settings.fontSize.scale)
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

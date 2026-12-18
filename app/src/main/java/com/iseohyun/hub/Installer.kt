package com.iseohyun.hub

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.IntentCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** 설치 진행 상황. 화면이 이것을 본다 */
sealed interface InstallProgress {
    data class Downloading(val percent: Int) : InstallProgress
    data object Installing : InstallProgress
    data object Done : InstallProgress
    data class Failed(val message: String) : InstallProgress
}

object InstallEvents {
    private val _progress = MutableStateFlow<Map<String, InstallProgress>>(emptyMap())
    val progress = _progress.asStateFlow()

    fun set(packageName: String, p: InstallProgress?) {
        _progress.value = if (p == null) _progress.value - packageName else _progress.value + (packageName to p)
    }
}

class Installer(private val context: Context) {

    /** APK를 받아 SHA-256을 확인한 뒤 설치 세션을 연다 */
    suspend fun install(app: HubApp) {
        val pkg = app.packageName
        try {
            InstallEvents.set(pkg, InstallProgress.Downloading(0))
            val apk = download(app) { InstallEvents.set(pkg, InstallProgress.Downloading(it)) }
            InstallEvents.set(pkg, InstallProgress.Installing)
            withContext(Dispatchers.IO) { commit(app, apk) }
        } catch (e: Exception) {
            InstallEvents.set(pkg, InstallProgress.Failed(e.message ?: "설치하지 못했습니다"))
        }
    }

    private suspend fun download(app: HubApp, onProgress: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "apk").apply { mkdirs() }
        val file = File(dir, "${app.packageName}.apk")
        // GitHub Releases는 다른 https 주소로 넘겨 주므로 직접 따라간다
        var url = URL(app.apkUrl)
        var conn: HttpURLConnection
        var hops = 0
        while (true) {
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            val code = conn.responseCode
            if (code in 300..399 && hops < 5) {
                val next = URL(url, conn.getHeaderField("Location"))
                conn.disconnect()
                if (next.protocol != "https") error("안전하지 않은 주소로 넘어가려 해서 멈췄습니다")
                url = next
                hops++
                continue
            }
            if (code != 200) error("APK를 받지 못했습니다 (HTTP $code)")
            break
        }
        val total = conn.contentLengthLong
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            conn.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var read = 0L
                    var lastPercent = -1
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        read += n
                        if (total > 0) {
                            val p = (read * 100 / total).toInt()
                            if (p != lastPercent) { lastPercent = p; onProgress(p) }
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        if (hash != app.sha256) {
            file.delete()
            error("받은 파일이 목록의 지문(SHA-256)과 달라 설치하지 않았습니다")
        }
        file
    }

    private fun commit(app: HubApp, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // 허브가 설치한 앱의 업데이트는 확인 창 없이 (처음 설치는 안드로이드가 늘 묻는다)
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("base.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val intent = Intent(context, InstallResultReceiver::class.java)
                .putExtra(InstallResultReceiver.EXTRA_PACKAGE, app.packageName)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
            val pending = PendingIntent.getBroadcast(context, sessionId, intent, flags)
            session.commit(pending.intentSender)
        }
        apk.delete()
    }
}

/** 설치 세션의 결과. 사용자 확인이 필요하면 안드로이드 설치 창을 띄운다 */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let {
                    context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            PackageInstaller.STATUS_SUCCESS -> InstallEvents.set(pkg, InstallProgress.Done)
            else -> InstallEvents.set(pkg, InstallProgress.Failed(messageFor(status, intent)))
        }
    }

    private fun messageFor(status: Int, intent: Intent): String = when (status) {
        PackageInstaller.STATUS_FAILURE_ABORTED -> "설치를 취소했습니다"
        PackageInstaller.STATUS_FAILURE_CONFLICT ->
            "이미 깔린 앱과 서명이 달라 업데이트할 수 없습니다. 기존 앱을 지운 뒤 다시 설치하세요"
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "이 폰에서는 설치할 수 없는 앱입니다"
        PackageInstaller.STATUS_FAILURE_STORAGE -> "저장 공간이 부족합니다"
        PackageInstaller.STATUS_FAILURE_BLOCKED -> "설치가 막혔습니다 (기기 정책 또는 Play 프로텍트)"
        else -> intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "설치하지 못했습니다"
    }

    companion object {
        const val EXTRA_PACKAGE = "com.iseohyun.hub.PACKAGE"
    }
}

package com.bydmate.app.data.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/**
 * The app's own update from its GitHub release (owner, 2026-12-24: no more flash drive). Only on a press:
 * nothing is asked in the background, so nothing runs while the car is off. Android itself lets an APK over
 * the installed app only when it is signed with the same key.
 */
@Singleton
class UpdateRepository @Inject constructor(
    private val client: OkHttpClient,
    @ApplicationContext private val context: Context,
) {
    /** One APK at a time, in the folder FileProvider shares with the installer. */
    private val dir get() = File(context.cacheDir, "update")

    /** The published release; an APK left from the last update is deleted on the way. */
    suspend fun latest(): AppRelease = withContext(Dispatchers.IO) {
        dir.deleteRecursively()
        get("update.json").use { AppRelease.parse(it.body!!.string()) }
    }

    /** Downloads the APK of [release], saying each new percent; throws when the file is not the published one. */
    suspend fun download(release: AppRelease, onPercent: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val apk = File(dir, release.file)
        val sha = MessageDigest.getInstance("SHA-256")
        get(release.file).use { response ->
            val source = response.body!!.byteStream()
            apk.outputStream().use { out ->
                val buffer = ByteArray(BUFFER)
                var done = 0L
                while (true) {
                    ensureActive()
                    val n = source.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    sha.update(buffer, 0, n)
                    done += n
                    onPercent((done * 100 / release.size.coerceAtLeast(1)).toInt().coerceAtMost(100))
                }
            }
        }
        val got = sha.digest().joinToString("") { "%02x".format(it) }
        if (got != release.sha256) throw IOException("SHA-256")
        apk
    }

    /** Opens the car's own installer on [apk]; it asks the driver and replaces the app. */
    fun install(apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }

    private fun get(name: String): Response {
        val response = client.newCall(Request.Builder().url("$RELEASE/$name").build()).execute()
        if (!response.isSuccessful) response.use { throw IOException("HTTP ${it.code}") }
        return response
    }

    private companion object {
        /** The fixed link of the `lite` release: every build of the branch replaces it. */
        const val RELEASE = "https://github.com/gogadiak/BYDMate/releases/download/lite"
        const val BUFFER = 64 * 1024
    }
}

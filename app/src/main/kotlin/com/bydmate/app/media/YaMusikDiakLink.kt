package com.bydmate.app.media

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

/**
 * YaMusikDiak as the home's default player (owner, 2026-12-02). On start BYDMateLite connects a Media3
 * controller to YaMusikDiak's MusicService: no window opens, the service starts and its session turns
 * active, so the music card finds it among the system's sessions and «Play» resumes the last queue.
 *
 * Not a legacy MediaBrowser: YaMusikDiak gives untrusted apps transport controls only, with no library
 * root, and a browser without a root never connects (1.0.3 tried that). A Media3 controller only
 * needs the session, which it gets.
 */
object YaMusikDiakLink {
    const val PACKAGE = "io.github.gogadiak.yamusikdiak"
    private const val SERVICE = "com.korenskoy.yandexmusic.data.player.MusicService"
    private const val TAG = "YaMusikDiakLink"

    private var pending: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    /** Connects once per process and keeps the connection, so the session stays; safe to call on every start. */
    fun connect(context: Context) {
        val app = context.applicationContext
        Handler(Looper.getMainLooper()).post {
            if (pending != null || controller?.isConnected == true) return@post
            if (runCatching { app.packageManager.getPackageInfo(PACKAGE, 0) }.isFailure) return@post
            val future = runCatching {
                MediaController.Builder(app, SessionToken(app, ComponentName(PACKAGE, SERVICE))).buildAsync()
            }.onFailure { Log.w(TAG, "build failed", it) }.getOrNull() ?: return@post
            pending = future
            future.addListener({
                pending = null
                runCatching { future.get() }
                    .onSuccess {
                        controller = it
                        Log.i(TAG, "connected")
                    }
                    .onFailure { Log.w(TAG, "connection failed", it) }
            }, ContextCompat.getMainExecutor(app))
        }
    }
}

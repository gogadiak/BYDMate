package com.bydmate.app.media

import android.content.ComponentName
import android.content.Context
import android.media.browse.MediaBrowser
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * YaMusikDiak as the home's default player (owner, 2026-12-02). On start BYDMateLite binds to its
 * media service the way Android Auto does: no window opens, its session appears, and the music card
 * shows it with «Play» resuming the last queue. Nothing happens when the app is not installed.
 */
object YaMusikDiakLink {
    const val PACKAGE = "io.github.gogadiak.yamusikdiak"
    private const val SERVICE = "com.korenskoy.yandexmusic.data.player.MusicService"
    private const val TAG = "YaMusikDiakLink"

    private var browser: MediaBrowser? = null

    /** Binds once per process; safe to call on every start of the home. */
    fun connect(context: Context) {
        val app = context.applicationContext
        Handler(Looper.getMainLooper()).post {
            if (browser != null) return@post
            if (runCatching { app.packageManager.getPackageInfo(PACKAGE, 0) }.isFailure) return@post
            val b = MediaBrowser(app, ComponentName(PACKAGE, SERVICE), object : MediaBrowser.ConnectionCallback() {
                override fun onConnected() { Log.d(TAG, "connected") }
                override fun onConnectionFailed() {
                    Log.w(TAG, "connection failed")
                    browser = null
                }
                override fun onConnectionSuspended() { browser = null }
            }, null)
            browser = b
            runCatching { b.connect() }.onFailure {
                Log.w(TAG, "connect failed", it)
                browser = null
            }
        }
    }
}

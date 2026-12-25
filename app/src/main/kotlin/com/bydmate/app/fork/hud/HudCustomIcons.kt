package com.bydmate.app.fork.hud

import android.content.Context
import android.content.res.AssetManager
import android.util.Log

/** fork: our own HUD maneuver icons, shipped in assets/navi_fork/0x<hex>.png (38x41, same format as the
 *  author's assets/navi, which has the codes missing here). */
object HudCustomIcons {
    private const val TAG = "HudCustomIcons"
    private const val ASSET_DIR = "navi_fork"

    /** Where the icons come from; the AssetManager in the app, a counting fake in tests. */
    internal interface AssetSource {
        fun names(): List<String>
        fun read(name: String): ByteArray
    }

    private class Assets(private val am: AssetManager) : AssetSource {
        override fun names() = am.list(ASSET_DIR).orEmpty().toList()
        override fun read(name: String) = am.open("$ASSET_DIR/$name").use { it.readBytes() }
    }

    private val lock = Any()

    @Volatile private var source: AssetSource? = null
    @Volatile private var icons: Map<Int, ByteArray>? = null

    fun init(context: Context) {
        source = Assets(context.applicationContext.assets)
    }

    internal fun resetForTest(s: AssetSource?) {
        synchronized(lock) { source = s; icons = null }
    }

    /** Our icon for a Gaode maneuver code, or null. Loads navi_fork once, on the first call. */
    fun iconFor(code: Int): ByteArray? = if (code <= 0) null else (icons ?: load())[code]

    private fun load(): Map<Int, ByteArray> = synchronized(lock) {
        icons ?: runCatching {
            val src = source ?: return@runCatching emptyMap<Int, ByteArray>()
            src.names().mapNotNull { name ->
                val code = name.removePrefix("0x").removeSuffix(".png").toIntOrNull(16)
                    ?.takeIf { name.startsWith("0x") && name.endsWith(".png") } ?: return@mapNotNull null
                runCatching { code to src.read(name) }.getOrNull()
            }.toMap()
        }.onFailure { Log.e(TAG, "icon load failed: ${it.message}") }
            .getOrDefault(emptyMap()).also {
                icons = it
                runCatching { Log.i(TAG, "loaded ${it.size} fork maneuver icons") }
            }
    }
}

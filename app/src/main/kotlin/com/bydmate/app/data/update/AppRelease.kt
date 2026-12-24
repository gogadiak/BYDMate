package com.bydmate.app.data.update

import org.json.JSONObject

/** The published build, as `update.json` beside its APK names it (written by fork-release.yml). */
data class AppRelease(val version: String, val file: String, val sha256: String, val size: Long) {

    /** 2.1.10 is newer than 2.1.9; a missing part counts as 0. */
    fun newerThan(installed: String): Boolean {
        val a = parts(version)
        val b = parts(installed)
        val i = (0 until maxOf(a.size, b.size)).firstOrNull { a.getOrElse(it) { 0 } != b.getOrElse(it) { 0 } } ?: return false
        return a.getOrElse(i) { 0 } > b.getOrElse(i) { 0 }
    }

    private fun parts(v: String): List<Int> = v.split('.').map { it.toIntOrNull() ?: 0 }

    companion object {
        private val APK_NAME = Regex("""BYDFriend-v[\d.]+\.apk""")

        /** Throws on anything that is not our release: the file name becomes a path and a link. */
        fun parse(json: String): AppRelease {
            val o = JSONObject(json)
            val file = o.getString("file")
            require(APK_NAME.matches(file)) { "update.json: $file" }
            return AppRelease(o.getString("version"), file, o.getString("sha256"), o.getLong("size"))
        }
    }
}

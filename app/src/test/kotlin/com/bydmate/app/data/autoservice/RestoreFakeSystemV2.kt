package com.bydmate.app.data.autoservice

/** [RestoreFakeSystem] plus the members the ADB restore rework adds to [AdbRestoreSystem]. */
open class RestoreFakeSystemV2 : RestoreFakeSystem() {
    var adbEnabled = 0
    var inProcessResult = true
    /** BYD system properties as they read now; absent key reads as null. */
    val props = mutableMapOf<String, String>()
    var propWriteAccepted = true

    override fun enableAccessibilityServiceInProcess(): Boolean {
        calls += "a11y-inprocess"
        if (inProcessResult) a11yBound = true
        return inProcessResult
    }
    override fun readAdbEnabled(): Int {
        calls += "read adb_enabled"
        return adbEnabled
    }
    override fun writeAdbEnabled(value: Int): Boolean {
        calls += "adb_enabled=$value"
        adbEnabled = value
        return true
    }
    /** `adb_allowed_connection_time` in ms: Android's default 7 days until written. */
    var keyTimeoutMs = 604_800_000L
    var keyTimeoutWriteAccepted = true
    override fun readAdbAllowedConnectionTime(): Long = keyTimeoutMs
    override fun writeAdbAllowedConnectionTime(valueMs: Long): Boolean {
        calls += "key_timeout=$valueMs"
        if (keyTimeoutWriteAccepted) keyTimeoutMs = valueMs
        return keyTimeoutWriteAccepted
    }

    /** What the TLS port does with our key; null = it sends the tcpip request (the default). */
    var tcpipRefusal: TcpipAttempt? = null
    override suspend fun restartTcpip(port: Int): TcpipAttempt =
        tcpipRefusal?.also { calls += "tcpip-refused" } ?: super.restartTcpip(port)

    override fun readBydAdbProp(key: String): String? = props[key]
    override fun writeBydAdbProp(key: String, value: String): Boolean {
        calls += "prop $key=$value"
        if (propWriteAccepted) props[key] = value
        return propWriteAccepted
    }

    companion object {
        const val PROP_ENABLE = "persist.sys.adb.wiress.enable"
        const val PROP_CONNECT = "sys.connect.adb.wiress"
    }
}

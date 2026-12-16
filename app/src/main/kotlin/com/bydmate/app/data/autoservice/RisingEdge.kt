package com.bydmate.app.data.autoservice

/**
 * The moment a network becomes something (validated, linked) out of the many callbacks that only
 * repeat it: [rose] is true once per network per rise. One network at a time, as Wi-Fi is.
 */
class RisingEdge<T> {
    private var up: T? = null

    /** True when [key] has just come up; false while it stays up or is down. */
    fun rose(key: T, isUp: Boolean): Boolean {
        if (!isUp) {
            lost(key)
            return false
        }
        if (up == key) return false
        up = key
        return true
    }

    /** [key] is gone: its next rise counts again. */
    fun lost(key: T) {
        if (up == key) up = null
    }
}

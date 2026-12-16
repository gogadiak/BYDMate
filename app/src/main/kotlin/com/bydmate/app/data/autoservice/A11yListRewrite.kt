package com.bydmate.app.data.autoservice

import com.bydmate.app.helper.canonicalComponent

/**
 * How the in-process enable rewrites `enabled_accessibility_services`, a list other apps share:
 * [others] are kept as they are; [listed] says our component was already there, which needs the
 * remove-pause-readd that makes the framework rebind a listed service that is not running. Not
 * listed (a cold boot on DiLink 5 drops it) it is simply appended.
 */
internal data class A11yListRewrite(val others: List<String>, val listed: Boolean) {
    companion object {
        /**
         * The rewrite of [current] for [component]; null when nothing may be written.
         * `Settings.Secure.getString` gives null both for an unset list and for a failed read, so a
         * null list counts as empty only when no accessibility service is running ([anyActive]).
         */
        fun of(current: String?, anyActive: Boolean, component: String): A11yListRewrite? {
            val list = current ?: if (anyActive) return null else ""
            val target = canonicalComponent(component)
            val entries = list.split(':').filter { it.isNotEmpty() }
            val others = entries.filter { canonicalComponent(it) != target }
            return A11yListRewrite(others, listed = others.size < entries.size)
        }
    }
}

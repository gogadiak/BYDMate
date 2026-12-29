package com.bydmate.app.ui.home.graphite

import android.content.Context
import com.bydmate.app.navdata.NavPackages

/** Brings the first installed app of [packages] to the front; false if none is installed. */
private fun openFirst(context: Context, packages: Collection<String>): Boolean {
    val pm = context.packageManager
    val intent = packages.firstNotNullOfOrNull { pm.getLaunchIntentForPackage(it) } ?: return false
    return runCatching { context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}

/** The route card's tap: the Navigator that guides, else Yandex Maps. */
internal fun openNavigator(context: Context) {
    if (!openFirst(context, NavPackages.YANDEX_NAVI)) openFirst(context, NavPackages.YANDEX_MAPS)
}

/** The photo card's tap (owner): Yandex Maps, else the Navigator. */
internal fun openMaps(context: Context) {
    if (!openFirst(context, NavPackages.YANDEX_MAPS)) openFirst(context, NavPackages.YANDEX_NAVI)
}

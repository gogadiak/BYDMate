package com.bydmate.app.cluster

import com.bydmate.app.util.readSystemProperty

private const val PROP_PLATFORMIZED = "ro.build.ui_platformized"

/** True on "platformized" (UI7) firmware: `ro.build.ui_platformized` = 1. */
fun isPlatformizedFirmware(systemProperty: (String) -> String? = ::readSystemProperty): Boolean =
    systemProperty(PROP_PLATFORMIZED)?.trim() == "1"

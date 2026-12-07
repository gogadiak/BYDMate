package com.bydmate.app.helper.offreport

import android.os.Parcel
import android.util.Log

/**
 * Power-off wiper arm/disarm verb (TX_OFF_WIPER_ARM). Every reply starts with a status int; a
 * failure costs this call only.
 */
internal fun handleOffWiperTransact(data: Parcel, reply: Parcel?): Boolean {
    runCatching {
        val armed = data.readInt() != 0
        val gearDev = data.readInt()
        val gearFid = data.readInt()
        val speedDev = data.readInt()
        val speedFid = data.readInt()
        if (armed) OffWiper.arm(gearDev, gearFid, speedDev, speedFid) else OffWiper.disarm()
        reply?.writeInt(0)
    }.onFailure { e ->
        Log.w("OffWiper", "offwiper: tx failed: ${e.javaClass.simpleName}")
        reply?.setDataSize(0)
        reply?.writeInt(-1)
    }
    return true
}

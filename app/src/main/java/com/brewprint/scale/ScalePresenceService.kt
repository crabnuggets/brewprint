package com.brewprint.scale

import android.companion.AssociationInfo
import android.companion.CompanionDeviceService
import androidx.annotation.RequiresApi

/**
 * Android's reports of a paired scale coming on or going, while a scale widget is placed: Android does the watching,
 * and starts Brewprint only to deliver these. The app targets Android 15, so Android 16 still calls these, not
 * onDevicePresenceEvent.
 */
@RequiresApi(31)
class ScalePresenceService : CompanionDeviceService() {
    override fun onDeviceAppeared(associationInfo: AssociationInfo) {
        associationInfo.deviceMacAddress?.toString()?.let { WidgetScale.appeared(this, it) }
    }

    override fun onDeviceDisappeared(associationInfo: AssociationInfo) {
        associationInfo.deviceMacAddress?.toString()?.let(WidgetScale::gone)
    }

    // Android 12 calls these with the address instead.
    @Deprecated("Called before Android 13")
    override fun onDeviceAppeared(address: String) = WidgetScale.appeared(this, address)

    @Deprecated("Called before Android 13")
    override fun onDeviceDisappeared(address: String) = WidgetScale.gone(address)
}

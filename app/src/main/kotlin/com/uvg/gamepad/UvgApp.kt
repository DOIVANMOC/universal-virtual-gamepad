package com.uvg.gamepad

import android.app.Application
import com.uvg.gamepad.bridge.ShizukuBridge
import com.uvg.gamepad.data.AppStore
import com.uvg.gamepad.overlay.Haptics

class UvgApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppStore.init(this)
        ShizukuBridge.init(this)
        Haptics.init(this)
    }
}

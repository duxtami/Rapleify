package com.duxtami.rapleify

import android.app.Application
import android.content.Context
import android.os.Build
import com.duxtami.rapleify.data.PreferencesRepository
import com.duxtami.rapleify.shizuku.ShizukuManager
import org.lsposed.hiddenapibypass.HiddenApiBypass

class RapleifyApplication : Application() {

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var shizukuManager: ShizukuManager
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Required so reflection against @SystemApi CarrierConfigManager.overrideConfig()
        // and ICarrierConfigLoader works reliably across Android 9–17.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                HiddenApiBypass.addHiddenApiExemptions("L")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        shizukuManager = ShizukuManager(this)
    }
}

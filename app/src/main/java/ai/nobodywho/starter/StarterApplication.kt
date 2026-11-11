package ai.nobodywho.starter

import ai.nobodywho.starter.ai.AiService
import android.app.Application

class StarterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AiService.init(this)
    }
}

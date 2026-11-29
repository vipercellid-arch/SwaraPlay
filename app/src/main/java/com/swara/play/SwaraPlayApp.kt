package com.swara.play

import android.app.Application
import com.swara.play.data.network.LocalStreamProxyServer

class SwaraPlayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Pre-warm embedded OkHttp+DoH localhost stream proxy on a background IO thread
        LocalStreamProxyServer.startAsync()
    }
}

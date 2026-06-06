package com.example.framespace

import android.app.Application
import com.example.framespace.image.CoilImageLoader
import com.example.framespace.network.TokenManager
import com.example.framespace.notification.DmNotifier
import com.example.framespace.notification.SocialNotificationListener

class FrameSpaceApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TokenManager.init(this)
        CoilImageLoader.init(this)
        DmNotifier.init(this)
        SocialNotificationListener.start(this)
    }
}

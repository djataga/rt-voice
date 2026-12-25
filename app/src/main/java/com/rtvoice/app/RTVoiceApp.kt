package com.rtvvoice.app

import android.app.Application
import coil.ImageLoaderFactory
import com.rtvvoice.app.data.Edition
import com.rtvvoice.app.data.Prefs
import com.rtvvoice.app.web.WebEngine
import okhttp3.OkHttpClient

class RTVoiceApp : Application(), ImageLoaderFactory {

    lateinit var prefs: Prefs
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        WebEngine.init(this)
    }

    /** Edition selected the last time the app was used. */
    fun currentEdition(): Edition = prefs.edition

    /**
     * Coil's default loader builds its own OkHttp client (system DNS); rebuild
     * it on [WebEngine.okDns] so article thumbnails follow the DNS setting too.
     */
    override fun newImageLoader(): coil.ImageLoader =
        coil.ImageLoader.Builder(this)
            .okHttpClient { OkHttpClient.Builder().dns(WebEngine.okDns).build() }
            .build()

}

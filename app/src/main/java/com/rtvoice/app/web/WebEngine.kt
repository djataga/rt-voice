package com.rtvvoice.app.web

import android.content.Context
import androidx.annotation.UiThread
import com.rtvvoice.app.RTVoiceApp
import com.rtvvoice.app.data.DnsConfig
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import java.io.File
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * Process-wide web engine. GeckoView allows exactly one [GeckoRuntime] per
 * process, so this object owns it and applies the DNS-over-HTTPS resolver
 * picked in the settings screen (the Trusted Recursive Resolver settings).
 *
 * The same selection is exposed as an OkHttp [Dns] so the Retrofit traffic
 * (article HTML, RSS feeds) follows the identical setting. Like Gecko's
 * TRR_MODE_FIRST it falls back to the system resolver when the DoH endpoint
 * is unreachable — unless the user turned on strict "DoH only" mode.
 */
object WebEngine {

    private lateinit var appContext: Context

    /** Called once from RTVoiceApp.onCreate with the application context. */
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val prefs get() = (appContext as RTVoiceApp).prefs

    /** The DoH-aware resolver shared by every OkHttp client in the app. */
    val okDns: Dns = FallbackDohDns()

    @Volatile
    private var currentRuntime: GeckoRuntime? = null

    /**
     * Creates (once) and returns the runtime, with the DoH resolver wired from
     * prefs. Must be called on the UI thread — a GeckoView requirement.
     */
    @UiThread
    fun runtime(context: Context): GeckoRuntime {
        currentRuntime?.let { return it }
        val app = context.applicationContext
        val builder = GeckoRuntimeSettings.Builder()
            // Raw Gecko prefs go through the config file, read once when the
            // runtime starts (media autoplay allowed, matching the old
            // WebView's mediaPlaybackRequiresUserGesture = false).
            .configFilePath(runtimeConfig(app).absolutePath)

        when (val config = DnsConfig.fromPrefs(prefs)) {
            is DnsConfig.Doh -> builder
                .trustedRecursiveResolverUri(config.url)
                .trustedRecursiveResolverMode(trrMode())
            else -> Unit // TRR is off by default; the phone's resolver stays in place.
        }
        return GeckoRuntime.create(app, builder.build()).also { currentRuntime = it }
    }

    /** Applies a settings-screen change to the already-running runtime. */
    @UiThread
    fun applyDns() {
        val rt = currentRuntime ?: return // not created yet — runtime() picks the change up
        when (val config = DnsConfig.fromPrefs(prefs)) {
            is DnsConfig.Doh -> {
                rt.settings.setTrustedRecursiveResolverUri(config.url)
                rt.settings.setTrustedRecursiveResolverMode(trrMode())
            }
            else -> rt.settings.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_OFF)
        }
    }

    /** Strict mode = DoH only, no system fallback; otherwise DoH first. */
    private fun trrMode(): Int =
        if (prefs.dnsStrict) GeckoRuntimeSettings.TRR_MODE_ONLY
        else GeckoRuntimeSettings.TRR_MODE_FIRST

    /** Raw Gecko prefs for the runtime, rewritten at each launch. */
    private fun runtimeConfig(app: Context): File {
        val file = File(app.cacheDir, "geckoview-config.yaml")
        file.writeText("prefs:\n  media.autoplay.default: 0\n")
        return file
    }

    /**
     * OkHttp resolver mirroring the GeckoView setting: resolve through the
     * selected DoH endpoint, falling back to the system resolver on failure
     * (strict mode intentionally has no fallback). The built-in presets use
     * IP-based URLs, so no plain-DNS bootstrap lookup is needed; a custom
     * endpoint whose host is a domain bootstraps through the system resolver.
     */
    private class FallbackDohDns : Dns {

        @Volatile
        private var cached: Pair<String, DnsOverHttps>? = null

        override fun lookup(hostname: String): List<InetAddress> {
            val config = DnsConfig.fromPrefs(prefs)
            if (config !is DnsConfig.Doh) return Dns.SYSTEM.lookup(hostname)
            return try {
                resolver(config.url).lookup(hostname)
            } catch (e: Exception) {
                if (prefs.dnsStrict) throw e
                Dns.SYSTEM.lookup(hostname)
            }
        }

        @Synchronized
        private fun resolver(url: String): DnsOverHttps {
            cached?.takeIf { it.first == url }?.let { return it.second }
            return DnsOverHttps.Builder()
                .client(OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).build())
                .url(url.toHttpUrl())
                .build()
                .also { cached = url to it }
        }
    }
}

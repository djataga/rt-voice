package com.rtvvoice.app.data

import android.content.Context
import android.content.SharedPreferences

/** Small persisted state: selected edition, reader speech rate and the DoH server. */
class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.getSharedPreferences("rt_voice_prefs", Context.MODE_PRIVATE)

    var edition: Edition
        get() = Edition.byCode(sp.getString(KEY_EDITION, Edition.ENGLISH.code)!!)
        set(value) = sp.edit().putString(KEY_EDITION, value.code).apply()

    var speechRate: Float
        get() = sp.getFloat(KEY_SPEECH_RATE, 1.0f)
        set(value) = sp.edit().putFloat(KEY_SPEECH_RATE, value).apply()

    /** DNS selection: [DnsConfig.PRESET_SYSTEM], [DnsConfig.PRESET_CUSTOM], or a DoH URL. */
    var dnsPreset: String
        get() = migrateLegacyPreset(sp.getString(KEY_DNS_PRESET, DnsConfig.PRESET_SYSTEM)!!)
        set(value) = sp.edit().putString(KEY_DNS_PRESET, value).apply()

    var dnsCustomUrl: String
        get() = sp.getString(KEY_DNS_CUSTOM_URL, "").orEmpty()
        set(value) = sp.edit().putString(KEY_DNS_CUSTOM_URL, value).apply()

    /** Strict DoH = never fall back to the phone's DNS. */
    var dnsStrict: Boolean
        get() = sp.getBoolean(KEY_DNS_STRICT, false)
        set(value) = sp.edit().putBoolean(KEY_DNS_STRICT, value).apply()

    /** Maps installs that predate the IP-based preset URLs to their new equivalents. */
    private fun migrateLegacyPreset(stored: String): String = when (stored) {
        // The presets moved to IP-based DoH URLs (no plain-DNS bootstrap needed);
        // map installs that still store the old domain endpoints.
        "https://cloudflare-dns.com/dns-query" -> DnsConfig.CLOUDFLARE.url
        "https://dns.google/dns-query" -> DnsConfig.GOOGLE.url
        "https://dns.quad9.net/dns-query" -> DnsConfig.QUAD9.url
        else -> stored
    }

    private companion object {
        const val KEY_EDITION = "edition"
        const val KEY_SPEECH_RATE = "speech_rate"
        const val KEY_DNS_PRESET = "dns_preset"
        const val KEY_DNS_CUSTOM_URL = "dns_custom_url"
        const val KEY_DNS_STRICT = "dns_strict"
    }
}

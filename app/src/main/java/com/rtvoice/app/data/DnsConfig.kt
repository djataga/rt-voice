package com.rtvvoice.app.data

/**
 * The DNS resolver the whole app should use, picked in the DNS settings screen.
 * A [Doh] endpoint speaks DNS-over-HTTPS and is honoured by GeckoView (through
 * its Trusted Recursive Resolver settings) and by OkHttp alike; [System] keeps
 * the phone's default resolver.
 */
sealed class DnsConfig {
    data object System : DnsConfig()
    data class Doh(val url: String) : DnsConfig()

    companion object {
        const val PRESET_SYSTEM = "system"
        const val PRESET_CUSTOM = "custom"

        // IP-based endpoints on purpose: the DoH server hostname itself then
        // needs no plain-DNS lookup (their TLS certs include the IPs), so the
        // resolver keeps working even when the phone's default DNS is unusable.
        val CLOUDFLARE = Doh("https://1.1.1.1/dns-query")
        val GOOGLE = Doh("https://8.8.8.8/dns-query")
        val QUAD9 = Doh("https://9.9.9.9/dns-query")

        /** Rebuilds the persisted selection; a malformed custom URL falls back to system. */
        fun fromPrefs(prefs: Prefs): DnsConfig {
            val stored = prefs.dnsPreset
            if (stored == PRESET_SYSTEM) return System
            val url = if (stored == PRESET_CUSTOM) prefs.dnsCustomUrl else stored
            return if (url.startsWith("https://")) Doh(url) else System
        }
    }
}

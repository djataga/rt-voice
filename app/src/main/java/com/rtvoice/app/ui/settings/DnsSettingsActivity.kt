package com.rtvvoice.app.ui.settings

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.rtvvoice.app.R
import com.rtvvoice.app.RTVoiceApp
import com.rtvvoice.app.data.DnsConfig
import com.rtvvoice.app.data.Prefs
import com.rtvvoice.app.databinding.ActivityDnsBinding
import com.rtvvoice.app.web.WebEngine

/**
 * DNS-over-HTTPS picker. The selection is shared by the GeckoView engine and
 * by OkHttp, so every request the app makes resolves through the chosen
 * endpoint instead of the phone's default DNS. Changes apply immediately to
 * the running engine via [WebEngine.applyDns].
 */
class DnsSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDnsBinding
    private val prefs: Prefs by lazy { (application as RTVoiceApp).prefs }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDnsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.dns_title)
        }

        binding.radioGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radioSystem -> select(DnsConfig.PRESET_SYSTEM)
                R.id.radioCloudflare -> select(DnsConfig.CLOUDFLARE.url)
                R.id.radioGoogle -> select(DnsConfig.GOOGLE.url)
                R.id.radioQuad9 -> select(DnsConfig.QUAD9.url)
                // Custom is only applied once the URL is confirmed below.
                R.id.radioCustom -> Unit
            }
            binding.applyCustom.visibility =
                if (checkedId == R.id.radioCustom) View.VISIBLE else View.GONE
        }

        binding.applyCustom.setOnClickListener {
            val url = binding.customUrl.text.toString().trim().removeSuffix("/")
            if (url.startsWith("https://") && url.length > "https://".length) {
                prefs.dnsCustomUrl = url
                select(DnsConfig.PRESET_CUSTOM)
                Toast.makeText(this, R.string.dns_applied, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.dns_invalid_url, Toast.LENGTH_SHORT).show()
            }
        }

        binding.strictSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.dnsStrict = checked
            binding.strictHelper.setText(
                if (checked) R.string.dns_strict_on else R.string.dns_strict_off
            )
            WebEngine.applyDns()
        }

        reflectPrefs()
    }

    private fun reflectPrefs() {
        when (val stored = prefs.dnsPreset) {
            DnsConfig.PRESET_SYSTEM -> binding.radioGroup.check(R.id.radioSystem)
            DnsConfig.PRESET_CUSTOM -> binding.radioGroup.check(R.id.radioCustom)
            DnsConfig.CLOUDFLARE.url -> binding.radioGroup.check(R.id.radioCloudflare)
            DnsConfig.GOOGLE.url -> binding.radioGroup.check(R.id.radioGoogle)
            DnsConfig.QUAD9.url -> binding.radioGroup.check(R.id.radioQuad9)
            // A URL saved directly under dns_preset behaves like the custom preset.
            else -> binding.radioGroup.check(R.id.radioCustom)
        }
        binding.applyCustom.visibility =
            if (prefs.dnsPreset == DnsConfig.PRESET_CUSTOM) View.VISIBLE else View.GONE
        binding.customUrl.setText(prefs.dnsCustomUrl)
        binding.strictSwitch.isChecked = prefs.dnsStrict
        binding.strictHelper.setText(
            if (prefs.dnsStrict) R.string.dns_strict_on else R.string.dns_strict_off
        )
    }

    private fun select(presetValue: String) {
        prefs.dnsPreset = presetValue
        WebEngine.applyDns()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> {
            finish()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }
}

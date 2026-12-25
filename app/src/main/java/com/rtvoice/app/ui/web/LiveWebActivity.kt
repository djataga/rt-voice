package com.rtvvoice.app.ui.web

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rtvvoice.app.databinding.ActivityWebBinding
import com.rtvvoice.app.web.WebEngine
import org.mozilla.geckoview.GeckoSession

/**
 * In-app browser for the live site players (Rumble / Odysee / VK embeds),
 * which cannot be played by the app's media player directly.
 *
 * Implements the HTML5 Fullscreen API (ContentDelegate.onFullScreen) so the
 * site players' fullscreen buttons work — while the page is fullscreen the
 * toolbar, system bars and orientation follow it, mirroring what the old
 * WebView did with a WebChromeClient custom view. Gecko keeps the page inside
 * its own view; there is no separate video view to reparent.
 */
class LiveWebActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebBinding
    private var session: GeckoSession? = null

    /** Mirrors NavigationDelegate.onCanGoBack — GeckoView has no synchronous probe. */
    private var canGoBack = false
    private var inHtmlFullscreen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = intent.getStringExtra(EXTRA_TITLE) ?: intent.getStringExtra(EXTRA_URL)
        }

        val session = GeckoSession()
        this.session = session

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                if (fullScreen) enterHtmlFullscreen() else exitHtmlFullscreen()
            }
        }
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                this@LiveWebActivity.canGoBack = canGoBack
            }
        }

        session.open(WebEngine.runtime(this))
        binding.webView.setSession(session)
        intent.getStringExtra(EXTRA_URL)?.let(session::loadUri)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    inHtmlFullscreen -> exitHtmlFullscreen()
                    canGoBack -> session.goBack()
                    else -> finish()
                }
            }
        })
    }

    private fun enterHtmlFullscreen() {
        inHtmlFullscreen = true
        binding.appBar.visibility = View.GONE
        setImmersiveMode(true)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    /** Leaves the site's HTML5 fullscreen (back key or the site exiting it). */
    private fun exitHtmlFullscreen() {
        if (!inHtmlFullscreen) return
        inHtmlFullscreen = false
        session?.exitFullScreen()
        binding.appBar.visibility = View.VISIBLE
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        setImmersiveMode(false)
    }

    private fun setImmersiveMode(hide: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (hide) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> {
            finish()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    override fun onDestroy() {
        session?.close()
        binding.webView.releaseSession()
        session = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_URL = "url"
        private const val EXTRA_TITLE = "title"

        fun start(context: Context, url: String, title: String) {
            context.startActivity(
                Intent(context, LiveWebActivity::class.java)
                    .putExtra(EXTRA_URL, url)
                    .putExtra(EXTRA_TITLE, title)
            )
        }
    }
}

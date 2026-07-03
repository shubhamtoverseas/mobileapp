package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityWebViewBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class WebViewActivity : BaseActivity() {

    private lateinit var binding: ActivityWebViewBinding
    private var slug: String? = null
    private var internetAlertDialog: AlertDialog? = null

    companion object {
        private const val ALLOWED_HOST = "maidmatch.ai"

        /**
         * Typed entry point for this screen. Owns the extras contract (the slug key) so callers
         * never touch [Constants.INTENT_KEY_DATA] directly. Context-based so it works from both
         * Activities and Fragments. [slug] is one of the WebView content constants
         * (e.g. [Constants.TERMS_CONDITIONS], [Constants.PRIVACY_POLICY], [Constants.ABOUT_US]).
         */
        fun intent(context: Context, slug: String): Intent =
            Intent(context, WebViewActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA, slug)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_web_view)

        statusBarColor(R.color.white)
        setupToolBar()
        setupInternetDialog()

        slug = intent.getStringExtra(Constants.INTENT_KEY_DATA)
        slug?.let {
            setToolbarTitle(it)
            initWebView()
            loadContent(it)
        }
        // Handle back navigation cleanly
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val webView = binding.webView
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

    }

    private fun setupToolBar() = with(binding.toolBar) {
        ivBack.visibility = View.VISIBLE
        ivBack.setOnClickListener { finish() }
        tvTitle.text = getString(R.string._privacy_policy)
    }

    private fun setToolbarTitle(slug: String) {
        val titleRes = when (slug) {
            Constants.PRIVACY_POLICY -> R.string._privacy_policy
            Constants.TERMS_CONDITIONS -> R.string.terms_and_conditions
            Constants.ABOUT_US -> R.string.app_name
            Constants.OUR_SERVICES -> R.string.our_services
            Constants.FRQ_ASK_QUE -> 0
            else -> R.string.app_name
        }
        if (titleRes != 0) binding.toolBar.tvTitle.setText(titleRes)
    }

    override fun onResume() {
        super.onResume()
        if (Utils.isNetworkAvailableWithoutMessage(this)) dismissInternetDialog()
        else showInternetDialog()
    }

    @SuppressLint("SetJavaScriptEnabled")
    // WebView file-access settings are deprecated on newer APIs but set to false here intentionally
    // (AN-10 hardening) for older devices where they still apply.
    @Suppress("DEPRECATION")
    private fun initWebView() = with(binding.webView) {
        webChromeClient = WebChromeClient()
        webViewClient = object : WebViewClient() {

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                enableLoadingBar(true)
            }

            override fun onPageFinished(view: WebView, url: String) {
                enableLoadingBar(false)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                enableLoadingBar(false)
            }

            // Only navigate within the trusted host inside this WebView; hand real web links to the
            // system browser and drop anything else (e.g. javascript:, file:, intent:).
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url
                if (isAllowedUrl(uri)) return false
                if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                }
                return true
            }
        }

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            // Block local file/content access — these screens only load remote https pages, so the
            // WebView never needs to read file:// or content:// URIs.
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            layoutAlgorithm = WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING
        }
    }

    /** Restricts in-WebView navigation to https pages on the trusted MaidMatch host. */
    private fun isAllowedUrl(uri: Uri): Boolean {
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host ?: return false
        return host.equals(ALLOWED_HOST, ignoreCase = true) ||
                host.endsWith(".$ALLOWED_HOST", ignoreCase = true)
    }

    private fun setupInternetDialog() {
        internetAlertDialog = AlertDialog.Builder(this, R.style.dialog_theme)
            .setCancelable(true)
            .setView(R.layout.dialog_no_internet)
            .create().apply {
                window?.apply {
                    setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
                    setDimAmount(0F)
                }
            }
    }

    private fun showInternetDialog() {
        internetAlertDialog?.let { dialog ->
            if (!dialog.isShowing) {
                dialog.show()
                dialog.findViewById<TextView>(R.id.btnRetry)?.setOnClickListener {
                    if (Utils.isNetworkAvailableWithoutMessage(this@WebViewActivity)) {
                        dismissInternetDialog()
                        slug?.let { loadContent(it) }
                    }
                }
            }
        }
    }

    private fun dismissInternetDialog() {
        internetAlertDialog?.takeIf { it.isShowing }?.dismiss()
    }

    private fun loadContent(slug: String) {
        val url = when (slug) {
            Constants.PRIVACY_POLICY -> "https://maidmatch.ai/privacy-policy"
            Constants.TERMS_CONDITIONS -> "https://maidmatch.ai/term-and-condition"
            Constants.ABOUT_US -> "https://maidmatch.ai/privacy-policy"
            else -> null
        }
        url?.let { binding.webView.loadUrl(it) }
    }
}

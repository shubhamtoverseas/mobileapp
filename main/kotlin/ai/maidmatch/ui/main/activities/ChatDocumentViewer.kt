package ai.maidmatch.ui.main.activities

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.ChatsAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.binding.DataBindingAdapter
import ai.maidmatch.databinding.ActivityChatBinding
import ai.maidmatch.enums.MessageStatus
import ai.maidmatch.interfaces.OnItemClickListenerByPos
import ai.maidmatch.interfaces.OnItemLongClickListener
import ai.maidmatch.models.ChatItem
import ai.maidmatch.models.ConversationListResponse
import ai.maidmatch.models.LastEvaluatedKey
import ai.maidmatch.models.MessageListModel
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.ChatHardBlockFilter
import ai.maidmatch.`object`.ChatVisibilityManager
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.CHAT_ACTION
import ai.maidmatch.`object`.Constants.CHAT_BODY_CONTENT
import ai.maidmatch.`object`.Constants.CHAT_CONVERSATION_ID
import ai.maidmatch.`object`.Constants.CHAT_DELETE_MESSAGE_EVENT
import ai.maidmatch.`object`.Constants.CHAT_JOIN_ROOM_EVENT
import ai.maidmatch.`object`.Constants.CHAT_MEDIA_LINK
import ai.maidmatch.`object`.Constants.CHAT_MEDIA_TYPE
import ai.maidmatch.`object`.Constants.CHAT_MESSAGE_ID
import ai.maidmatch.`object`.Constants.CHAT_PLATFORM
import ai.maidmatch.`object`.Constants.CHAT_READ_ALL_MESSAGES_EVENT
import ai.maidmatch.`object`.Constants.CHAT_RECEIVE_MESSAGE
import ai.maidmatch.`object`.Constants.CHAT_SEND_MESSAGE_EVENT
import ai.maidmatch.`object`.Constants.CHAT_TOKEN
import ai.maidmatch.`object`.Constants.CHAT_TYPE
import ai.maidmatch.`object`.Constants.MEDIA_TYPE_FILE
import ai.maidmatch.`object`.Constants.MEDIA_TYPE_IMAGE
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.SentMessageCache
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.activities.CustomerFeedbackRateMeActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.FileUtils
import ai.maidmatch.utils.DocumentClickHandler
import ai.maidmatch.utils.StickyHeaderDecoration
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnNextLayout
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.drjacky.imagepicker.ImagePicker
import com.github.drjacky.imagepicker.constant.ImageProvider
import io.socket.client.Socket
import io.socket.emitter.Emitter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Document / file viewer + download cluster extracted from [ChatActivity] (AN-27 god-class
 * reduction): cache-then-system-viewer with in-app WebView fallback (Google/Office viewers),
 * share, browser, and MIME helpers. Verbatim relocation as internal extension functions.
 */
    /**
     * Opens a document from the given URL.
     * Strategy: Download to cache → open with system viewer via FileProvider.
     * Falls back to in-app WebView with multiple viewer services if no system app is available.
     */
internal fun ChatActivity.openFileInWebView(fileUrl: String) {
        currentDocumentUrl = fileUrl
        enableLoadingBar(true)
        Utils.hideKeyboard(this)

        lifecycleScope.launch {
            val cachedFile = downloadFileToCache(fileUrl)
            if (cachedFile != null) {
                val opened = openWithSystemViewer(cachedFile)
                if (opened) {
                    enableLoadingBar(false)
                    return@launch
                }
            }
            // Fallback: show in-app WebView with online viewer services
            withContext(Dispatchers.Main) {
                showInAppDocumentViewer(fileUrl)
            }
        }
    }

    /**
     * Downloads a file from the URL to the app's cache directory.
     * Returns the local File on success, or null on failure.
     */
internal suspend fun ChatActivity.downloadFileToCache(url: String): File? = withContext(Dispatchers.IO) {
        try {
            val fileName = extractFileName(url)
            val cacheDir = File(cacheDir, "chat_documents").apply { mkdirs() }
            val outputFile = File(cacheDir, fileName)

            // Use cached version if it already exists and is not empty
            if (outputFile.exists() && outputFile.length() > 0) return@withContext outputFile

            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .followRedirects(true)
                .build()

            val request = okhttp3.Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                Log.e(TAG, "Download failed: HTTP ${response.code}")
                response.close()
                return@withContext null
            }

            val body = response.body
            body.byteStream().use { input ->
                outputFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (outputFile.length() == 0L) {
                outputFile.delete()
                return@withContext null
            }

            outputFile
        } catch (e: Exception) {
            Log.e(TAG, "File download error", e)
            null
        }
    }

    /**
     * Attempts to open the file using an installed system viewer via FileProvider.
     * Returns true if a suitable app was found and the intent was launched.
     */
internal fun ChatActivity.openWithSystemViewer(file: File): Boolean {
        return try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this,
                "${packageName}.provider",
                file
            )
            val mimeType = getMimeTypeForFile(file.name)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            // Check if any app can handle this intent
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
                true
            } else {
                // Try with a chooser as a second attempt
                val chooser = Intent.createChooser(intent, getString(R.string.open_with))
                if (chooser.resolveActivity(packageManager) != null) {
                    startActivity(chooser)
                    true
                } else {
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "System viewer error", e)
            false
        }
    }

    /**
     * Shows the document in an in-app WebView using online viewer services.
     * Tries multiple viewer providers with error detection and retry.
     */
internal fun ChatActivity.showInAppDocumentViewer(fileUrl: String) {
        mBinding.apply {
            scrollToBottomBtn.visibility = View.GONE
            recyclerView.visibility = View.GONE
            viewTop.visibility = View.GONE
            sendMessageArea.visibility = View.GONE
            pdfWebView.visibility = View.VISIBLE
            pdfWebView.removeAllViews()
        }

        val extension = fileUrl.substringBefore('?').substringAfterLast('.', "").lowercase()
        val viewerUrls = buildViewerUrls(fileUrl, extension)

        if (viewerUrls.isEmpty()) {
            enableLoadingBar(false)
            openInBrowser(fileUrl)
            return
        }

        loadWithFallbackViewers(viewerUrls, 0)
    }

    /**
     * Builds a list of online viewer URLs to try, ordered by reliability.
     */
internal fun ChatActivity.buildViewerUrls(fileUrl: String, extension: String): List<String> {
        // Strip query parameters for viewer services that don't handle signed URLs well
        val encodedUrl = Uri.encode(fileUrl, ":/?=&")

        return when (extension) {
            "pdf" -> listOf(
                // Mozilla PDF.js via a public CDN (handles most PDFs reliably)
                "https://mozilla.github.io/pdf.js/web/viewer.html?file=$encodedUrl",
                // Google Docs viewer (more lenient than Drive viewer)
                "https://docs.google.com/gview?embedded=true&url=$encodedUrl",
                // Direct load (Android WebView can render some PDFs natively)
                fileUrl
            )
            "doc", "docx", "xls", "xlsx", "ppt", "pptx" -> listOf(
                "https://view.officeapps.live.com/op/embed.aspx?src=$encodedUrl",
                "https://docs.google.com/gview?embedded=true&url=$encodedUrl"
            )
            else -> listOf(
                "https://docs.google.com/gview?embedded=true&url=$encodedUrl"
            )
        }
    }

    /**
     * Attempts to load the document using viewer URLs in sequence.
     * If one viewer fails (error or timeout), it tries the next.
     */
// WebView file-access settings are deprecated on newer APIs but set to false here intentionally
// (AN-10 hardening) for older devices where they still apply.
@Suppress("DEPRECATION")
internal fun ChatActivity.loadWithFallbackViewers(viewerUrls: List<String>, index: Int) {
        if (index >= viewerUrls.size) {
            enableLoadingBar(false)
            showDocumentLoadError()
            return
        }

        val url = viewerUrls[index]
        var hasFinished = false
        var errorOccurred = false

        val webView = WebView(this).apply {
            settings.apply {
                @SuppressLint("SetJavaScriptEnabled")
                javaScriptEnabled = true
                domStorageEnabled = true
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                setSupportZoom(true)
                // AN-10: this viewer only loads remote https Google/Office viewer URLs (never file://),
                // so deny local file/content access to remove the file-exfil surface, and don't allow
                // mixed (http) content on the https viewer pages.
                allowFileAccess = false
                allowContentAccess = false
                allowFileAccessFromFileURLs = false
                allowUniversalAccessFromFileURLs = false
                mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                    if (hasFinished) return
                    hasFinished = true
                    if (!errorOccurred) {
                        enableLoadingBar(false)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: android.webkit.WebResourceRequest?,
                    error: android.webkit.WebResourceError?
                ) {
                    // Only handle main frame errors
                    if (request?.isForMainFrame == true) {
                        errorOccurred = true
                        Log.w(TAG, "WebView error on viewer $index: ${error?.description}")
                        view?.stopLoading()
                        tryNextViewer(viewerUrls, index)
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: android.webkit.WebResourceRequest?,
                    errorResponse: android.webkit.WebResourceResponse?
                ) {
                    if (request?.isForMainFrame == true) {
                        val statusCode = errorResponse?.statusCode ?: 0
                        if (statusCode in 400..599) {
                            errorOccurred = true
                            Log.w(TAG, "HTTP error $statusCode on viewer $index")
                            view?.stopLoading()
                            tryNextViewer(viewerUrls, index)
                        }
                    }
                }
            }
        }

        mBinding.pdfWebView.removeAllViews()
        mBinding.pdfWebView.addView(webView)
        webView.loadUrl(url)

        // Timeout: if page hasn't loaded successfully after 15 seconds, try next viewer
        mBinding.pdfWebView.postDelayed({
            if (!hasFinished && !errorOccurred) {
                Log.w(TAG, "Viewer $index timed out, trying next")
                webView.stopLoading()
                tryNextViewer(viewerUrls, index)
            }
        }, 15_000L)
    }

internal fun ChatActivity.tryNextViewer(viewerUrls: List<String>, currentIndex: Int) {
        runOnUiThread {
            if (currentIndex + 1 < viewerUrls.size) {
                loadWithFallbackViewers(viewerUrls, currentIndex + 1)
            } else {
                enableLoadingBar(false)
                showDocumentLoadError()
            }
        }
    }

    /**
     * Shows an error state with options to retry or open in browser.
     */
internal fun ChatActivity.showDocumentLoadError() {
        mBinding.pdfWebView.removeAllViews()
        val errorHtml = """
            <html><body style="display:flex;flex-direction:column;align-items:center;justify-content:center;height:100%;font-family:sans-serif;background:#f5f5f5;">
                <p style="font-size:18px;color:#555;">Unable to load document</p>
                <p style="font-size:14px;color:#888;">The file may be temporarily unavailable or unsupported.</p>
                <div style="margin-top:24px;">
                    <a href="retry" style="padding:12px 24px;background:#1976D2;color:white;border-radius:8px;text-decoration:none;margin:8px;">Retry</a>
                    <a href="download" style="padding:12px 24px;background:#4CAF50;color:white;border-radius:8px;text-decoration:none;margin:8px;">Download</a>
                </div>
            </body></html>
        """.trimIndent()

        val webView = WebView(this).apply {
            @SuppressLint("SetJavaScriptEnabled")
            settings.javaScriptEnabled = true
            webViewClient = object : WebViewClient() {
                // Intentionally overrides the deprecated String-URL overload (covers older WebViews).
                @Suppress("OVERRIDE_DEPRECATION")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    when (url) {
                        "retry" -> {
                            currentDocumentUrl?.let { openFileInWebView(it) }
                            return true
                        }
                        "download" -> {
                            currentDocumentUrl?.let { downloadAndShare(it) }
                            return true
                        }
                    }
                    return false
                }
            }
            loadData(errorHtml, "text/html", "UTF-8")
        }
        mBinding.pdfWebView.addView(webView)
    }

    /**
     * Downloads the file and triggers a system share/open intent.
     */
internal fun ChatActivity.downloadAndShare(url: String) {
        val fileName = extractFileName(url)
        try {
            val request = DownloadManager.Request(url.toUri()).apply {
                setTitle("Downloading $fileName")
                setDescription("Downloading document...")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setAllowedNetworkTypes(
                    DownloadManager.Request.NETWORK_WIFI or DownloadManager.Request.NETWORK_MOBILE
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MaidMatch/$fileName")
            }
            (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
            Toast.makeText(this, getString(R.string.downloading_file), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Download failed", e)
            openInBrowser(url)
        }
    }

internal fun ChatActivity.openInBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: Exception) {
            Toast.makeText(this, "No app available to open this file", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Extracts a clean filename from a URL (strips query params from signed URLs).
     */
internal fun ChatActivity.extractFileName(url: String): String {
        val path = url.substringBefore('?') // Remove query params (e.g., S3 signed URL params)
        val name = path.substringAfterLast('/')
        return if (name.isNotBlank() && name.contains('.')) {
            name
        } else {
            "document_${System.currentTimeMillis()}.pdf"
        }
    }

    /**
     * Returns the MIME type for a given file name based on its extension.
     */
internal fun ChatActivity.getMimeTypeForFile(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            else -> "*/*"
        }
    }

// region — Overseas document navigation (extracted from ChatActivity, AN-27)

internal fun ChatActivity.getOverseasDetails(documentTitle: String) {
        viewModel.getOverseasDetails(this, false)
            .observeResource(this, onError = {
                Log.e(TAG, "load overseas error: ${it.exception}")
                processError(it.errorMessage, it.exception, it.statusCode)
            }) {
                if (it.data?.status == true) {
                    it.data.dataObject?.let { overseasObj ->
                        handleDocumentNavigation(documentTitle, overseasObj)
                    }
                } else {
                    when (it.statusCode) {
                        Constants.UNAUTHORIZED -> suspendOnInfo(
                            getString(R.string.app_name_display),
                            it.data?.message ?: ""
                        )
                        else -> onInfo(it.data?.message)
                    }
                }
            }
    }

internal fun ChatActivity.handleDocumentNavigation(documentTitle: String, overseasObj: ai.maidmatch.models.OverseasDetailsResponse) {
        try {
            val handler = DocumentClickHandler(
                context = this,
                resultLauncher = resultLauncher,
                overseasObj = null,
                preDeparture = false,
                preDepartureID = 0
            )

            val status = when (documentTitle) {
                getString(R.string.passport) -> {
                    when (overseasObj.passport_lost_reason) {
                        3 -> overseasObj.passport_display_status = getString(R.string.never_applied_before)
                        1, 2 -> overseasObj.passport_display_status = getString(R.string.action_required)
                    }
                    overseasObj.passport_display_status
                }
                getString(R.string.indonesian_id) -> overseasObj.indonesian_id_display_status
                getString(R.string.birth_certificate) -> overseasObj.birth_certificate_display_status
                getString(R.string.family_certificate) -> overseasObj.family_certificate_display_status
                getString(R.string.education_certificate) -> overseasObj.education_certificate_display_status
                "E-Registration" -> overseasObj.eregistrationDisplayStatus
                "PEOS Certification" -> overseasObj.peosCertificationDisplayStatus
                getString(R.string.tesda) -> overseasObj.tesdaDisplayStatus
                else -> return
            }

            launchIfAllowed(handler, documentTitle, status)
        } catch (ex: Exception) {
            Log.e(TAG, "Document navigation error", ex)
        }
    }

    // Backend document status is canonical English, so compare to the non-translatable server-status
    // constants — NOT getString(R.string.not_uploaded/action_required), which resolve to the device
    // locale and left Not-Uploaded / Action-Required documents unopenable in non-English locales.
internal fun ChatActivity.canOpenDocument(status: String?): Boolean =
        status == getString(R.string.server_status_in_complete) ||
            status == getString(R.string.server_status_not_uploaded) ||
            status == getString(R.string.server_status_action_required)

internal fun ChatActivity.launchIfAllowed(handler: DocumentClickHandler, title: String, status: String?) {
        if (canOpenDocument(status)) {
            handler.launchSingleDocumentFlow(title = title, status = status!!, 0)
        } else {
            Toast.makeText(this, "No action required for this document", Toast.LENGTH_SHORT).show()
        }
    }

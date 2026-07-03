package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.api.ApiService
import javax.inject.Inject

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


@AndroidEntryPoint
class ChatActivity : BaseActivity(), OnItemClickListenerByPos<ConversationListResponse>, OnItemLongClickListener {

    @Inject
    lateinit var apiService: ApiService
    internal lateinit var mBinding: ActivityChatBinding
    internal lateinit var viewModel: ApiViewModel
    private lateinit var chooseImageLauncher: ActivityResultLauncher<Intent>
    private lateinit var pdfFileLauncher: ActivityResultLauncher<Intent>

    private var adapter: ChatsAdapter? = null
    private var linearLayoutManager: LinearLayoutManager? = null
    private var mLastEvaluatedKey: LastEvaluatedKey? = null

    private var chatItem = ConversationListResponse()
    private val chatMessages = mutableListOf<ConversationListResponse>()
    private val restrictedList = arrayListOf<RolesResponse>()

    // Pagination state
    private var pageIndex = 1
    private var isLoading = false
    private var allMessagesLoaded = false
    private var firstLoadCompleted = false
    private var pendingScrollToBottom = false

    // Unread message tracking
    private var sessionUnreadCount = 0
    private var sessionFirstUnreadMessageId: Int? = null
    private var liveUnreadCount = 0
    private var liveFirstUnreadMessageId: Int? = null
    private var lastSeenMessageId: Long? = null

    // UI state
    private var userPerformedScroll = false
    private var actionType = ""
    private var pdfFileName = ""

    // Supported document MIME types for attachment picker
    private val supportedDocumentMimeTypes = arrayOf(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-powerpoint",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    )

    companion object {
        const val MAX_FILE_SIZE_MB = 5
        const val SCROLL_DELAY_MS = 100L
        const val MAX_UNREAD_DISPLAY = 99

        /**
         * Typed entry point for the chat screen. Owns the extras contract:
         *  - [chatItem] is JSON-serialized into [Constants.INTENT_KEY_DATA] (read via [serializedExtra]).
         *  - [actionType] goes into [Constants.INTENT_KEY_DATA_TEN] to auto-start a conversation.
         * Both are optional and only written when non-null, matching the screen's `hasExtra()` guards.
         *
         * NOTE: the legacy call sites also passed an auth token in `INTENT_KEY_DATA_TWO`, but
         * [ChatActivity] never reads it — it fetches the token from DataStore in [init] — so it is
         * intentionally omitted here (behaviour-preserving: the extra was dead).
         */
        fun intent(
            context: Context,
            chatItem: ConversationListResponse? = null,
            actionType: String? = null,
        ): Intent = Intent(context, ChatActivity::class.java).apply {
            chatItem?.let { withSerialized(Constants.INTENT_KEY_DATA, it) }
            actionType?.let { putExtra(Constants.INTENT_KEY_DATA_TEN, it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mBinding = DataBindingUtil.setContentView(this, R.layout.activity_chat)
        FontManager.applyLocalizedFont(mBinding.root, this)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        DataStoreUtils.putIntDataInPreferences(Constants.KEY_NOTIFICATION_CHAT, 0, this)

        setupResultLaunchers()
        init()
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    // region — Setup & Initialization

    private fun setupResultLaunchers() {
        chooseImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data?.data != null) {
                val imageUri = result.data!!.data!!
                val compressedImage = Utils.compressImage(imageUri.toString(), this)
                val extraData = MyExtraData().apply {
                    bitmap = compressedImage
                    file = File(imageUri.path!!)
                    mediaType = MEDIA_TYPE_IMAGE
                    chatType = MEDIA_TYPE_IMAGE
                    fileExtension = FileUtils.getFileExtension(imageUri.path!!)
                }
                lifecycleScope.launch { hitSignedUrlApi(extraData) }
            } else {
                parseError(result)
            }
        }

        pdfFileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            result.data?.data?.let { uri ->
                pdfFileName = FileUtils.getRealPathFromUri(this@ChatActivity, uri) ?: return@let
                lifecycleScope.launch { validateAndUploadFile(this@ChatActivity, uri) }
            }
        }
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            chatItem = intent.serializedExtra<ConversationListResponse>(Constants.INTENT_KEY_DATA)!!
            mLastEvaluatedKey = chatItem.lastEvaluatedKey
            sessionUnreadCount = chatItem.unreadMessage ?: 0
            liveUnreadCount = 0
            sessionFirstUnreadMessageId = null
        }

        token = DataStoreUtils.getToken(this).substringAfter("bearer ")
        mSocket = (application as MaidMatchApp).getSocket()
        setupSocketListeners()

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            lifecycleScope.launch { startConversation() }
        }

        setUpToolBar()
        setupMessageInputFocus()
    }

    private fun setupSocketListeners() {
        mSocket?.io()?.on(io.socket.client.Manager.EVENT_RECONNECT) { args ->
            Log.d("SocketIO", "Reconnect: ${args[0]}")
            reconnectIfNeeded()
        }
        mSocket?.on(Socket.EVENT_CONNECT_ERROR) { args ->
            Log.e("SocketIO", "Connection error: ${args.joinToString()}")
            reconnectIfNeeded()
        }
        mSocket?.on(Socket.EVENT_CONNECT) {
            Log.e("SocketIO", "✅ Connected to server with ID: ${mSocket?.id()}")
        }
    }

    private fun reconnectIfNeeded() {
        mSocket?.off(CHAT_RECEIVE_MESSAGE)
        if (mSocket?.connected() == false) {
            mSocket?.connect()
            registerChat()
        }
    }

    private fun startConversation() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)) {
            actionType = intent.getStringExtra(Constants.INTENT_KEY_DATA_TEN)!!
            val request = RequestBuilder().apply {
                platform = actionType
                friendId = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)
                friendType = "worker"
            }
            viewModel.createConversation(this@ChatActivity, request)
                .observe(this@ChatActivity) {
                    when (it.internalStatus) {
                        InternalStatus.LOADING -> Unit
                        InternalStatus.SUCCESS -> {
                            if (it.data?.status == true) {
                                chatItem.id = it.data.dataObject?.id
                                ChatVisibilityManager.currentChatId = chatItem.id!!.toString()
                                registerChat()
                                getRestrictedKey()
                                getAllMessages(Constants.PAGE, actionType)
                            } else {
                                onInfo(it.data?.message)
                            }
                        }
                        InternalStatus.ERROR -> {
                            isLoading = false
                            Log.e("CHAT", it.exception.toString())
                            onInfo(getString(R.string.no_record_found))
                            mBinding.recyclerView.visibility = View.INVISIBLE
                            enableLoadingBar(false)
                            processError(it.errorMessage, it.exception, it.statusCode)
                        }
                        else -> {}
                    }
                }
        } else if (chatItem.id != null) {
            registerChat()
            getRestrictedKey()
            getAllMessages(Constants.PAGE, chatItem.platform!!)
        }
    }

    private fun setupMessageInputFocus() {
        mBinding.etMessage.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                mBinding.recyclerView.postDelayed({
                    adapter?.itemCount?.takeIf { it > 0 }?.let { count ->
                        mBinding.recyclerView.scrollToPosition(count - 1)
                    }
                }, SCROLL_DELAY_MS)
            }
        }
    }

    // endregion

    // region — Socket Registration

    private fun registerChat() {
        val conversationId = chatItem.id ?: return
        val platform = chatItem.platform ?: actionType.takeIf { it.isNotEmpty() }

        val obj = JSONObject().apply {
            put(CHAT_CONVERSATION_ID, conversationId)
            put(CHAT_TOKEN, token)
            platform?.let { put(CHAT_PLATFORM, it) }
        }

        mSocket?.emit(CHAT_JOIN_ROOM_EVENT, obj)
        mSocket?.on(CHAT_RECEIVE_MESSAGE, onReceiveMessage)
    }

    private val onReceiveMessage = Emitter.Listener { args ->
        runOnUiThread {
            try {
                val data = args[0] as JSONObject
                if (!data.getBoolean("status")) {
                    onInfo(data.getString("message"))
                    return@runOnUiThread
                }

                val serverMsg = convertJsonObjectToModel<ConversationListResponse>(data.getJSONObject("data"))
                val myId = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)

                // Deduplicate: skip if a message with the same server ID already exists
                if (serverMsg.id != null && chatMessages.any { it.id == serverMsg.id }) {
                    Log.d(TAG, "Skipped duplicate message id=${serverMsg.id}")
                    return@runOnUiThread
                }

                if (serverMsg.userId == myId) {
                    // Cache this message ID as sent by me
                    serverMsg.id?.let { msgId ->
                        chatItem.id?.let { convId ->
                            SentMessageCache.markAsSent(this@ChatActivity, convId, msgId)
                        }
                    }
                    replacePendingMessage(serverMsg)
                } else {
                    // Echo detection: if another user's message has identical content
                    // to something we sent within the last few seconds, it's an echo — skip it
                    if (isEchoMessage(serverMsg, myId)) {
                        Log.d(TAG, "Skipped echo message: ${serverMsg.content}")
                        return@runOnUiThread
                    }
                    addNewMessage(serverMsg)
                }
            } catch (ex: Exception) {
                Log.e(TAG, "onReceiveMessage error", ex)
            }
        }
    }

    /**
     * Detects if an incoming message from another user is actually an echo/ack
     * of the current user's recently sent message.
     * This handles cases where the server broadcasts the message back with a
     * different userId (e.g., interpreter/system bot).
     *
     * For text messages: matches by content + messageType within a time window.
     * For media messages (image/file): matches by mediaLink within a time window.
     */
    private fun isEchoMessage(incoming: ConversationListResponse, myId: Int): Boolean {
        val now = System.currentTimeMillis()
        val echoWindowMs = 10_000L // 10-second window for echo detection (longer for uploads)

        val incomingMediaLink = incoming.mediaLink?.trim()
        val incomingContent = incoming.content?.trim()

        // For media messages, match by mediaLink (more reliable than filename)
        if (!incomingMediaLink.isNullOrEmpty()) {
            return chatMessages.any { msg ->
                msg.userId == myId &&
                msg.mediaLink?.trim() == incomingMediaLink &&
                isWithinTimeWindow(msg.createdAt, now, echoWindowMs)
            }
        }

        // For text messages, match by content
        if (incomingContent.isNullOrEmpty()) return false

        return chatMessages.any { msg ->
            msg.userId == myId &&
            msg.content?.trim() == incomingContent &&
            msg.messageType == incoming.messageType &&
            isWithinTimeWindow(msg.createdAt, now, echoWindowMs)
        }
    }

    /**
     * Checks if a message timestamp is within [windowMs] of [currentTimeMs].
     */
    private fun isWithinTimeWindow(createdAt: String?, currentTimeMs: Long, windowMs: Long): Boolean {
        if (createdAt == null) return true // Assume recent if no timestamp (pending message)
        val msgTime = DateTimeUtils.parseUTCStringToDate(createdAt, Constants.DATE_FORMAT_MONGO_DB)?.time
            ?: return true
        return (currentTimeMs - msgTime) < windowMs
    }

    // endregion

    // region — Toolbar

    private fun setUpToolBar() {
        statusBarColor(R.color.white)
        val defaultPlaceholder = ContextCompat.getDrawable(this, R.drawable.ic_profile)!!

        mBinding.toolBar.apply {
            ivBack.visibility = View.VISIBLE
            tvTitle.typeface = ResourcesCompat.getFont(this@ChatActivity, R.font.mabry_pro_medium)
            tvTitle.text = if (chatItem.id != null) chatItem.showTitle() else getString(R.string.action_required)
            tvSubTitle.visibility = View.GONE
            ivProfile.visibility = View.VISIBLE
            DataBindingAdapter.loadImage(ivProfile, chatItem.image.orEmpty(), defaultPlaceholder)
        }
    }

    // endregion

    // region — Click Handling

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.scrollToBottomBtn -> {
                mBinding.recyclerView.scrollToPosition(adapter?.itemCount?.minus(1) ?: 0)
                readMessage()
                hideNewMessageIndicator()
            }
            R.id.ivSend -> {
                mBinding.ivSend.isClickable = false
                sendTextMessage()
            }
            R.id.ivAttachment -> {
                if (Utils.isNetworkAvailableWithOrWithoutMessage(this, true)) {
                    launchDocumentPicker()
                }
            }
            R.id.ivGallery -> {
                if (Utils.isNetworkAvailableWithOrWithoutMessage(this, true)) {
                    openActionCameraGallery()
                }
            }
            R.id.ivBack -> onBackPressedEvents()
            R.id.mcvEnd -> switchActivity(Intent(this, CustomerFeedbackRateMeActivity::class.java))
        }
    }

    private fun launchDocumentPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, supportedDocumentMimeTypes)
        }
        pdfFileLauncher.launch(intent)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onItemClickByPos(view: View, `object`: ConversationListResponse, pos: Int) {
        val messageType = `object`.messageType
        val entityType = `object`.entityType
        val mediaLink = `object`.mediaLink

        Log.d("CHAT_CLICK", "messageType=$messageType entityType=$entityType")

        // 1. Translation toggle
        if (`object`.isSourceLanguage()) {
            handleTranslationToggle(`object`, pos)
            return
        }

        // 2. Message type handling
        when {
            messageType == "job" -> openJobDetails(`object`)
            messageType == "worker" -> openWorkerProfile(`object`)
            messageType == "image" && mediaLink != null -> showFullScreenImage(mediaLink)
            messageType == "file" && mediaLink != null -> openFileInWebView(mediaLink)
            entityType == "Upload photo" || entityType == "Edit profile" -> openHomeForProfile()
            entityType == "image" -> finish()
            entityType != null -> getOverseasDetails(entityType)
        }
    }

    override fun onItemLongClick(message: ConversationListResponse) {
        deleteMessage(message)
    }

    // endregion

    // region — Send Messages

    private fun sendTextMessage() {
        if (mSocket?.connected() != true) {
            mBinding.ivSend.isClickable = true
            onInfo("Reconnecting...")
            return
        }

        val message = mBinding.etMessage.text?.trim().toString()
        if (message.isBlank()) {
            mBinding.ivSend.isClickable = true
            return
        }

        val isGroup = chatItem.type.equals("GROUP", ignoreCase = true)

        // Content filtering
        val isBlocked = if (isGroup) {
            ChatHardBlockFilter.shouldBlock(message)
        } else {
            restrictedList.any { word ->
                Regex("""\b${Regex.escape(word.name)}\b""", RegexOption.IGNORE_CASE)
                    .containsMatchIn(message)
            }
        }

        if (isBlocked) {
            mBinding.ivSend.isClickable = true
            onInfo(ChatHardBlockFilter.getBlockedMessage(resources.configuration.locales[0]))
            return
        }

        mBinding.etMessage.setText("")
        val myId = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)

        val temp = ConversationListResponse().apply {
            localId = System.currentTimeMillis()
            id = (-localId).toInt()
            content = message
            messageType = Constants.MEDIA_TYPE_TEXT
            userId = myId
            createdAt = DateTimeUtils.getCurrentUTCForChat()
            status = MessageStatus.SENDING
        }

        addNewMessage(temp)
        sendMessage(message)
    }

    private fun sendMessage(value: String) {
        val obj = buildBaseSocketPayload().apply {
            put(CHAT_BODY_CONTENT, value)
            put(CHAT_TYPE, Constants.MEDIA_TYPE_TEXT)
            put(CHAT_ACTION, "app")
            put(CHAT_PLATFORM, resolvePlatform())
        }
        mSocket?.emit(CHAT_SEND_MESSAGE_EVENT, obj)
        mBinding.ivSend.isClickable = true
        readMessage()
    }

    private fun sendAttachment(url: String, type: String, fileName: String) {
        val myId = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)

        // Add optimistic/pending message so the attachment shows immediately on the right side
        val temp = ConversationListResponse().apply {
            localId = System.currentTimeMillis()
            id = (-localId).toInt()
            content = fileName
            messageType = type
            mediaLink = url
            userId = myId
            createdAt = DateTimeUtils.getCurrentUTCForChat()
            status = MessageStatus.SENDING
        }
        addNewMessage(temp)

        val obj = buildBaseSocketPayload().apply {
            put(CHAT_BODY_CONTENT, fileName)
            put(CHAT_TYPE, type)
            put(CHAT_MEDIA_TYPE, type)
            put(CHAT_MEDIA_LINK, url)
            if (actionType.isNotEmpty()) put(CHAT_PLATFORM, actionType)
        }
        mSocket?.emit(CHAT_SEND_MESSAGE_EVENT, obj)
        Utils.hideKeyboard(this)
    }

    private fun emitDeleteMessage(messageId: Int) {
        val obj = buildBaseSocketPayload().apply {
            put(CHAT_MESSAGE_ID, messageId)
            if (actionType.isNotEmpty()) put(CHAT_PLATFORM, actionType)
        }
        mSocket?.emit(CHAT_DELETE_MESSAGE_EVENT, obj)
        readMessage()
    }

    private fun readMessage() {
        val obj = buildBaseSocketPayload()
        mSocket?.emit(CHAT_READ_ALL_MESSAGES_EVENT, obj)
        markMessagesAsRead()
    }

    /** Builds a JSONObject pre-filled with conversationId and token */
    private fun buildBaseSocketPayload(): JSONObject = JSONObject().apply {
        put(CHAT_CONVERSATION_ID, chatItem.id)
        put(CHAT_TOKEN, token)
    }

    /** Resolves the platform string: actionType if set, otherwise chatItem. Platform */
    private fun resolvePlatform(): String? =
        actionType.takeIf { it.isNotEmpty() } ?: chatItem.platform

    // endregion

    // region — File Upload

    private fun hitSignedUrlApi(extraData: MyExtraData) {
        val request = RequestBuilder().apply {
            file_extension = extraData.fileExtension
            path = "chat"
        }
        viewModel.getSignedURL(request, this@ChatActivity).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    if (it.data?.status == true) {
                        extraData.apply {
                            previewUrl = it.data.dataObject!!.previewFileUrl!!
                            signedUrl = it.data.dataObject!!.url!!
                            message = previewUrl
                        }
                        uploadFileOnAmazon(extraData)
                    } else {
                        enableLoadingBar(false)
                        onInfo(it.data?.message)
                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(it.errorMessage, it.exception, it.statusCode)
                }
                InternalStatus.IDLE -> { /* no-op */ }
            }
        }
    }

    private fun uploadFileOnAmazon(extraData: MyExtraData) {
        val requestFile: RequestBody = when (extraData.mediaType) {
            MEDIA_TYPE_IMAGE -> {
                val file = Utils.bitmapToFile(extraData.bitmap!!, this)
                file.asRequestBody(Constants.CONTENT_IMAGE.toMediaTypeOrNull())
            }
            MEDIA_TYPE_FILE -> {
                extraData.file!!.asRequestBody(Constants.PDF_TYPE.toMediaTypeOrNull())
            }
            else -> return
        }

        if (!Utils.isNetworkAvailable(this)) return

        Utils.hideKeyboard(this)
        apiService
            .uploadImageOnAmazon(extraData.signedUrl, requestFile)
            .enqueue(object : Callback<Void> {
                override fun onResponse(call: Call<Void>, response: Response<Void>) {
                    enableLoadingBar(false)
                    if (response.code() == Constants.SUCCESS) {
                        sendAttachment(extraData.previewUrl, extraData.mediaType, extraData.contactPath)
                    } else {
                        onUploadFailed(extraData)
                    }
                }

                override fun onFailure(call: Call<Void>, t: Throwable) {
                    enableLoadingBar(false)
                    onUploadFailed(extraData)
                }
            })
    }

    private fun validateAndUploadFile(context: Context, uri: Uri) {
        val fileSize = FileUtils.getFileSizeFromUri(context, uri)
        if (!FileUtils.isFileSizeValid(fileSize, MAX_FILE_SIZE_MB)) {
            onInfo("File size exceeds $MAX_FILE_SIZE_MB MB. Please upload a smaller file.")
            return
        }

        Log.d("FileValidation", "File is valid. Size: ${FileUtils.formatFileSize(fileSize)}")
        val filePath = FileUtils.getRealPathFromUri(context, uri) ?: return

        // The attachment picker can surface images too (some document pickers ignore the MIME
        // filter). An image must go through the image pipeline — compressed and uploaded with an
        // image content-type. The file pipeline tags the upload as PDF, which mismatches the
        // image-extension presigned URL, so S3 rejects it and the send silently fails. Route by
        // the resolved MIME type so attachment-picked images send just like gallery ones.
        val mimeType = context.contentResolver.getType(uri).orEmpty()
        if (mimeType.startsWith("image/")) {
            val compressedImage = Utils.compressImage(uri.toString(), this)
            val extraData = MyExtraData().apply {
                bitmap = compressedImage
                file = File(filePath)
                mediaType = MEDIA_TYPE_IMAGE
                chatType = MEDIA_TYPE_IMAGE
                fileExtension = FileUtils.getFileExtension(filePath)
            }
            hitSignedUrlApi(extraData)
            return
        }

        val extraData = MyExtraData().apply {
            file = File(filePath)
            mediaType = MEDIA_TYPE_FILE
            chatType = MEDIA_TYPE_FILE
            contactPath = FileUtils.getSubstringAfterLastSlash(pdfFileName)
            fileExtension = FileUtils.getFileExtension(filePath)
        }
        hitSignedUrlApi(extraData)
    }

    private fun onUploadFailed(extraData: MyExtraData) {
        onInfo("${getString(R.string.failed_to_upload_image)} ${extraData.message}")
    }

    // endregion

    // region — Message List & Pagination

    private fun getAllMessages(limit: Int, platform: String) {
        if (isLoading || allMessagesLoaded) return
        isLoading = true

        val request = RequestBuilder().apply {
            sid = chatItem.id!!
            this.limit = limit
            this.platform = platform
            if (mLastEvaluatedKey != null) exclusiveStartKey = mLastEvaluatedKey
        }

        viewModel.getMessageList(this, request).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val response = it.data?.dataObject
                        withContext(Dispatchers.Main) {
                            enableLoadingBar(false)
                            loadChatsFromAPI(limit, response)
                        }
                    }
                }
                InternalStatus.ERROR -> {
                    isLoading = false
                    onInfo(getString(R.string.something_went_wrong))
                    mBinding.recyclerView.visibility = View.INVISIBLE
                    enableLoadingBar(false)
                    processError(it.errorMessage, it.exception, it.statusCode)
                }
                else -> {}
            }
        }
    }

    private fun loadChatsFromAPI(limit: Int, messageListModel: MessageListModel?) {
        isLoading = false
        val data = messageListModel ?: return
        val newMessages = data.data
        mLastEvaluatedKey = data.lastEvaluatedKey

        if (newMessages.isEmpty()) {
            allMessagesLoaded = true
            return
        }

        // Pagination (not first load)
        if (firstLoadCompleted && pageIndex >= 2) {
            handlePaginationLoad(newMessages)
            return
        }

        // First load
        pageIndex++
        chatMessages.clear()
        chatMessages.addAll(newMessages)
        computeUnreadAnchor()

        val grouped = groupMessagesByDate(chatMessages)

        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            setupOrUpdateAdapter(grouped)
        }

        // Background pagination trigger
        if (chatItem.sid != null && mLastEvaluatedKey != null && !allMessagesLoaded) {
            getAllMessages(limit, "app")
        }

        readMessage()
    }

    private fun handlePaginationLoad(newMessages: List<ConversationListResponse>) {
        val firstVisiblePosition = linearLayoutManager?.findFirstVisibleItemPosition() ?: 0
        val firstVisibleView = linearLayoutManager?.findViewByPosition(firstVisiblePosition)
        val offset = firstVisibleView?.top ?: 0

        chatMessages.addAll(0, newMessages)

        val grouped = groupMessagesByDate(chatMessages)
        val oldCount = adapter?.itemCount ?: 0
        adapter?.updateList(grouped)

        mBinding.recyclerView.post {
            val addedCount = (adapter?.itemCount ?: 0) - oldCount
            linearLayoutManager?.scrollToPositionWithOffset(firstVisiblePosition + addedCount, offset)
        }
    }

    private fun computeUnreadAnchor() {
        if (sessionUnreadCount <= 0 || sessionFirstUnreadMessageId != null) return

        val sorted = chatMessages.sortedBy {
            DateTimeUtils.parseUTCStringToDate(it.createdAt, Constants.DATE_FORMAT_MONGO_DB)?.time ?: 0L
        }
        val index = (sorted.size - sessionUnreadCount).coerceAtLeast(0)
        sessionFirstUnreadMessageId = sorted.getOrNull(index)?.id
    }

    private fun setupOrUpdateAdapter(grouped: List<ChatItem>) {
        if (linearLayoutManager == null) {
            linearLayoutManager = LinearLayoutManager(this).apply {
                orientation = RecyclerView.VERTICAL
                stackFromEnd = true
            }
        }

        if (adapter == null) {
            adapter = ChatsAdapter(
                grouped,
                this,
                getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID),
                this,
                chatItem.type.orEmpty()
            )

            mBinding.recyclerView.apply {
                layoutManager = linearLayoutManager
                adapter = this@ChatActivity.adapter
                isNestedScrollingEnabled = false
                itemAnimator = null
                setHasFixedSize(true)
                overScrollMode = View.OVER_SCROLL_NEVER
                if (itemDecorationCount == 0) {
                    addItemDecoration(StickyHeaderDecoration(this@ChatActivity.adapter!!))
                }
            }

            markConversationOpened(grouped)
            attachScrollListener()
            setupKeyboardListener()
        } else {
            adapter?.updateList(grouped)
        }

        // Scroll to bottom only once on first load
        if (!firstLoadCompleted) {
            mBinding.recyclerView.post {
                linearLayoutManager?.scrollToPositionWithOffset((adapter?.itemCount ?: 1) - 1, 0)
                firstLoadCompleted = true
                pendingScrollToBottom = true
            }
        }
    }

    private fun attachScrollListener() {
        mBinding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (!firstLoadCompleted) return
                if (dy != 0) userPerformedScroll = true

                val lm = linearLayoutManager ?: return
                val lastVisible = lm.findLastVisibleItemPosition()
                val total = adapter?.itemCount ?: return
                val atBottom = lastVisible >= total - 1

                mBinding.scrollToBottomBtn.visibility = if (atBottom) View.GONE else View.VISIBLE

                // Clear unread when user scrolls to bottom
                if (atBottom && userPerformedScroll) {
                    lastSeenMessageId = chatMessages.lastOrNull()?.id?.toLong()
                    liveFirstUnreadMessageId = null
                    liveUnreadCount = 0
                    hideNewMessageIndicator()
                }

                // Pagination: load more when reaching top
                if (userPerformedScroll && dy < 0 &&
                    !recyclerView.canScrollVertically(-1) &&
                    !isLoading && !allMessagesLoaded && mLastEvaluatedKey != null
                ) {
                    pageIndex++
                    lifecycleScope.launch {
                        chatItem.sid?.let { getAllMessages(Constants.PAGE, "app") }
                    }
                }
            }
        })
    }

    // endregion

    // region — Message Operations

    private fun addNewMessage(newMessage: ConversationListResponse) {
        val myMessage = isMyMessage(newMessage)
        val wasAtBottom = wasLastMessageVisible()

        chatMessages.add(newMessage)

        if (!myMessage && !wasAtBottom && isConversationScrollable()) {
            if (liveFirstUnreadMessageId == null) liveFirstUnreadMessageId = newMessage.id
            liveUnreadCount++
            showNewMessageIndicator()
        }

        val grouped = groupMessagesByDate(chatMessages)
        adapter?.updateList(grouped)

        if (myMessage || wasAtBottom) {
            mBinding.recyclerView.post {
                linearLayoutManager?.scrollToPositionWithOffset(grouped.size - 1, 0)
            }
            if (!myMessage) readMessage()
        }
    }

    private fun replacePendingMessage(serverMsg: ConversationListResponse) {
        val myId = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)
        val wasAtBottom = wasLastMessageVisible()

        val index = chatMessages.indexOfFirst {
            it.status == MessageStatus.SENDING && it.userId == myId &&
            (it.content == serverMsg.content ||
             (!it.mediaLink.isNullOrEmpty() && it.mediaLink == serverMsg.mediaLink))
        }

        if (index == -1) {
            addNewMessage(serverMsg)
            return
        }

        val oldLocalId = chatMessages[index].localId
        serverMsg.localId = oldLocalId
        serverMsg.status = MessageStatus.SENT
        chatMessages[index] = serverMsg

        val adapterIndex = adapter?.list?.indexOfFirst {
            it is ChatItem.MessageItem && it.message.localId == oldLocalId
        } ?: return

        val newList = adapter!!.list.toMutableList()
        newList[adapterIndex] = ChatItem.MessageItem(serverMsg)
        adapter!!.updateList(newList)

        if (wasAtBottom) {
            mBinding.recyclerView.doOnNextLayout { scrollToBottom() }
        }
    }

    private fun deleteMessage(item: ConversationListResponse) {
        val deleteId = item.id ?: return
        val messageIndex = chatMessages.indexOfFirst { it.id == deleteId }

        if (messageIndex == -1) {
            Toast.makeText(this, "Message not found", Toast.LENGTH_SHORT).show()
            return
        }

        emitDeleteMessage(deleteId)
        chatMessages.removeAt(messageIndex)

        val groupedMessages = groupMessagesByDate(chatMessages)
        adapter?.updateList(groupedMessages)

        // Scroll to previous message
        val scrollToId = chatMessages.getOrNull(messageIndex - 1)?.id ?: chatMessages.firstOrNull()?.id
        val scrollIndex = scrollToId?.let { id ->
            groupedMessages.indexOfFirst { it is ChatItem.MessageItem && it.message.id == id }
        } ?: 0

        mBinding.recyclerView.postDelayed({
            mBinding.recyclerView.scrollToPosition(scrollIndex)
        }, SCROLL_DELAY_MS)
    }

    private fun markConversationOpened(list: List<ChatItem>) {
        val lastMsg = list.lastOrNull { it is ChatItem.MessageItem } as? ChatItem.MessageItem
        lastSeenMessageId = lastMsg?.message?.id?.toLong()
    }

    private fun markMessagesAsRead() {
        val lm = linearLayoutManager ?: return
        val myId = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)
        val first = lm.findFirstVisibleItemPosition()
        val last = lm.findLastVisibleItemPosition()

        if (first == RecyclerView.NO_POSITION || last == RecyclerView.NO_POSITION) return

        for (i in first..last) {
            val item = adapter?.list?.getOrNull(i) as? ChatItem.MessageItem ?: continue
            val msg = item.message
            if (msg.userId == myId && msg.status == MessageStatus.SENT) {
                msg.status = MessageStatus.READ
                adapter?.notifyItemChanged(i, "status_only")
            }
        }
    }

    // endregion

    // region — Message Grouping

    private fun groupMessagesByDate(messages: List<ConversationListResponse>): List<ChatItem> {
        val groupedItems = mutableListOf<ChatItem>()
        var separatorInserted = false

        val sortedMessages = messages.sortedBy {
            DateTimeUtils.parseUTCStringToDate(it.createdAt, Constants.DATE_FORMAT_MONGO_DB)?.time ?: 0L
        }

        val groupedMap = sortedMessages.groupBy {
            val date = DateTimeUtils.parseUTCStringToDate(it.createdAt, Constants.DATE_FORMAT_MONGO_DB)
            getFriendlyDateKey(date)
        }

        for ((dateKey, messagesForDate) in groupedMap) {
            groupedItems.add(ChatItem.DateHeader(dateKey))

            for (msg in messagesForDate) {
                val unreadAnchorId = liveFirstUnreadMessageId ?: sessionFirstUnreadMessageId

                if (!separatorInserted && unreadAnchorId != null && msg.id == unreadAnchorId) {
                    val count = if (liveFirstUnreadMessageId != null) liveUnreadCount else sessionUnreadCount
                    groupedItems.add(ChatItem.NewMessagesSeparator(count))
                    separatorInserted = true
                }
                groupedItems.add(ChatItem.MessageItem(msg))
            }
        }

        return groupedItems
    }

    private fun getFriendlyDateKey(date: Date?): String {
        if (date == null) return ""

        val cal = Calendar.getInstance().apply { time = date }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DATE, -1) }

        return when {
            cal.isSameDayAs(today) -> getString(R.string.today)
            cal.isSameDayAs(yesterday) -> getString(R.string.yesterday)
            else -> SimpleDateFormat(Constants.DATE_FORMAT_dd_MM_yy, Locale.getDefault()).format(date)
        }
    }

    private fun Calendar.isSameDayAs(other: Calendar): Boolean =
        get(Calendar.YEAR) == other.get(Calendar.YEAR) &&
                get(Calendar.DAY_OF_YEAR) == other.get(Calendar.DAY_OF_YEAR)

    // endregion

    // region — UI Helpers

    private fun handleTranslationToggle(item: ConversationListResponse, pos: Int) {
        val lm = linearLayoutManager ?: return
        val view = lm.findViewByPosition(pos) ?: return
        val topBefore = view.top

        item.isTranslated = !item.isTranslated
        adapter?.notifyItemChanged(pos, "translation_toggle")

        mBinding.recyclerView.post {
            val newView = lm.findViewByPosition(pos) ?: return@post
            mBinding.recyclerView.scrollBy(0, newView.top - topBefore)
        }
    }

    private fun scrollToBottom() {
        val lm = linearLayoutManager ?: return
        val last = (adapter?.itemCount ?: 1) - 1
        mBinding.recyclerView.post { lm.scrollToPositionWithOffset(last, 0) }
    }

    private fun showNewMessageIndicator() {
        if (liveUnreadCount <= 0) {
            hideNewMessageIndicator()
            return
        }
        mBinding.tvNewMessages.text = if (liveUnreadCount > MAX_UNREAD_DISPLAY) "99+" else liveUnreadCount.toString()
        mBinding.tvNewMessages.visibility = View.VISIBLE
    }

    private fun hideNewMessageIndicator() {
        liveUnreadCount = 0
        mBinding.tvNewMessages.visibility = View.GONE
    }

    private fun wasLastMessageVisible(): Boolean {
        val lm = linearLayoutManager ?: return true
        val lastVisiblePos = lm.findLastVisibleItemPosition()
        if (lastVisiblePos == RecyclerView.NO_POSITION) return true

        val list = adapter?.list ?: return true
        val lastVisibleMessage = (lastVisiblePos downTo 0)
            .firstNotNullOfOrNull { list.getOrNull(it) as? ChatItem.MessageItem }

        return lastVisibleMessage?.message?.id == chatMessages.lastOrNull()?.id
    }

    private fun isConversationScrollable(): Boolean {
        val lm = linearLayoutManager ?: return false
        val first = lm.findFirstCompletelyVisibleItemPosition()
        val last = lm.findLastCompletelyVisibleItemPosition()
        val total = adapter?.itemCount ?: return false
        return !(first == 0 && last == total - 1)
    }

    private fun isMyMessage(msg: ConversationListResponse?): Boolean {
        if (msg == null) return false
        return msg.userId == getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)
    }

    private fun showChatViews() {
        mBinding.recyclerView.visibility = View.VISIBLE
        mBinding.sendMessageArea.visibility = View.VISIBLE
        mBinding.viewTop.visibility = View.VISIBLE
    }

    // endregion

    // region — Navigation

    private fun openJobDetails(item: ConversationListResponse) {
        openJobDetails(jobId = item.entityID)
    }

    private fun openWorkerProfile(item: ConversationListResponse) {
        openProfile(workerId = item.entityID, fromCandidate = true)
    }

    private fun openHomeForProfile() {
        switchActivity(
            Intent(this, HomeActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
        )
        finish()
    }

    // endregion

    // region — File Viewer

    /** Currently displayed file URL (for retry/download actions) */
    internal var currentDocumentUrl: String? = null


    // endregion

    internal val resultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    // endregion

    // region — Restricted Keywords

    private fun getRestrictedKey() {
        viewModel.getRestrictedList(this@ChatActivity).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> { /* no-op */ }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status == true) {
                        restrictedList.clear()
                        restrictedList.addAll(it.data.dataObject!!)
                    } else {
                        onInfo(it.data?.message)
                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(it.errorMessage, it.exception, it.statusCode)
                }
                InternalStatus.IDLE -> { /* no-op */ }
            }
        }
    }

    // endregion

    // region — Lifecycle

    override fun onResume() {
        super.onResume()
        ChatVisibilityManager.isChatScreenVisible = true
        chatItem.id?.let { ChatVisibilityManager.currentChatId = it.toString() }
        Utils.removeAllNotifications(this)
    }

    override fun onPause() {
        super.onPause()
        Utils.hideKeyboard(this)
        ChatVisibilityManager.isChatScreenVisible = false
        ChatVisibilityManager.currentChatId = null
    }

    // endregion

    // region — Back Press

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onBackPressedEvents()
        }
    }

    private fun onBackPressedEvents() {
        when {
            mBinding.fullViewImage.isVisible -> {
                mBinding.fullViewImage.visibility = View.GONE
                showChatViews()
            }
            mBinding.pdfWebView.isVisible -> {
                mBinding.pdfWebView.removeAllViews()
                mBinding.pdfWebView.visibility = View.GONE
                currentDocumentUrl = null
                showChatViews()
            }
            else -> {
                finish()
                endAct(this@ChatActivity)
            }
        }
    }

    // endregion

    // region — Camera/Gallery

    private fun openActionCameraGallery() {
        ImagePicker.with(this@ChatActivity)
            .crop()
            .cropFreeStyle()
            .maxResultSize(512, 512, true)
            .provider(ImageProvider.BOTH)
            .createIntentFromDialog { chooseImageLauncher.launch(it) }
    }

    private fun setupKeyboardListener() {
        ViewCompat.setOnApplyWindowInsetsListener(mBinding.root) { _, insets ->
            if (insets.isVisible(WindowInsetsCompat.Type.ime())) {
                mBinding.recyclerView.postDelayed({ scrollToBottom() }, SCROLL_DELAY_MS)
            }
            insets
        }
    }

    // endregion

    // region — Download (unused but kept for future use)

    @Suppress("unused")
    private fun downloadFile(context: Context, url: String, fileName: String) {
        val request = DownloadManager.Request(url.toUri()).apply {
            setTitle("Downloading $fileName")
            setDescription("Downloading to MaidMatch...")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI or DownloadManager.Request.NETWORK_MOBILE)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MaidMatch/$fileName")
        }
        (context.getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
    }
    // endregion
}

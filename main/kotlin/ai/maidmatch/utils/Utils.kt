package ai.maidmatch.utils
import ai.maidmatch.utils.setBackgroundRes


import ai.maidmatch.BuildConfig
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.TokenAuthenticator
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.MyItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.ui.main.activities.MainActivity
import ai.maidmatch.ui.worker.activities.CheckInActivity
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.*
import android.content.res.Resources
import android.graphics.*
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.google.android.material.card.MaterialCardView
import com.google.firebase.messaging.RemoteMessage
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.io.*
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.random.Random

class Utils {

    companion object {
        private lateinit var dialogCustomAlert: AlertDialog
        private lateinit var dialogBuilderCustomAlert: AlertDialog.Builder

        fun log(tag: String, value: String) {
            if (value.length > 4000) {
                // Log.e(tag, "sb.length = " + value.length)
                val chunkCount: Int = value.length / 4000 // integer division
                for (i in 0..chunkCount) {
                    val max = 4000 * (i + 1)
                    if (max >= value.length) {
                         Log.e(
                            tag,
                            "chunk " + i + " of " + chunkCount + ":" + value.substring(4000 * i)
                        )
                    } else {
                        Log.e(
                            tag,
                            "chunk $i of $chunkCount:" + value.substring(
                                4000 * i,
                                max
                            )
                        )
                    }
                }
            } else {
                // Log.e(tag, value)
            }
        }
        fun focusEditTextColorChange(editText: EditText,activity: Activity, isRect:Boolean){
            editText.onFocusChangeListener =
                View.OnFocusChangeListener { _, hasFocus ->
                    if(hasFocus) {
                        if(isRect){
                            editText.setBackgroundRes(R.drawable.drawable_edit_text_bg)
                        }else {
                            editText.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                        }
                    }else{
                        if(isRect){
                            editText.setBackgroundRes(R.drawable.drawable_edittext_background)
                        }else {
                            editText.setBackgroundRes(R.drawable.editext_bg_default)
                        }
                    }
                }
        }
        fun focusCardViewColorChange(cardView: MaterialCardView,editText: EditText,activity: Activity){
            editText.onFocusChangeListener =
                View.OnFocusChangeListener { _, hasFocus ->
                    if(hasFocus) {
                        cardView.strokeWidth = cardView.context.resources.getDimension(
                            R.dimen.card_stroke_selected
                        ).toInt()
                        cardView.strokeColor =
                            ContextCompat.getColor(
                                activity,
                                R.color._009AFA
                            )
                    }else{
                        cardView.strokeWidth = cardView.context.resources.getDimension(
                            R.dimen.card_stroke_unselected
                        ).toInt()
                        cardView.strokeColor =
                            ContextCompat.getColor(
                                activity,
                                R.color._EAEAEA
                            )
                    }
                }
        }

        /**
         * Like [focusCardViewColorChange] but ALSO keeps the card border blue (primary) while the
         * field holds a value after it loses focus — used for the "size of flat/house" inputs so a
         * filled value reads as completed. Empty + unfocused falls back to the default grey border.
         */
        fun focusOrFilledCardViewColorChange(
            cardView: MaterialCardView,
            editText: EditText,
            activity: Activity
        ) {
            fun applyBorder() {
                val highlight = editText.hasFocus() ||
                    !editText.text?.toString()?.trim().isNullOrEmpty()
                cardView.strokeWidth = activity.resources.getDimension(
                    if (highlight) R.dimen.card_stroke_selected else R.dimen.card_stroke_unselected
                ).toInt()
                cardView.strokeColor = ContextCompat.getColor(
                    activity, if (highlight) R.color._009AFA else R.color._EAEAEA
                )
            }
            editText.onFocusChangeListener = View.OnFocusChangeListener { _, _ -> applyBorder() }
            editText.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) = applyBorder()
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            })
            applyBorder()
        }
        /*This method is use to hide or close keyboard*/
        fun hideKeyboard(activity: Activity?) {
            val view = activity!!.window.currentFocus
            val imm: InputMethodManager =
                activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            if (view != null) {
                imm.hideSoftInputFromWindow(view.windowToken, 0)
            } else {
                imm.hideSoftInputFromWindow(
                    if (null == activity.currentFocus) null else activity.currentFocus!!
                        .windowToken,
                    InputMethodManager.HIDE_NOT_ALWAYS
                )
            }
        }

        /* Check internet connectivity */
        fun isNetworkAvailable(context: Context): Boolean {
            val connectivityManager =
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = connectivityManager.activeNetwork
            val networkCapabilities = connectivityManager.getNetworkCapabilities(network)
            return networkCapabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }


        fun isNetworkAvailableWithoutMessage(context: Context): Boolean {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = connectivityManager.activeNetwork ?: return false
            val networkCapabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            return networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

        fun isNetworkAvailableWithOrWithoutMessage(context: Context, showMessage: Boolean): Boolean {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = connectivityManager.activeNetwork
            val networkCapabilities = network?.let { connectivityManager.getNetworkCapabilities(it) }
            val isConnected = networkCapabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

            if (!isConnected && showMessage) {
                customOnInfo(
                    context.getString(R.string.you_do_not_have_active_internet_connection),
                    context.getString(R.string.ok),
                    context
                )
            }

            return isConnected
        }

        private fun customOnInfo(message: String?, buttonName: String, context: Context) {
            if (MaidMatchApp.currentActivity != null) {
            //    val dialogView = inflateLocalizedView(context, R.layout.dialog_custom_alert)

                dialogBuilderCustomAlert =
                    AlertDialog.Builder(
                        MaidMatchApp.currentActivity!!,
                        R.style.dialog_theme
                    )
                dialogBuilderCustomAlert.setCancelable(true)
                dialogBuilderCustomAlert.setView(R.layout.dialog_custom_alert)

                dialogCustomAlert = dialogBuilderCustomAlert.create()
                dialogCustomAlert.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
                dialogCustomAlert.window?.setDimAmount(0F)

                dialogCustomAlert.show()

                val lp = WindowManager.LayoutParams()
                lp.copyFrom(dialogCustomAlert.window?.attributes)
                lp.width = WindowManager.LayoutParams.MATCH_PARENT
                lp.height = WindowManager.LayoutParams.MATCH_PARENT

                dialogCustomAlert.window?.attributes = lp


                val btnLeave = dialogCustomAlert.findViewById<TextView>(R.id.btnLeave) as TextView
                val tvAlertTitle =
                    dialogCustomAlert.findViewById<TextView>(R.id.tvAlertTitle) as TextView
                btnLeave.text = buttonName
                val tvAlertMessage =
                    dialogCustomAlert.findViewById<TextView>(R.id.tvAlertMessage) as TextView
                tvAlertMessage.text = message
                tvAlertTitle.text = context.resources.getString(R.string.no_internet)
                btnLeave.setOnClickListener {
                    dialogCustomAlert.dismiss()
                }
            }
        }

        /**
         * Retries transient network failures with exponential backoff + jitter instead of failing
         * the call on the first [IOException] (AN-15). Retries are restricted to cases that are safe
         * to repeat:
         *  - idempotent methods (GET/HEAD) on any I/O error, and
         *  - any method when the failure means the request never reached the server
         *    (DNS/connect failure), so a non-idempotent POST can't be applied twice.
         * Once [maxRetries] is exhausted the last exception propagates, surfacing the error as before.
         */
        private class RetryInterceptor(
            private val maxRetries: Int = 2,
            private val baseDelayMs: Long = 500L,
        ) : Interceptor {
            @Throws(IOException::class)
            override fun intercept(chain: Interceptor.Chain): Response {
                val request = chain.request()
                var attempt = 0
                while (true) {
                    try {
                        return chain.proceed(request)
                    } catch (e: IOException) {
                        if (attempt >= maxRetries || !isRetryable(request.method, e)) throw e
                        // Exponential backoff (500ms, 1s, ...) with jitter so simultaneous failures
                        // across screens don't all retry in lockstep.
                        val backoff = baseDelayMs shl attempt
                        val jitter = Random.nextLong(backoff / 2 + 1)
                        try {
                            Thread.sleep(backoff + jitter)
                        } catch (ie: InterruptedException) {
                            Thread.currentThread().interrupt()
                            throw e
                        }
                        attempt++
                    }
                }
            }

            private fun isRetryable(method: String, e: IOException): Boolean {
                val idempotent = method.equals("GET", ignoreCase = true) ||
                    method.equals("HEAD", ignoreCase = true)
                return when (e) {
                    // Request never left the device / never reached the server -> safe for any method.
                    is UnknownHostException, is ConnectException -> true
                    // May have partially sent a non-idempotent body -> only retry idempotent methods.
                    is SocketTimeoutException -> idempotent
                    else -> idempotent
                }
            }
        }

        fun getRetrofit(context: Context): Retrofit {
            val builder = OkHttpClient.Builder()
            builder.connectTimeout(1, TimeUnit.MINUTES)
                .writeTimeout(5, TimeUnit.MINUTES)
                .readTimeout(5, TimeUnit.MINUTES)
                // Keep a small pool of idle keep-alive connections so back-to-back requests reuse
                // an existing TCP+TLS connection instead of paying a fresh handshake every time
                // (the previous ConnectionPool(0,...) disabled reuse entirely — slower, more battery).
                .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
                // Transparently retry transient network failures with exponential backoff before
                // they ever reach onFailure/handleException, so a momentary connectivity blip no
                // longer surfaces an error immediately (AN-15). Added first so it wraps the auth
                // interceptor below and each retry re-injects a fresh token/headers.
                .addInterceptor(RetryInterceptor())
                .addInterceptor(object : NetworkUtility.KotlinDemoInterceptor() {
                    @Throws(IOException::class)
                    override fun intercept(chain: Interceptor.Chain): Response {
                        var request = chain.request()

                        val languageCOde: String = when (MaidMatchApp.LANGUAGE_CODE) {
                            Constants.TRADITIONAL_CHINESE_CODE -> Constants.TRADITIONAL_CHINESE_API_CODE
                            Constants.SIMPLIFIED_CHINESE_CODE -> Constants.SIMPLIFIED_CHINESE_API_CODE
                            Constants.INDONESIAN_API_CODE-> Constants.INDONESIAN_BACKEND_CODE
                            else -> MaidMatchApp.LANGUAGE_CODE
                        }

                        // Centralized auth: inject the user token on every MaidMatch API request so
                        // endpoints no longer declare it as a per-method @Header. Gated to the API
                        // host so external uploads (e.g. S3 presigned URLs via uploadImageOnAmazon)
                        // aren't given a bearer token. Uses header() (not addHeader) so the 401-retry
                        // path — where TokenAuthenticator already set the refreshed value — keeps a
                        // single Authorization header instead of duplicating it.
                        val authToken = DataStoreUtils.getToken(context)
                        val isApiHost = request.url.host.endsWith("maidmatch.ai")
                        request = request.newBuilder()
                            .addHeader("device-id", Build.MANUFACTURER)
                            .addHeader("version", BuildConfig.VERSION_NAME)
                            .addHeader("language", languageCOde)
                            .addHeader("time-zone",  TimeZone.getDefault().id)
                            .apply {
                                if (authToken.isNotEmpty() && isApiHost) {
                                    header("Authorization", authToken)
                                }
                            }
                            .build()
                        // Headers include the Authorization bearer token — only ever log them in
                        // debug builds so tokens/PII never reach release logcat (AN-5).
                        if (BuildConfig.DEBUG) Log.d("Headers", request.headers.toString())

                        // Staging only: surface the Authorization token under a dedicated tag so a
                        // backend developer can grab it from logcat (`adb logcat -s AuthToken`).
                        // Gated to the staging flavor via HOST_TYPE so production logcat never
                        // exposes tokens, independent of debug/release.
                        if (BuildConfig.HOST_TYPE == "staging" && authToken.isNotEmpty() && isApiHost) {
                            Log.d("AuthToken", authToken)
                        }

                        val response = chain.proceed(request)
                        if (BuildConfig.DEBUG) Log.d("Response Headers", response.headers.toString())

                        if (response.header("maintenance_mode", "false") == "1" &&
                            MaidMatchApp.currentActivity != null
                        ) {
                            MaidMatchApp.currentActivity?.runOnUiThread {
                                MaidMatchApp.currentActivity?.showMaintenanceMode(
                                    context.getString(R.string.under_maintenance)
                                )
                            }
                        } else if (response.header("force_update", "false") == "1" ||
                            response.header("soft_update", "false") == "1"
                        ) {
                            if (response.header("force_update", "false") == "1") {
                                MaidMatchApp.currentActivity?.showForceUpdate(
                                    context.getString(R.string.soft_update_msg)
                                )
                            } else if (response.header("soft_update", "false") == "1" &&
                                !MaidMatchApp.softUpdateDisable
                            ) {
                                MaidMatchApp.currentActivity?.showSoftUpdate()
                            }
                        }
                        return response
                    }
                })

            val httpLoggingInterceptor = HttpLoggingInterceptor()
            // Redact secrets even in the debug body logs, so a captured logcat never exposes them.
            httpLoggingInterceptor.redactHeader("Authorization")
            httpLoggingInterceptor.redactHeader("token")
            // Never log request/response bodies (which include auth tokens) in release builds.
            httpLoggingInterceptor.level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            builder.addInterceptor(httpLoggingInterceptor)

            // Transparently refresh the auth token on HTTP 401 and retry the request, instead of each
            // screen detecting 401 and calling getRefreshToken() itself.
            builder.authenticator(TokenAuthenticator(context.applicationContext))

            val okHttpClient = builder.build()

            val contentType = "application/json".toMediaType()

            return Retrofit.Builder()
                .client(okHttpClient)
                .baseUrl(Constants.BASE_URL)
                .addConverterFactory(JsonUtil.instance.asConverterFactory(contentType)).build()
        }


        /*==============================Compress Image==================================================*/

        /*This method  is use to compress or reduce size of image*/
        fun compressImage(imageUri: String, context: Context): Bitmap {

            val filePath = getRealPathFromURI(imageUri, context)
            var scaledBitmap: Bitmap? = null

            val options = BitmapFactory.Options()

            //      by setting this field as true, the actual bitmap pixels are not loaded in the memory. Just the bounds are loaded. If
            //      you try the use the bitmap here, you will get null.
            options.inJustDecodeBounds = true
            var bmp = BitmapFactory.decodeFile(filePath, options)

            var actualHeight = options.outHeight
            var actualWidth = options.outWidth

            //      max Height and width values of the compressed image is taken as 816x612

            val maxHeight = 816.0f
            val maxWidth = 612.0f
            var imgRatio = (actualWidth / actualHeight).toFloat()
            val maxRatio = maxWidth / maxHeight

            //      width and height values are set maintaining the aspect ratio of the image

            if (actualHeight > maxHeight || actualWidth > maxWidth) {
                if (imgRatio < maxRatio) {
                    imgRatio = maxHeight / actualHeight
                    actualWidth = (imgRatio * actualWidth).toInt()
                    actualHeight = maxHeight.toInt()
                } else if (imgRatio > maxRatio) {
                    imgRatio = maxWidth / actualWidth
                    actualHeight = (imgRatio * actualHeight).toInt()
                    actualWidth = maxWidth.toInt()
                } else {
                    actualHeight = maxHeight.toInt()
                    actualWidth = maxWidth.toInt()

                }
            }

            //      setting inSampleSize value allows to load a scaled down version of the original image

            options.inSampleSize = calculateInSampleSize(options, actualWidth, actualHeight)

            //      inJustDecodeBounds set to false to load the actual bitmap
            options.inJustDecodeBounds = false

            options.inTempStorage = ByteArray(16 * 1024)

            try {
                // load the bitmap from its path
                bmp = BitmapFactory.decodeFile(filePath, options)
            } catch (exception: OutOfMemoryError) {
                exception.reportNonFatal()
            }

            try {
                scaledBitmap =
                    createBitmap(actualWidth, actualHeight)
            } catch (exception: OutOfMemoryError) {
                exception.reportNonFatal()
            }

            val ratioX = actualWidth / options.outWidth.toFloat()
            val ratioY = actualHeight / options.outHeight.toFloat()
            val middleX = actualWidth / 2.0f
            val middleY = actualHeight / 2.0f

            val scaleMatrix = Matrix()
            scaleMatrix.setScale(ratioX, ratioY, middleX, middleY)

            val canvas = Canvas(scaledBitmap!!)
            canvas.setMatrix(scaleMatrix)
            canvas.drawBitmap(
                bmp,
                middleX - bmp.width / 2,
                middleY - bmp.height / 2,
                Paint(Paint.FILTER_BITMAP_FLAG)
            )

            //      check the rotation of the image and display it properly
            val exif: ExifInterface
            try {
                exif = ExifInterface(filePath.toString())

                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, 0
                )
                Log.d("EXIF", "Exif: $orientation")
                val matrix = Matrix()
                when (orientation) {
                    6 -> {
                        matrix.postRotate(90f)
                        Log.d("EXIF", "Exif: $orientation")
                    }
                    3 -> {
                        matrix.postRotate(180f)
                        Log.d("EXIF", "Exif: $orientation")
                    }
                    8 -> {
                        matrix.postRotate(270f)
                        Log.d("EXIF", "Exif: $orientation")
                    }
                }
                scaledBitmap = Bitmap.createBitmap(
                    scaledBitmap, 0, 0,
                    scaledBitmap.width, scaledBitmap.height, matrix,
                    true
                )
            } catch (e: IOException) {
                e.reportNonFatal()
            }

            val out: FileOutputStream?
            val filename = getFilename()
            try {
                out = FileOutputStream(filename)

                // write the compressed bitmap at the destination specified by filename.
                scaledBitmap?.compress(Bitmap.CompressFormat.JPEG, 100, out)

            } catch (e: FileNotFoundException) {
                e.reportNonFatal()
            }

            return scaledBitmap!!

        }


        private fun getRealPathFromURI(contentURI: String, context: Context): String? {
            val contentUri: Uri = contentURI.toUri()
            val projection = arrayOf(MediaStore.Images.Media.DATA)

            return context.contentResolver.query(contentUri, projection, null, null, null)?.use { cursor ->
                val columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                if (cursor.moveToFirst()) {
                    cursor.getString(columnIndex)
                } else {
                    null
                }
            } ?: contentUri.path // fallback if cursor is null
        }

        private fun calculateInSampleSize(
            options: BitmapFactory.Options,
            reqWidth: Int,
            reqHeight: Int
        ): Int {
            val height = options.outHeight
            val width = options.outWidth
            var inSampleSize = 1

            if (height > reqHeight || width > reqWidth) {
                val heightRatio = (height.toFloat() / reqHeight.toFloat()).roundToInt()
                val widthRatio = (width.toFloat() / reqWidth.toFloat()).roundToInt()
                inSampleSize = if (heightRatio < widthRatio) heightRatio else widthRatio
            }
            val totalPixels = (width * height).toFloat()
            val totalReqPixelsCap = (reqWidth * reqHeight * 2).toFloat()
            while (totalPixels / (inSampleSize * inSampleSize) > totalReqPixelsCap) {
                inSampleSize++
            }

            return inSampleSize
        }

        private fun getFilename(): String {
            val file =
                File(
                    Environment.getExternalStorageDirectory().path,
                    Constants.IMAGE_DIRECTORY_NAME
                )
            if (!file.exists()) {
                file.mkdirs()
            }
            return file.absolutePath + "/" + System.currentTimeMillis() + ".jpg"
        }

        // Method to save an bitmap to a file
        fun bitmapToFile(bitmap: Bitmap, context: Context): File {
            // Get the context wrapper
            val wrapper = ContextWrapper(context)

            // Initialize a new file instance to save bitmap object
            var file = wrapper.getDir("Images", Context.MODE_PRIVATE)
            file = File(file, "${UUID.randomUUID()}.jpg")

            try {
                // Compress the bitmap and save in jpg format
                val stream: OutputStream = FileOutputStream(file)
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
                stream.flush()
                stream.close()
            } catch (e: IOException) {
                e.reportNonFatal()
            }

            // Return the saved bitmap uri
            return file
        }

        fun getImageKeyForAmazon(
            file: File,
            context: Context
        ): String {
            val uuid = UUID.randomUUID().toString()
            val timeStamp = Calendar.getInstance().timeInMillis.toString()
            val fileName = "${context.getString(R.string.app_name)}_${uuid}_$timeStamp${file.name}"
            return fileName.replace(" ", "")
        }

        @JvmStatic
        fun sendNotification(
            title: String?,
            remoteMessage: RemoteMessage,
            data: Map<String, String>,
            context: Context) {
            val channelId = context.getString(R.string.default_notification_channel_id)
            val type = data["type"]?.trim() ?: ""

            when (type) {
                // 🟡 DIRECT ROUTE VIA MAINACTIVITY
                "reschedule_request_send_by_worker",
                "qr_scanned_interview" -> {
                    context.startActivity(
                        Intent(context, MainActivity::class.java).apply {
                            putExtra("type", type)
                            putExtra("dictionary", data["dictionary"])
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                    )
                }

                // 🔔 NORMAL PUSH NOTIFICATION
                else  -> {
                    if(DataStoreUtils.getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN,context)){
                        val intent = Intent(context, MainActivity::class.java).apply {
                            putExtra("type", type)
                            putExtra("dictionary", data["dictionary"])
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }

                        val pendingIntent = PendingIntent.getActivity(
                            context,
                            System.currentTimeMillis().toInt(),
                            intent,
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                        )

                        val defaultSoundUri =
                            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                        // Data-only FCM messages carry no `notification` payload, so the title/body
                        // must be resolved from the `data` map; otherwise the notification would post
                        // with just the app name and an empty body (content silently dropped).
                        val notificationTitle = title?.takeIf { it.isNotBlank() }
                            ?: data["title"]?.takeIf { it.isNotBlank() }
                            ?: context.getString(R.string.app_name)
                        val notificationBody = remoteMessage.notification?.body?.takeIf { it.isNotBlank() }
                            ?: data["body"]?.takeIf { it.isNotBlank() }
                            ?: data["message"]?.takeIf { it.isNotBlank() }
                            ?: ""

                        val notification = NotificationCompat.Builder(context, channelId)
                            .setSmallIcon(R.drawable.ic_stat_notification_tray)
                            .setColor(ContextCompat.getColor(context, R.color._009AFA))
                            .setContentTitle(notificationTitle)
                            .setContentText(notificationBody)
                            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationBody))
                            .setAutoCancel(true)
                            .setSound(defaultSoundUri)
                            .setContentIntent(pendingIntent)
                            .build()

                        val notificationManager =
                            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
                        if(type == "worker_branch_checkout") {
                            //  removeAllNotifications(context)
                            context.stopService(Intent(context, CheckInTimerService::class.java))
                            context.startActivity(
                                Intent(context, CheckInActivity::class.java).apply {
                                    putExtra(Constants.INTENT_KEY_DATA_TWO, true)
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                                }
                            )
                        }
                    }

                }
            }
        }

        @JvmStatic
        fun setZeroBeforeNumber(value: Int): String {
            return String.format(Locale.US, "%02d", value)
        }


        inline fun <reified T> stringToObject(json: String): T {
            return Json.decodeFromString(json)
        }

        private fun removeLastComma(value: String): String {
            return if (value.length >= 2) {
                value.dropLast(2)
            } else {
                ""
            }
        }

        fun getCommaSeparatedName(list: ArrayList<RolesResponse>): String {
            var name = ""
            for (item in list) {
                if (item.isSelect) {
                    var pipeName = item.name
                    if (pipeName.contains("|")) {
                        pipeName = pipeName.replace("|", "")
                    }
                    name = "$name$pipeName, "
                }
            }
            return removeLastComma(name)
        }
        fun getLineSeparatedName(list: ArrayList<RolesResponse>): String {
            val nameBuilder = StringBuilder()
            for (item in list) {
                if (item.isSelect) {
                    val cleanName = item.name.replace("|", "")
                    nameBuilder.append(cleanName).append("\n")
                }
            }
            return nameBuilder.toString().trimEnd() // remove trailing newline
        }

        fun getCommaSeparatedNameNoTitleServer(list: ArrayList<RolesResponse>): String {
            var name = ""
            for (item in list) {
                if (item.isSelect) {
                    var pipeName = item.name
                    if (pipeName.contains("|")) {
                        pipeName = pipeName.split("|")[0]
                    }
                    name = "$name$pipeName, "
                }
            }
            return removeLastComma(name)
        }


        fun getCommaSeparatedNameWithoutSubTitle(list: ArrayList<RolesResponse>): String {
            var name = ""
            for (item in list) {
                var pipeName = item.name
                if (pipeName.contains("|")) {
                    pipeName = pipeName.split("|")[0]
                }
                name = "$name$pipeName, "
            }
            return removeLastComma(name)
        }

        fun getNamesServer(list: List<MyItem>): String {
            var name = ""
            for (item in list) {
                var pipeName = item.name
                if (pipeName!!.contains("|")) {
                    pipeName = pipeName.replace("|", "")
                }
                name = "$name$pipeName, "
            }
            return removeLastComma(name)
        }

        fun getCommaSeparatedId(list: ArrayList<RolesResponse>): String {
            var id = ""
            for (item in list) {
                if (item.isSelect) {
                    id = id + item.id + ","
                }
            }
            if (id.isNotEmpty()) {
                id = id.dropLast(1)
            }
            return id
        }

        fun getNamesFromIds(
            ids: String,
            list: ArrayList<RolesResponse>
        ): String {
            val idsArray = ids.split(",")
            var name = ""
            resetListSelection(list)
            for (role in list) {
                for (item in idsArray) {
                    if (item.isNotEmpty() && item.toInt() == role.id) {
                        role.isSelect = true
                        val pipeName = role.name
//                        if (pipeName.contains("|")) {
//                            pipeName = pipeName.replace("|", "")
//                        }
                        name = "$name$pipeName, "
                    }
                }
            }
            if (name.isNotEmpty()) {
                name = name.substring(0, name.length - 2)
            }
            return name

        }

        fun getIdsList(
            ids: String?
        ): ArrayList<Int> {
            val idsList: ArrayList<Int> = arrayListOf()
            if (!ids.isNullOrEmpty()) {
                val idsArray = ids.split(",")
                for (item in idsArray) {

                        idsList.add(item.toInt())

                }
            }
            return idsList

        }

        fun getIdsString(
            ids: List<Int>
        ): String {
            var idsString = ""
            val idsList: List<Int> = ids
            for (item in idsList) {
                idsString = "$idsString$item,"
            }
            if (idsString.isNotEmpty()) {
                idsString = idsString.substring(0, idsString.length - 1)
            }
            return idsString
        }

        fun getNameFromIdsList(
            ids: String,
            chips: ArrayList<RolesResponse>,
            list: ArrayList<RolesResponse>,
            key: String
        ): ArrayList<RolesResponse> {
            val idsArray = ids.split(",")
            for (value in idsArray) {
                for (role in list) {
                    if (value.toInt() == role.id) {
                        val item = RolesResponse()
                        item.selectedValue = key
                        item.selectedId = role.id
                        val pipeName = if (role.name.contains("|")) {
                            role.name.replace("|", " ")
                        } else {
                            role.name
                        }
                        item.name = pipeName
                        chips.add(item)
                    }
                }
            }
            return chips

        }

        fun getNamesFromIdsString(
            context: Context,
            ids: String,
            list: ArrayList<RolesResponse>,
            relativeLayout: RelativeLayout,
            textView: TextView
        ) {
            val idsArray = ids.split(",")
            var name = ""
            resetListSelection(list)

            for (role in list) {
                for (items in idsArray) {
                    if (items.toInt() == role.id) {
                        role.isSelect = true
                        var pipeName = role.name
                        if (pipeName.contains("|")) {
                            pipeName = pipeName.replace("|", "")
                        }
                        name = "$name$pipeName, "
                        relativeLayout.setBackgroundRes(R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp)
                    }
                }
            }
            if (name.isNotEmpty()) {
                name = name.substring(0, name.length - 2)
            }
            textView.text = name
        }

        fun markSelectedListItem(list: ArrayList<RolesResponse>, ids: ArrayList<Int>) {
            for (id in ids) {
                for (item in list) {
                    if (id == item.id) {
                        item.isSelect = true
                    }
                }
            }
        }

        fun showSelected(
            textView: TextView,
            value: String,
            backgroundPositive: Int,
            relativeLayout: RelativeLayout
        ) {
            textView.text = value
            relativeLayout.setBackgroundResource(backgroundPositive)
        }

        fun validateSelection(
            list: ArrayList<RolesResponse>,
            view: RelativeLayout,
            tvSpecificError: TextView,
            tvNextError: TextView,
            isFromNextButton: Boolean,
            backgroundPositive: Int,
            backgroundNegative: Int
        ): Boolean {

            val result = list.any { it.isSelect }

            if (result) {

                tvSpecificError.visibility = View.GONE
                if (isFromNextButton) {
                    tvNextError.visibility = View.GONE
                }

                // Always set positive background when selection is valid
                view.setBackgroundResource(backgroundPositive)

            } else {

                view.setBackgroundResource(backgroundNegative)

                if (isFromNextButton) {
                    tvNextError.visibility = View.VISIBLE
                    tvSpecificError.visibility = View.VISIBLE
                } else {
                    tvSpecificError.visibility = View.GONE
                }
            }

            return result
        }

        fun validateEditText(
            view: EditText,
            tvSpecificError: TextView,
            tvNextError: TextView,
            isFromNextButton: Boolean,
            backgroundPositive: Int,
            backgroundNegative: Int
        ): Boolean {
            var result = false

            if (StringUtility.validateString(view.text.toString())) {
                result = true
            }

            if (result) {
                view.setBackgroundResource(backgroundPositive)
                tvSpecificError.visibility = View.GONE
                if (isFromNextButton) {
                    tvNextError.visibility = View.GONE
                }
            } else {
                view.setBackgroundResource(backgroundNegative)
                tvSpecificError.visibility = View.VISIBLE
                if (isFromNextButton) {
                    tvNextError.visibility = View.VISIBLE
                }
            }
            return result
        }

        fun resetListSelection(list: List<BaseModel>) {
            for (mObject in list) {
                mObject.isSelect = false
            }
        }

        fun getIdsFromList(list: List<RolesResponse>, filterSelected: Boolean): ArrayList<Int> {
            val idsList: ArrayList<Int> = arrayListOf()
            for (mObject in list) {
                if (filterSelected) {
                    if (mObject.isSelect) {
                        idsList.add(mObject.id)
                    }
                } else {
                    idsList.add(mObject.id)
                  //  idsList.add(mObject.id)
                }

            }
            return idsList
        }

        fun isCook(skill: List<RolesResponse>): Boolean {
            val isCook = false
            for (item in skill) {
                if (item.isSelect && item.id == 10) {
                    return true
                }
            }
            return isCook
        }
        fun isChildCare(skill: List<RolesResponse>): Boolean {
            var isChildCare = false
            for (item in skill) {
                if (item.isSelect && (item.id == 1 || item.id ==2 || item.id==3)) {
                    isChildCare = true
                    break
                }
            }
            return isChildCare
        }
        fun isElderlyCare(skill: List<RolesResponse>): Boolean {
            var isElderlyCare = false
            for (item in skill) {
                if (item.isSelect && (item.id == 5)) {
                    isElderlyCare = true
                    break
                }
            }
            return isElderlyCare
        }
        fun resetListNoPreferenceSelection(list: List<RolesResponse>) {
            for (mObject in list) {
                if (mObject.id != 0) {
                    mObject.isSelect = false
                }
            }
        }

        fun setUpNextButton(
            button: Button,
            buttonName: String,
            textView: TextView,
            errorMessage: String
        ) {
            button.text = buttonName
            textView.text = errorMessage
        }

        fun setUpTwoButton(
            button1: Button,
            buttonName1: String,
            button2: Button,
            buttonName2: String,
            textView: TextView,
            errorMessage: String
        ) {
            button1.text = buttonName1
            button2.text = buttonName2
            textView.text = errorMessage
        }

        @JvmStatic
        fun getFirstTimeRun(context: Context): Int {
            val sp: SharedPreferences = context.getSharedPreferences("MYAPP", 0)
            val lastVersionCode = sp.getInt("FIRSTTIMERUN", -1)
            return lastVersionCode
        }

        @JvmStatic
        fun putFirstTimeRun(context: Context, value: Int) {
            val sp: SharedPreferences = context.getSharedPreferences("MYAPP", 0)
            sp.edit { putInt("FIRSTTIMERUN", value) }
        }

        @JvmStatic
        fun getFirstTimeInstall(context: Context): Int {
            val sp: SharedPreferences = context.getSharedPreferences("MYAPP", 0)
            val result: Int
            val currentVersionCode: Int = BuildConfig.VERSION_CODE
            val lastVersionCode = sp.getInt("FIRSTINSTALL", -1)
            result =
                if (lastVersionCode == -1) 0 else if (lastVersionCode == currentVersionCode) 1 else 2
            sp.edit { putInt("FIRSTINSTALL", currentVersionCode) }
            return result
        }

        @JvmStatic
        fun updateSp(context: Context) {
            val sp: SharedPreferences = context.getSharedPreferences("MYAPP", 0)
            sp.edit { putInt("MYAPP", 2) }
        }

        fun getAppName(): String {
            return "_" + BuildConfig.APPLICATION_ID
        }


        fun removeAllNotifications(context: Context) {
            val nMgr =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nMgr.cancelAll()
        }

        @SuppressLint("DiscouragedApi")
        fun rearrangeDatePickerOrder(datePicker: DatePicker?) {
            try {
                val day = datePicker?.findViewById<View>(
                    Resources.getSystem().getIdentifier("day", "id", "android")
                )
                val month = datePicker?.findViewById<View>(
                    Resources.getSystem().getIdentifier("month", "id", "android")
                )
                val year = datePicker?.findViewById<View>(
                    Resources.getSystem().getIdentifier("year", "id", "android")
                )
                val parent = day?.parent as? ViewGroup
                parent?.removeAllViews()
                parent?.apply {
                    addView(day)
                    addView(month)
                    addView(year)
                }
            } catch (e: Exception) {
                Log.w("DatePicker", "Could not rearrange fields: ${e.message}")
            }
        }

    }
}
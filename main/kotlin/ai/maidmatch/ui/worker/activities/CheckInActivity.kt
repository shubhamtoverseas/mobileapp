package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityCheckInBinding
import ai.maidmatch.models.CheckInResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.utils.CheckInTimerService
import ai.maidmatch.utils.observeResource
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.CHECKIN_END_TIME
import ai.maidmatch.`object`.Constants.CHECK_IN_EVENT
import ai.maidmatch.`object`.Constants.CHECK_IN_ID
import ai.maidmatch.`object`.Constants.CHECK_IN_QR_ID
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_TOTAL_DURATION
import ai.maidmatch.`object`.Constants.WARNING_SHOWN
import ai.maidmatch.`object`.Constants.WARNING_TIME
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Log
import android.view.View
import android.view.Window
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatDialog
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import io.socket.client.Ack
import io.socket.client.Socket
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone


@AndroidEntryPoint
class CheckInActivity : BaseActivity() {

    lateinit var binding: ActivityCheckInBinding
    private var countDownTimer: CountDownTimer? = null
    private var warningShown = false
    lateinit var viewModel: ApiViewModel
    private var checkInData: CheckInResponse? = null
    private var timerJob: Job? = null
    private var totalDuration: Long = 0L
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent?.hasExtra(Constants.INTENT_KEY_DATA_TWO) == true) {
            val  isAdminCheckOut = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO,false)
            if(isAdminCheckOut){
            //    Toast.makeText(this,"You are checked out.", Toast.LENGTH_LONG).show()
                onCheckOutSuccess()
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_check_in)
        FontManager.applyLocalizedFont(binding.root,this)
        init()
    //  onCheckOutSuccess()
        setUpToolBar()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
           onBackPressEvents()
        }
    }

    private fun onBackPressEvents() {
        finish()
    }

    fun init(){
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        warningShown = DataStoreUtils.getBooleanDataFromPreferences(WARNING_SHOWN, this)

            // Activity opened from notification / service
            restoreCheckInDataFromStorage()
            startOrResumeCoroutineTimer()

    }
    override fun onResume() {
        super.onResume()
        if( binding.txtTimerValue.text.toString()=="00:00"){
            onCheckOutSuccess()
        }
    }
    private fun setUpToolBar() {
        binding.toolBar.tvTitle.text = resources.getText(R.string.check_in)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)

    }


    private fun checkInOrOut(id: Int, qrId:Int, branchId:Int) {
        val obj2 = JSONObject()
        obj2.put(CHECK_IN_ID,id)
        obj2.put(CHECK_IN_QR_ID, qrId)
        obj2.put("branch_id", branchId)

        mSocket?.emit(
            CHECK_IN_EVENT,
            obj2,
            Ack { args: Array<Any> ->
                if (args.isNotEmpty() && args[0] is JSONObject) {
                    val response = args[0] as JSONObject
                    val success = response.optBoolean("success", false)
                    val message = response.optString("message")

                    if (success) {
                        Log.d("SocketIO", "✅ Joined room successfully")
                    } else {
                        Log.e("SocketIO", "❌ Join room failed: $message")
                    }
                } else {
                    Log.e("SocketIO", "❌ Invalid ACK from join_room")
                }
            }
        )
    }


    private fun restoreCheckInDataFromStorage() {

        val agencyName = DataStoreUtils.getStringDataFromPreferences(
            Constants.CHECKIN_AGENCY_NAME,
            this
        )
        val branchName = DataStoreUtils.getStringDataFromPreferences(
            Constants.CHECKIN_BRANCH_NAME,
            this
        )
        val address = DataStoreUtils.getStringDataFromPreferences(
            Constants.CHECKIN_BRANCH_ADDRESS,
            this
        )

        binding.txtOfficeName.text = agencyName.ifEmpty { "" }
        binding.txtOfficeAddress.text = branchName.ifEmpty { "" } +"\n"+address.ifEmpty { "" }

    }
    private fun startOrResumeCoroutineTimer() {

        val endTime = DataStoreUtils
            .getLongDataFromPreferences(CHECKIN_END_TIME, this)

        if (endTime <= 0L)
        {
            finish()
            return
        }

        totalDuration = DataStoreUtils
            .getLongDataFromPreferences(PREFERENCE_KEY_TOTAL_DURATION, this)

        if (totalDuration <= 0L) {
            totalDuration = endTime - System.currentTimeMillis()
            DataStoreUtils.putLongDataInPreferences(
                PREFERENCE_KEY_TOTAL_DURATION,
                totalDuration,
                this
            )
        }

        binding.circularProgress.max = 100

        timerJob?.cancel()

        timerJob = lifecycleScope.launch {

            while (isActive) {

                val remaining = endTime - System.currentTimeMillis()

                if (remaining <= 0L) {
                    binding.circularProgress.progress = 100
                    checkOutAPI()
                    break
                }

                // Update timer text
                binding.txtTimerValue.text = formatMillis(remaining)

                // Calculate percentage progress
                val progressPercent =
                    ((totalDuration - remaining) * 100 / totalDuration)
                        .coerceIn(0, 100)

                binding.circularProgress.progress =
                    progressPercent.toInt()

                // Show warning only once
                if (remaining <= WARNING_TIME && !warningShown) {
                    warningShown = true
                    DataStoreUtils.putBooleanDataInPreferences(
                        WARNING_SHOWN,
                        true,
                        this@CheckInActivity
                    )
                    last10MinDialog()
                }

                delay(1000)

            }
        }
    }
    fun checkOutAPI(){
        val checkInId = DataStoreUtils.getIntDataFromPreferences(CHECK_IN_ID, this)
        val qrId = DataStoreUtils.getIntDataFromPreferences(CHECK_IN_QR_ID, this)
        val branchId = DataStoreUtils.getIntDataFromPreferences(Constants.CHECK_IN_BRANCH_ID, this)
        checkInOrOut(checkInId, qrId,branchId)
        val request = RequestBuilder().apply {
            checkId = checkInId
            this.qrId = qrId
        }

        viewModel.postCheckOut(this, request).observeResource(this, onError = {
            if(it.data?.message =="Check-in record not found"){
                disconnectSocket()
                onCheckOutSuccess()
            }
            processError(it.errorMessage, it.exception, it.statusCode)
        }) {
            if (it.data?.status == true) {

                disconnectSocket()
                onCheckOutSuccess()
            } else {
                onInfo(it.data?.message ?: "Checkout failed")
            }
        }
    }
    private fun disconnectSocket() {
        mSocket?.off()
        mSocket?.off(Socket.EVENT_CONNECT)
        mSocket?.off(Socket.EVENT_CONNECT_ERROR)
        mSocket?.io()?.off(io.socket.client.Manager.EVENT_RECONNECT)
        mSocket?.let {
            it.off()
            if (it.connected()) it.disconnect()
        }
        mSocket = null
    }
    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnCheckOut -> {
                yesNoOnInfo(
                    "",
                    resources.getString(R.string.are_you_sure),
                    resources.getString(R.string.no),
                    resources.getString(R.string.yes),
                    this,
                    1003
                )
            }
            R.id.btnBack -> {
               onBackPressEvents()
            }
            R.id.ivBack -> {
                onBackPressEvents()
            }
        }
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag ==1003) {
            checkOutAPI()
        }
    }


    private fun last10MinDialog(){
        if (dialog.isShowing) return

        dialog = AppCompatDialog(
            this,
            android.R.style.Theme_Black_NoTitleBar_Fullscreen
        )

        dialog.requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
        dialog.setCancelable(false)
        dialog.setContentView(R.layout.activity_confirm_check_in)

        dialog.findViewById<TextView>(R.id.btnContinue)?.setOnClickListener {
            if (isFinishing || isDestroyed) return@setOnClickListener

            val checkInId = DataStoreUtils.getIntDataFromPreferences(
                CHECK_IN_ID,
                this
            )
            val qrId = DataStoreUtils.getIntDataFromPreferences(
                CHECK_IN_QR_ID,
                this
            )
            if (checkInId <= 0 || qrId <= 0) {
                onInfo("Unable to extend check-in. Please try again.")
                return@setOnClickListener
            }
            val request = RequestBuilder().apply {
                checkId = checkInId
                this.qrId = qrId
            }
            viewModel.postCheckInConfirm(this@CheckInActivity, request)
                .observeResource(this) {
                    if (it.data?.status == true) {
                        dialog.dismiss() // dismiss ONLY after success
                        checkInData = it.data.dataObject!!
                        warningShown = false
                        stopCheckInService(this@CheckInActivity)
                        // extendCheckInByOneHour()
                    } else {
                        onInfo(it.data?.message ?: "Unable to extend")
                    }
                }
        }
        dialog.findViewById<TextView>(R.id.skip_for_no)?.setOnClickListener {
            if (isFinishing || isDestroyed) return@setOnClickListener
                dialog.dismiss()
                checkOutAPI()
        }
        dialog.show()
    }
    fun parseUtcToMillis(dateStr: String): Long {
        return try {
            val cleaned = dateStr.replace(
                Regex("\\.\\d{6}Z$"),
                "Z"
            )

            val sdf = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                Locale.US
            )
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(cleaned)?.time ?: 0L

        } catch (e: Exception) {
            Log.e("DATE_PARSE", "Failed to parse: $dateStr", e)
            0L
        }
    }

    private fun onCheckOutSuccess() {
        if(dialog.isShowing){
            dialog.dismiss()
        }

        // 🔴 Stop foreground service
        stopCheckInService(this)
        disconnectSocket()
        // 🧹 Clear stored timer data
        DataStoreUtils.putLongDataInPreferences(CHECKIN_END_TIME, 0, this)
        DataStoreUtils.putBooleanDataInPreferences(WARNING_SHOWN, false, this)
//        val intent = Intent(this@CheckInActivity, HomeActivity::class.java).apply {
//            putExtra(Constants.INTENT_KEY_DATA_TWO, true)
//            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
//        }
//        startActivity(intent)
        finish()

    }
    fun stopCheckInService(context: Context) {


        if(checkInData!=null){

            val validUntil = checkInData?.validUntil
            if (validUntil==null) {
                Log.e("CHECK_IN", "valid_until missing from API")
                onInfo("Check-in time invalid. Please try again.")
                return
            }
            val endTime = parseUtcToMillis(validUntil)

            if (endTime <= System.currentTimeMillis()) {
                Log.e("CHECK_IN", "Expired: validUntil=$validUntil endTime=$endTime")
                onInfo("Check-in time expired. Please try again.")
                return
            }
            // ✅ SAVE ONLY IF VALID

            DataStoreUtils.putLongDataInPreferences(CHECKIN_END_TIME, endTime, this@CheckInActivity)
            DataStoreUtils.putBooleanDataInPreferences(WARNING_SHOWN, false, this@CheckInActivity)
            val duration = endTime - System.currentTimeMillis()

            DataStoreUtils.putLongDataInPreferences(
                PREFERENCE_KEY_TOTAL_DURATION,
                duration,
                this
            )
            ContextCompat.startForegroundService(this@CheckInActivity, Intent(this@CheckInActivity, CheckInTimerService::class.java))
            startOrResumeCoroutineTimer()
        }
        else{
            val intent = Intent(context, CheckInTimerService::class.java)
            context.stopService(intent)
            countDownTimer?.cancel()
        }
    }
    override fun onDestroy() {
        Log.d("CHECK_IN", "onDestroy")
        countDownTimer?.cancel()
        timerJob?.cancel()
        disconnectSocket()
        super.onDestroy()

    }
}

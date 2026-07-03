package ai.maidmatch.ui.worker
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityVisaExpiryDateBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.DateWheelPicker
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import java.util.Calendar

@AndroidEntryPoint
class VisaExpiryDateActivity : BaseActivity() {

    lateinit var binding: ActivityVisaExpiryDateBinding
    var requestBuilder = ProfileRequest()
    lateinit var viewModel: ApiViewModel
    private lateinit var datePickerDialog: AlertDialog
    private lateinit var datePickerDialogBuilder: AlertDialog.Builder
    private var dateValue = ""
    val yes = 0
    val no = 1
    var isSelect = false
    private var fromVisaOnly = false
    private var dobValuePicker = ""
    private var isActiveContract = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_visa_expiry_date)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility = View.GONE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            requestBuilder = intent.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            fromVisaOnly = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
            binding.txtTitle.visibility = View.GONE
            binding.card1.visibility = View.GONE
            isSelect =false
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)) {
            isActiveContract = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TEN, false)
        }
        binding.textView.text = getString(R.string.visa_expire_date)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        setDataUI()
    }

    private fun setDataUI() {
        if (requestBuilder.visa_expiry_date!=null && requestBuilder.visa_expiry_date!!.isNotEmpty()) {
            dateValue =requestBuilder.visa_expiry_date!!
            requestBuilder.experience?.get(0)?.visa_expiry_date = dateValue
            binding.edtDate.setText(
                DateTimeUtils.getDateFromUTCString(dateValue, Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.DATE_FORMAT_dd_MM_yyyy))
            binding.edtDate.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            if (requestBuilder.exceptReleasedEarly != null) {
                requestBuilder.experience?.get(0)?.exceptReleasedEarly = requestBuilder.exceptReleasedEarly
                if (requestBuilder.exceptReleasedEarly == 1) {
                    isSelect = true
                    select(yes)
                } else {
                    isSelect = false
                    select(no)
                }
            }else{
                isSelect = false
                select(no)
            }
        }
        else{
            isSelect = false
            select(no)
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.edtDate -> {
                openDatePickerDialog()
            }
            R.id.txtYes -> {
                isSelect = true
                select(yes)
            }
            R.id.txtNo -> {
                isSelect = false
                select(no)
            }
            R.id.btnContinue -> {
                if (dateValue.isNotEmpty()) {
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        val experienceRequest = ProfileRequest()
                        if (isSelect) {
                            experienceRequest.exceptReleasedEarly = 1
                            experienceRequest.contract_status = requestBuilder.contract_status
                            experienceRequest.contract_end_date = requestBuilder.contract_end_date
                            experienceRequest.earlyReleaseDate = requestBuilder.earlyReleaseDate
                            val selectedDate = DateTimeUtils.getDateFromUTCString(
                                binding.edtDate.text.toString(),
                                Constants.DATE_FORMAT_dd_MM_yyyy,
                                Constants.DATE_FORMAT_yyyy_mm_dd
                            )
                            experienceRequest.visa_expiry_date = selectedDate
                            if (isActiveContract) {
                                requestBuilder.visa_expiry_date = selectedDate
                                requestBuilder.exceptReleasedEarly = 1
                            }
                            // ✅ Use only resultLauncher, no manual start
                            resultLauncher.launch(
                                Intent(
                                    this@VisaExpiryDateActivity,
                                    ContractEndDateActivity::class.java
                                ).apply {
                                    withSerialized(
                                        Constants.INTENT_KEY_DATA,
                                        if (isActiveContract) requestBuilder else experienceRequest
                                    )
                                    putExtra(Constants.INTENT_KEY_DATA_TWO, "Release")
                                    putExtra(Constants.INTENT_KEY_DATA_TEN, isActiveContract)
                                }
                            )
                        }
                        else {
                            val experienceRequest = ProfileRequest()
                            experienceRequest.exceptReleasedEarly = 0
                            experienceRequest.earlyReleaseDate = null
                            experienceRequest.contract_status = requestBuilder.contract_status
                            experienceRequest.contract_end_date = requestBuilder.contract_end_date
                            experienceRequest.visa_expiry_date = DateTimeUtils.getDateFromUTCString(
                                binding.edtDate.text.toString(),
                                Constants.DATE_FORMAT_dd_MM_yyyy, Constants.DATE_FORMAT_yyyy_mm_dd
                            )
                            if (isActiveContract) {
                                requestBuilder.visa_expiry_date = DateTimeUtils.getDateFromUTCString(
                                    binding.edtDate.text.toString(),
                                    Constants.DATE_FORMAT_dd_MM_yyyy, Constants.DATE_FORMAT_yyyy_mm_dd
                                )
                                requestBuilder.exceptReleasedEarly = 0
                                requestBuilder.earlyReleaseDate = null
                            }
                            val intent = Intent()
                            intent.withSerialized(Constants.INTENT_KEY_DATA, if (isActiveContract) requestBuilder else experienceRequest)
                            setResult(2004, intent)
                            finish()
                        }
                    } else {
                        internetDialogShow()
                    }
                } else {
                    binding.edtDate.setBackgroundRes(R.drawable.drawable_border_red_white_25)
                    binding.txtErrorDate.visibility = View.VISIBLE
                }
            }
        }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 2004) {
                val resultData = result.data
                if (resultData != null && resultData.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val profileRequest = resultData.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA)!!
                    val intent = Intent()
                    intent.withSerialized(Constants.INTENT_KEY_DATA, profileRequest)
                    intent.withSerialized(Constants.INTENT_KEY_DATA_SIX, requestBuilder)
                    setResult(2004, intent)
                    finish()
                    endAct(this@VisaExpiryDateActivity)
                }
            }
        }

    private fun openDatePickerDialog() {
        // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker) replacing the native
        // DatePicker spinner. Visa expiry rule unchanged — allow back-dating 14 days, up to 36 months
        // ahead; prefill from the field (or today); Confirm writes dd/MM/yyyy to the field and
        // yyyy-MM-dd to the request.
        val minCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -14) }
        val maxCal = Calendar.getInstance().apply { add(Calendar.MONTH, 36) }
        val prefill = binding.edtDate.text?.toString()?.takeIf { it.isNotEmpty() && it != "null" }

        DateWheelPicker(this, prefill, minCal, maxCal) { display, api ->
            dateValue = api
            requestBuilder.visa_expiry_date = api
            binding.edtDate.setText(display)
            binding.txtErrorDate.visibility = View.GONE
            binding.edtDate.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
        }.show()
    }

    fun select(status: Int) {
        if (status == yes) {
            binding.txtYes.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.txtNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
            binding.txtYes.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            binding.txtNo.setBackgroundResource(0)
        } else {
            binding.txtNo.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.txtYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
            binding.txtNo.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            binding.txtYes.setBackgroundResource(0)
        }
    }
}

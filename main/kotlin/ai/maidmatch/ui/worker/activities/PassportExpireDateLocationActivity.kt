package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityVisaExpireLocationBinding
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.DateWheelPicker
import java.util.Calendar
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.bottomsheet.BottomSheetDialog


@AndroidEntryPoint
class PassportExpireDateLocationActivity : BaseActivity() {

    lateinit var binding: ActivityVisaExpireLocationBinding
    var requestBuilder = RequestBuilder()
    lateinit var viewModel: UserViewModel
    private var dateValue = ""
    var yes = 4
    var no = 5
    private var selectedPassport = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_visa_expire_location)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolBar()
        init()
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility = View.GONE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            requestBuilder =
                intent.serializedExtra<RequestBuilder>(Constants.INTENT_KEY_DATA)!!
        }
        viewModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(viewModel)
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
                selectRole(yes)
            }
            R.id.txtNo -> {
                selectRole(no)
            }
            R.id.btnContinue -> {
                if(selectedPassport ==1 ){
                    if (dateValue.isNotEmpty()) {
                        if (Utils.isNetworkAvailableWithoutMessage(this)) {
                            updateLocation()
                        } else {
                            internetDialogShow()
                        }
                    } else {
                        binding.edtDate.setBackgroundRes(R.drawable.drawable_border_red_white_25)
                        binding.txtErrorDate.visibility = View.VISIBLE
                    }
                }else{
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        updateLocation()
                    } else {
                        internetDialogShow()
                    }
                }

            }
        }
    }


    private fun selectRole(role: Int) {
        when (role) {
            yes -> {
                selectedPassport = 1
                binding.txtYes.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtYes.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                binding.txtNo.setBackgroundResource(0)
                binding.textView.visibility = View.VISIBLE
                binding.edtDate.visibility = View.VISIBLE
            }
            no -> {
                selectedPassport = 2
                binding.txtNo.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtNo.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                binding.txtYes.setBackgroundResource(0)
                binding.textView.visibility = View.GONE
                binding.edtDate.visibility = View.GONE
            }
        }
    }


    private fun updateLocation() {
        requestBuilder.otp = null
        requestBuilder.valid_passport = selectedPassport
        if (selectedPassport == 1) {
            requestBuilder.passport_expiry_date = dateValue
        }
        apiUpdateLocation(requestBuilder)
    }


    private fun apiUpdateLocation(requestBuilder: RequestBuilder) {
        viewModel.changeLocationUpdate(this,requestBuilder).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    onInfo(it.data.message!!, resources.getString(R.string.ok), this)
                } else {
                    if (it.statusCode == Constants.UNAUTHORIZED) {
                        suspendOnInfo(
                            resources.getString(R.string.app_name_display),
                            it.data.message!!
                        )
                    } else {
                        onInfo(it.data.message!!)
                    }

                }
            }
        }
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk) {
            goToHomeScreen()
        }
    }
    private fun goToHomeScreen() {
        val intent = Intent()
        setResult(1001, intent)
        finish()
        endAct(this@PassportExpireDateLocationActivity)
    }
    private fun openDatePickerDialog() {
        // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker). Passport expiry is a
        // future date (today .. +15 years). This also fixes the prior dialog, which never wired the
        // spinner and always saved today's date. dateValue stays yyyy-MM-dd (-> passport_expiry_date).
        val minCal = Calendar.getInstance()
        val maxCal = Calendar.getInstance().apply { add(Calendar.YEAR, 15) }
        val prefill = binding.edtDate.text?.toString()?.takeIf { it.isNotEmpty() && it != "null" }

        DateWheelPicker(this, prefill, minCal, maxCal) { display, api ->
            dateValue = api
            binding.edtDate.setText(display)
            binding.txtErrorDate.visibility = View.GONE
            binding.edtDate.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
        }.show()
    }
}

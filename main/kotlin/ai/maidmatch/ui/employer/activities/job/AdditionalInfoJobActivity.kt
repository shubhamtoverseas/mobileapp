package ai.maidmatch.ui.employer.activities.job
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAdditionalInfoBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.databinding.DataBindingUtil


@AndroidEntryPoint
class AdditionalInfoJobActivity : BaseActivity() {

    lateinit var binding: ActivityAdditionalInfoBinding
    var jobId = 0
    var fromEditJob = false
    var requestBuilder = EmployeeProfileRequest()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_additional_info)
        FontManager.applyLocalizedFont(binding.root,this)
        statusBarColor(R.color.white)
        setDataToViews()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if(!fromEditJob){
                val intent = Intent()
                intent.withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                setResult(1005, intent)
            }
            finish()
            endAct(this@AdditionalInfoJobActivity)
        }
    }
    private fun init() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            fromEditJob =
                intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO, false)
        }
        binding.layoutNext.btnNext.setOnClickListener(this)
        if (fromEditJob) {
            if (intent.hasExtra(Constants.INTENT_KEY_DATA) && intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
                    .isNotEmpty()
            ) {
                binding.edtAnything.setText(intent.getStringExtra(Constants.INTENT_KEY_DATA)!!)
            }
            binding.layoutNext.btnNext.text = resources.getString(R.string.save)
        } else {
            if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
                requestBuilder =
                    intent.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA)!!
            }
        }
        binding.textView.gravity = Gravity.START
        Utils.focusEditTextColorChange(binding.edtAnything,this,true)

    }

    private fun setDataToViews() {

    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnNext -> {

                goToNextScreen()

            }
            R.id.ivBack -> {

                finish()
                endAct(this)
            }
        }
    }

    private fun goToNextScreen() {
        if (fromEditJob) {
            val intent = Intent()
            val text = binding.edtAnything.text.toString()
            intent.putExtra(Constants.INTENT_KEY_DATA, text)
            setResult(1009, intent)
            finish()
            endAct(this@AdditionalInfoJobActivity)
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1005) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    requestBuilder =
                        result.data!!.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA)!!
                }
            } else if (result.resultCode == 1001) {
                setResult(result.resultCode)
                finish()
                endAct(this)
            }

        }
}

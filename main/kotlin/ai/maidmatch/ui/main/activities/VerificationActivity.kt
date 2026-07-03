package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityVerificationBinding
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class VerificationActivity : BaseActivity() {

    lateinit var binding: ActivityVerificationBinding
    private var screenType: Int = 0
    private var emailId: String = ""
    var request = RequestBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_verification)
        FontManager.applyLocalizedFont(binding.root, this)
        statusBarColor(R.color.white)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            screenType = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            emailId = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            request = intent.serializedExtra<RequestBuilder>(Constants.INTENT_KEY_DATA_THREE)!!
        }
        setDataToViews()
    }

    private fun setDataToViews() {
        binding.tvTitle.text = getString(R.string.almost_there)
        when (screenType) {
            1 -> {
//                binding.tvTitle.text = buildString {
//                    append(resources.getString(R.string.done))
//                    append("!")
//                }
//                binding.tvDescription.text =
//                    resources.getString(R.string.your_phone_number_has_been_successfully_changed)
//                binding.btnContinue.text = resources.getString(R.string.back_to_main)
//                binding.ivAlmostThere.background = ContextCompat.getDrawable(
//                    this@VerificationActivity,
//                    R.drawable.ic_verify_mobile
//                )
                Toast.makeText(this@VerificationActivity,
                    resources.getString(R.string.your_phone_number_has_been_successfully_changed),
                    Toast.LENGTH_LONG)
                    .show()
                val intent = Intent()
                intent.withSerialized(Constants.INTENT_KEY_DATA, request)
                setResult(1005, intent)
                finish()
                endAct(this)
            }
            2 -> {
                binding.tvTitle.text = resources.getString(R.string.email_sent)
                binding.tvDescription.text =
                    buildString {
                        append(resources.getString(R.string.email_verification_sent))
                        append(" \n")
                        append(emailId)
                        append(" ")
                        append(
                            resources.getString(
                                R.string.please_check
                            )
                        )
                    }
                binding.btnContinue.text = resources.getString(R.string.back_to_main)
                binding.ivAlmostThere.setBackgroundRes(R.drawable.ic_verify_email)
            }
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnContinue -> {
                if (!isLocalWorker()){
                    startActivity(
                        Intent(this@VerificationActivity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    )
                    startAct(this@VerificationActivity)
                    finish()
                }
                else{
                    val intent = Intent()
                    intent.withSerialized(Constants.INTENT_KEY_DATA, request)
                    setResult(1005, intent)
                    finish()
                    endAct(this)
                }
            }
            R.id.ivBack -> {
                val intent = Intent()
                intent.withSerialized(Constants.INTENT_KEY_DATA, request)
                setResult(1005, intent)
                finish()
                endAct(this)
            }
        }
    }
}

package ai.maidmatch.ui.worker.overseas
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityOverseasSuccessBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.CustomTypefaceSpan
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.res.ResourcesCompat
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class OverseasSuccessActivity : BaseActivity() {

    private lateinit var binding: ActivityOverseasSuccessBinding

    companion object {
        private const val EXTRA_TYPE = "extra_type"
        private const val EXTRA_DESCRIPTION = "extra_description"

        fun newIntent(
            context: Context,
            type: Int,
            description: String
        ): Intent {
            return Intent(context, OverseasSuccessActivity::class.java).apply {
                putExtra(EXTRA_TYPE, type)
                putExtra(EXTRA_DESCRIPTION, description)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_overseas_success)
        FontManager.applyLocalizedFont(binding.root, this)
        statusBarColor(R.color.white)

        val type = intent.getIntExtra(EXTRA_TYPE, 3)
        val description = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()

        setupToolbar()
        setupContent(type, description)

        binding.layoutNext.btnNext.text = getString(R.string.home)
        binding.layoutNext.btnNext.setOnClickListener { goHome() }
        binding.toolBar.ivBack.setOnClickListener { goHome() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })
    }

    private fun setupToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility = View.GONE
        binding.toolBar.ivRight.visibility = View.INVISIBLE
    }

    private fun setupContent(type: Int, description: String) {
        when (type) {
            3 -> {
                binding.tvHeadTitle.text = getString(R.string.thank_you)
                binding.tvDescription.text = description
            }
            8 -> {
                if (getBooleanDataFromPreferences(Constants.PREFERENCE_PROFILE_STATUS)) {
                    binding.ivHeadImage.visibility = View.INVISIBLE
                    binding.tvHeadTitle.text = getString(R.string.you_re_almost_there)
                    binding.tvDescription.text = buildPreDepartureText()
                } else {
                    binding.tvHeadTitle.text = getString(R.string.thank_you)
                    binding.tvDescription.text = description
                }
            }
            9 -> {
                if (getBooleanDataFromPreferences(Constants.PREFERENCE_PROFILE_STATUS)) {
                    binding.ivHeadImage.visibility = View.INVISIBLE
                    binding.tvHeadTitle.text = getString(R.string.you_re_almost_there)
                    binding.tvDescription.text = buildPreDepartureText()
                } else {
                    binding.tvHeadTitle.text = getString(R.string.thank_you)
                    binding.tvDescription.text = description
                }
            }
            else -> {
                binding.tvHeadTitle.text = getString(R.string.thank_you)
                binding.tvDescription.text = description
            }
        }
    }

    private fun buildPreDepartureText(): SpannableStringBuilder {
        val cooper = ResourcesCompat.getFont(this, R.font.cooper_light)!!
        val mabyPro = ResourcesCompat.getFont(this, R.font.mabry_pro)!!
        val mabyProMedium = ResourcesCompat.getFont(this, R.font.mabry_pro_bold)!!

        val part1 = getString(R.string.what_s_next_br_br)
        val part2 = getString(R.string.final_arrangements_br)
        val part3 = getString(R.string.your_philippines_recruitment_agency_will_inform_you_once_your_departure_date_and_other_important_details_are_confirmed_please_keep_an_eye_out_for_further_instructions_from_your_agency)

        val builder = SpannableStringBuilder()
        builder.append(part1)
        builder.setSpan(CustomTypefaceSpan(cooper), 0, part1.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        builder.setSpan(AbsoluteSizeSpan(18, true), 0, part1.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val start2 = builder.length
        builder.append(part2)
        builder.setSpan(CustomTypefaceSpan(mabyProMedium), start2, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        builder.setSpan(AbsoluteSizeSpan(14, true), start2, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val start3 = builder.length
        builder.append(part3)
        builder.setSpan(CustomTypefaceSpan(mabyPro), start3, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        builder.setSpan(AbsoluteSizeSpan(14, true), start3, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        return builder
    }

    private fun goHome() {
        startActivity(
            Intent(this, HomeActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
        )
        startAct(this)
        finish()
    }
}


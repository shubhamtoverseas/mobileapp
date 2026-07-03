package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAddAnythingBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class AddAnythingActivity : BaseActivity() {

    lateinit var binding: ActivityAddAnythingBinding
    var anything: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_add_anything)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
        setupAboutCounter()
    }
    private fun setupAboutCounter() {
        binding.edtAnything.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val count = s?.length ?: 0
                binding.tvAnythingCounter.text = buildString {
                    append(count)
                    append(" / 1000")
                }

                if (count == 1000) {
                    binding.tvAnythingCounter.setTextColor(ContextCompat.getColor(this@AddAnythingActivity, R.color.red))
                } else {
                    binding.tvAnythingCounter.setTextColor(ContextCompat.getColor(this@AddAnythingActivity, R.color.grey))
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            binding.toolBar.tvTitle.text =getString(R.string.edit_job)
                binding.txtTitle.text = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE)!!

        }else{
            binding.toolBar.tvTitle.text =getString(R.string.profile)
        }
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        Utils.focusCardViewColorChange(binding.cardviewAddAnything,binding.edtAnything, this)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            anything = intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
            binding.edtAnything.setText(anything)

            binding.tvAnythingCounter.text = buildString {
                append(anything.length)
                append(" / 1000")
            }
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.btnDone -> {
                val intent = Intent()
                val text = binding.edtAnything.text.toString()
                intent.putExtra(Constants.INTENT_KEY_DATA, text)
                setResult(1009, intent)
                finish()
                endAct(this@AddAnythingActivity)
            }
            R.id.btnNo -> {
                finish()
            }
        }
    }
}

package ai.maidmatch.ui.employer.activities.job
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityHouseSizeBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil


@AndroidEntryPoint
class AddHouseSizeActivity : BaseActivity() {

    lateinit var binding: ActivityHouseSizeBinding
    var size : String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_house_size)
        FontManager.applyLocalizedFont(binding.root,this)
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
        binding.toolBar.tvTitle.text = getString(R.string.household_size)
        binding.clickListener = this
        statusBarColor(R.color.white)
        setDataToViews()
    }

    private fun setDataToViews() {

        Utils.focusEditTextColorChange( binding.edtSize,this,false)
    //    binding.edtSize.setHint(getString(R.string.ex_1000))
        binding.textView4.text = getString(R.string.estimated_square_feet)
    }

    private fun init() {
        if(intent.hasExtra(Constants.INTENT_KEY_DATA)){
            size = intent.getIntExtra(Constants.INTENT_KEY_DATA,0).toString()
            if(size.isNotEmpty()){
                binding.edtSize.setText(size)
            }
        }
        binding.edtSize.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val weight = s.toString().trim()
                if (weight.isEmpty() || (weight.isNotEmpty() && weight
                        .toInt() == 0
                            )
                ) {
                    binding.tvErrorFlatSize.visibility = View.VISIBLE
                    binding.txtErrorNext.visibility = View.VISIBLE
                } else {
                    binding.tvErrorFlatSize.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
               finish()
            }

            R.id.btnNext -> {
                if (binding.edtSize.text.toString().trim()
                        .isEmpty() || binding.edtSize.text.toString()
                        .toInt() == 0
                ) {
                    binding.tvErrorFlatSize.visibility = View.VISIBLE
                    binding.txtErrorNext.visibility = View.VISIBLE
                    return
                }
                val intent = Intent()
                val size = binding.edtSize.text.toString().toInt()
                intent.putExtra(Constants.INTENT_KEY_DATA, size)
                setResult(1003, intent)
                finish()
                endAct(this@AddHouseSizeActivity)
            }
        }
    }
}

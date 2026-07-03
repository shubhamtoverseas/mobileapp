package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAddWeightBinding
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
class AddWeightActivity : BaseActivity() {

    lateinit var binding: ActivityAddWeightBinding
    private var weightID = "1"
    var weight = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_add_weight)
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
        binding.toolBar.tvTitle.text = ""
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            weightID = intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            weight = intent.getIntExtra(Constants.INTENT_KEY_DATA_TWO, 1)
        }
        binding.layoutAddWeight.txtWeight.setText(buildString {
            append("")
            append(weight.toString())
        })
         Utils.focusCardViewColorChange(binding.layoutAddWeight.cardWeight,binding.layoutAddWeight.txtWeight, this)
        binding.layoutAddWeight.txtWeight.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val weight = s.toString().trim()
                if (weight.isEmpty() || (weight.isNotEmpty() && weight.toInt() == 0)) {
                    binding.layoutAddWeight.txtErrorWeight.visibility = View.VISIBLE
                    binding.layoutAddWeight.txtErrorWeight.text =
                        getString(R.string.please_enter_weight)
                } else if(s.toString().toInt()>150) {
                    binding.layoutAddWeight.txtErrorWeight.visibility = View.VISIBLE
                    binding.layoutAddWeight.txtErrorWeight.text =
                        getString(R.string.the_weight_should_be_less_than_150)
                    binding.layoutAddWeight.cardWeight.strokeColor = ContextCompat.getColor(this@AddWeightActivity, R.color.red)
                    binding.layoutAddWeight.cardWeight.strokeWidth =resources.getDimension(R.dimen._1sdp).toInt()

                }else{
                    binding.layoutAddWeight.txtErrorWeight.visibility = View.GONE
                    binding.layoutAddWeight.cardWeight.strokeColor = ContextCompat.getColor(this@AddWeightActivity, R.color._009AFA)
                    binding.layoutAddWeight.cardWeight.strokeWidth =resources.getDimension(R.dimen._2sdp).toInt()
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                binding.layoutAddWeight.txtErrorWeight.visibility = View.GONE
                binding.layoutAddWeight.cardWeight.strokeColor = ContextCompat.getColor(this@AddWeightActivity, R.color._EAEAEA)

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
                if (binding.layoutAddWeight.txtWeight.text.toString().trim()
                        .isEmpty() || (binding.layoutAddWeight.txtWeight.text.toString()
                        .trim().isNotEmpty() && binding.layoutAddWeight.txtWeight.text.toString()
                        .toInt() == 0
                            )
                ) {                  binding.layoutAddWeight.txtErrorWeight.visibility = View.VISIBLE
                    binding.txtErrorNext.visibility = View.VISIBLE
                    return
                }
                val intent = Intent()
                weight = binding.layoutAddWeight.txtWeight.text.toString().toInt()

                intent.putExtra(Constants.INTENT_KEY_DATA_TWO, weight)
                setResult(1003, intent)
                finish()
                endAct(this@AddWeightActivity)
            }
        }
    }
}

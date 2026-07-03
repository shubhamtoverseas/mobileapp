package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityExpectedSalaryBinding
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.runBlocking

@AndroidEntryPoint
class ExpectedSalaryActivity : BaseActivity() {

    lateinit var binding: ActivityExpectedSalaryBinding
    lateinit var viewModel: ApiViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_expected_salary)
        FontManager.applyLocalizedFont(binding.root,this)
        statusBarColor(R.color.white)
        setDataToViews()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setDataToViews() {
        binding.btnContinue.text = resources.getString(R.string.got_it)
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            runBlocking {   getExpectedSalary() }
        }
    }

    private fun getExpectedSalary() {
        val requestBuilder = RequestBuilder()
        requestBuilder.nationality =1
        requestBuilder.token = DataStoreUtils.getToken(this).substring(7)
        viewModel.expectedSalary(this,requestBuilder)
            .observeResource(this) {
                if (it.data?.status != null) {
                       binding.item = it.data.dataObject
                }
                else {
                       onInfo(it.data?.message!!)
                }
            }
    }


    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnContinue -> {
                finish()
            }
            R.id.ivBack -> {
                finish()
            }
        }
    }

}

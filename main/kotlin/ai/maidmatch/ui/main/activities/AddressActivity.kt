package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAddressBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.viewmodel.UserViewModel
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class AddressActivity : BaseActivity() {

    lateinit var binding: ActivityAddressBinding
    lateinit var userModel: UserViewModel
    private var residentialAddressId = 0
    private var correspondenceAddressId = 0
    private var residentialAddressId1 = 0
    private var correspondenceAddressId2 = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_address)
        FontManager.applyLocalizedFont(binding.root, this)
        statusBarColor(R.color.white)
        init()
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() { finish() }
    }

    private fun init() {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setupToolbar()
        setupRoleBasedUI()
    }
    private fun setupToolbar() = with(binding.toolBar) {
        tvRight.setOnClickListener(this@AddressActivity)
        ivBack.visibility = View.VISIBLE
        ivRight.visibility = View.GONE
        tvRight.visibility = View.VISIBLE
        tvTitle.text = getString(R.string.address)
        tvRight.text = getString(R.string.save)
    }.also {
        binding.txtErrorMore.text = getString(R.string.please_enter_address)
    }

    private fun setupRoleBasedUI() {
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            binding.apply {
                addAnotherResdAddressTxt.visibility = View.GONE
                addAnotherCorrespondanceAddressTxtView.visibility = View.GONE
                residentialAddressTextView.text = getString(R.string.present_address)
                correspondanceAddressTxt.text = getString(R.string.domicile_address)
                subText1.visibility = View.GONE
                subText2.visibility = View.GONE
            }
            getAddress(1)
        } else {
            binding.addAnotherResdAddressTxt.visibility = View.VISIBLE
            binding.addAnotherCorrespondanceAddressTxtView.visibility = View.VISIBLE
            getAddress(0)
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.add_another_resd_address_txt ->
                toggleAddressVisibility(binding.constraintLayoutResidentialAddress2, binding.residentialAddress2TxtView, binding.addAnotherResdAddressTxt, show = true)
            R.id.add_another_correspondance_address_txt_view ->
                toggleAddressVisibility(binding.constraintLayoutCorrespondanceAddress2, binding.linearLayoutCorsAddress2, binding.addAnotherCorrespondanceAddressTxtView, show = true)
            R.id.residential_address_2_txt_view -> {
                toggleAddressVisibility(binding.constraintLayoutResidentialAddress2, binding.residentialAddress2TxtView, binding.addAnotherResdAddressTxt, show = false)
                if (residentialAddressId1 > 0) deleteAddressWithId(residentialAddressId1)
                else binding.residentialAddress2.setText("")
            }
            R.id.correspondanceAddressTxt2 -> {
                toggleAddressVisibility(binding.constraintLayoutCorrespondanceAddress2, binding.linearLayoutCorsAddress2, binding.addAnotherCorrespondanceAddressTxtView, show = false)
                if (correspondenceAddressId2 > 0) deleteAddressWithId(correspondenceAddressId2)
                else binding.correspondanceAddress2.setText("")
            }
            R.id.tvRight -> {
                if (binding.residentialAddress.text.toString().isEmpty()) {
                    binding.txtErrorMore.visibility = View.VISIBLE
                    return
                }
                updateAddress()
            }
            R.id.ivBack -> finish()
        }
    }

    // Toggles visibility for additional address fields
    private fun toggleAddressVisibility(mainView: View, dependentView: View, triggerView: View, show: Boolean) {
        mainView.visibility = if (show) View.VISIBLE else View.GONE
        dependentView.visibility = if (show) View.VISIBLE else View.GONE
        triggerView.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun deleteAddressWithId(addressId: Int) {
        deleteAddress(RequestBuilder().apply { this.address_id = addressId })
    }

    private fun deleteAddress(requestBuilder: RequestBuilder) {
        userModel.deleteAddress(requestBuilder, this).observe(this) { response ->
            when (response.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    response.data?.let { data ->
                        if (data.status == true) onInfo(data.message!!, true)
                        else if (response.statusCode == Constants.UNAUTHORIZED)
                            suspendOnInfo(getString(R.string.app_name), data.message!!)
                        else onInfo(data.message!!)
                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(response.errorMessage, response.exception, response.statusCode)
                }
                else -> Unit
            }
        }
    }

    private fun updateAddress() {
        binding.apply {
            txtErrorMore.visibility = View.GONE
            txtErrorMore2.visibility = View.GONE
            txtCorsAddressErrorMore.visibility = View.GONE
            txtCorsAddressErrorMore2.visibility = View.GONE
        }
        val requestBuilder = RequestBuilder()
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            requestBuilder.apply {
                present_address = binding.residentialAddress.text.toString().trim()
                domicile_address = binding.correspondanceAddress.text.toString().trim()
                if (residentialAddressId != 0) present_address_id = residentialAddressId
                if (correspondenceAddressId != 0) domicile_address_id = correspondenceAddressId
            }
            updateAddress(1, requestBuilder)
        } else {
            requestBuilder.apply {
                residential_address_1 = binding.residentialAddress.text.toString().trim()
                residential_address_2 = binding.residentialAddress2.text.toString().trim()
                correspondence_address_1 = binding.correspondanceAddress.text.toString().trim()
                correspondence_address_2 = binding.correspondanceAddress2.text.toString().trim()
                if (residentialAddressId != 0) residential_address_1_id = residentialAddressId
                if (correspondenceAddressId != 0) correspondence_address_1_id = correspondenceAddressId
                if (residentialAddressId1 != 0) residential_address_2_id = residentialAddressId1
                if (correspondenceAddressId2 != 0) correspondence_address_2_id = correspondenceAddressId2
            }
            updateAddress(0, requestBuilder)
        }
    }

    private fun updateAddress(role: Int, requestBuilder: RequestBuilder) {
        userModel.updateAddress(role, requestBuilder, this).observe(this) { response ->
            when (response.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    response.data?.let { data ->
                        if (data.status == true) onInfo(data.message!!, true)
                        else if (response.statusCode == Constants.UNAUTHORIZED)
                            suspendOnInfo(getString(R.string.app_name), data.message!!)
                        else onInfo(data.message!!)
                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(response.errorMessage, response.exception, response.statusCode)
                }
                else -> Unit
            }
        }
    }

    private fun getAddress(role: Int) {
        userModel.getAddress(role, this).observe(this) { response ->
            when (response.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    response.data?.let { data ->
                        if (data.status == true) {
                            data.dataObject?.apply {
                                if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
                                    present_address?.let { binding.residentialAddress.setText(it) }
                                    domicile_address?.let { binding.correspondanceAddress.setText(it) }
                                    present_address_id?.let { residentialAddressId = it }
                                    domicile_address_id?.let { correspondenceAddressId = it }
                                } else {
                                    correspondence_address_1?.let { binding.correspondanceAddress.setText(it) }
                                    residential_address_1?.let { binding.residentialAddress.setText(it) }
                                    residential_address_1_id?.let { residentialAddressId = it }
                                    correspondence_address_1_id?.let { correspondenceAddressId = it }
                                    residential_address_2?.let {
                                        binding.constraintLayoutResidentialAddress2.visibility = View.VISIBLE
                                        binding.residentialAddress2TxtView.visibility = View.VISIBLE
                                        binding.addAnotherResdAddressTxt.visibility = View.GONE
                                        binding.residentialAddress2.setText(it)
                                        residentialAddressId1 = residential_address_2_id ?: 0
                                    }
                                    correspondence_address_2?.let {
                                        binding.constraintLayoutCorrespondanceAddress2.visibility = View.VISIBLE
                                        binding.linearLayoutCorsAddress2.visibility = View.VISIBLE
                                        binding.addAnotherCorrespondanceAddressTxtView.visibility = View.GONE
                                        binding.correspondanceAddress2.setText(it)
                                        correspondenceAddressId2 = correspondence_address_2_id ?: 0
                                    }
                                }
                            }
                        } else {
                            if (response.statusCode == Constants.UNAUTHORIZED)
                                suspendOnInfo(getString(R.string.app_name), data.message!!)
                            else onInfo(data.message!!)
                        }
                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(response.errorMessage, response.exception, response.statusCode)
                }
                else -> Unit
            }
        }
    }
}

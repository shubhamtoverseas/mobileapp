package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityNotificationBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class NotificationActivity : BaseActivity() {

    lateinit var binding: ActivityNotificationBinding
    lateinit var userModel: UserViewModel
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.decorView.setOnApplyWindowInsetsListener { v, insets ->
                v.setPadding(0, 0, 0,0)
                insets
            }
        }
        binding = DataBindingUtil.setContentView(this, R.layout.activity_notification)
        statusBarColor(R.color.white)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun init() {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = resources.getString(R.string.notifications)
        binding.switchbtn.isChecked = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_NOTIFICATION) ==1
        setCheckedChangeListener()
        binding.switchbtn.isChecked = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_NOTIFICATION)==1
    }

    private fun setCheckedChangeListener() {
        binding.switchbtn.setOnCheckedChangeListener { _, _ ->
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                switchNotification()
            }
        }
    }

    private fun switchNotification() {
        val requestBuilder = RequestBuilder()
        requestBuilder.deviceToken =  getStringDataFromPreferences(Constants.PREFERENCE_KEY_DEVICE_TOKEN)
        userModel.switchNotification(this@NotificationActivity,requestBuilder)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {

                                if(it.data.dataObject!![0].notificationStatus==1){
                                    binding.switchbtn.isChecked = true
                                    putIntDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_NOTIFICATION,
                                        1
                                    )
                                }else{
                                    binding.switchbtn.isChecked = false
                                    putIntDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_NOTIFICATION,
                                        0
                                    )
                                }

                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
        }
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
         finish()
        }
    }
}

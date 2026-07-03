package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep5Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shawnlin.numberpicker.NumberPicker

/** Day-off / interview-location / interview-day list loaders extracted from [Step5Activity] (AN-27). Verbatim internal extensions. */
internal fun Step5Activity.getDayOff() {
        userModel.getDayOff(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                dayOffList.clear()
                                dayOffList.addAll(it.data.dataObject!!)
                                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                    getInterviewLocation()
                                }
                            } else {
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),
                                            it.data.message!!
                                        )
                                    }

                                    else -> {
                                        onInfo(it.data.message!!)
                                    }
                                }
                            }
                        }
                    }

                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

internal fun Step5Activity.getInterviewLocation() {
        userModel.getInterviewLocation(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }

                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                interviewLocationList.clear()

                                if(it.data.dataObject!!.size==1){
                                    interviewLocationList.addAll(it.data.dataObject!!)
                                    locationId = "1"
                                    binding.txtLocation.text = interviewLocationList[0].name
                                    binding.txtLocation.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                    binding.txtLocation.isClickable = false
                                    binding.txtLocation.setCompoundDrawablesWithIntrinsicBounds(0,0,0,0)
                                }else{
                                    val item = RolesResponse()
                                    item.id = 0
                                    item.name = resources.getString(R.string.any_location)
                                    interviewLocationList.add(item)
                                    interviewLocationList.addAll(it.data.dataObject!!)
                                }

                                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                    getInterviewDay()
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
                    }

                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

internal fun Step5Activity.getInterviewDay() {
        userModel.getInterviewDay(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }

                    InternalStatus.SUCCESS -> {

                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                interviewDay.clear()
                                interviewDay.addAll(it.data.dataObject!!)
                                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                    getProfile()
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
                    }

                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }


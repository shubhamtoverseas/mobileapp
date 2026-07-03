package ai.maidmatch.ui.worker.activities


import ai.maidmatch.R
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.AdvanceFilter
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAdvancedFilterBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.NumberPicker
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import java.util.Calendar

/** Location/skills loaders + UI population + filter-count extracted from worker [AdvancedFilterActivity] (AN-27). Verbatim internal extensions. */
internal fun AdvancedFilterActivity.getLocation() {
        userModel.getWorkLocation(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                locationList.clear()
                                val roleItem = RolesResponse()
                                roleItem.id = 0
                                roleItem.locationId =""
                                roleItem.isSelect = true
                                roleItem.name = resources.getString(R.string.any)
                                locationList.add(roleItem)

                                locationList.addAll(it.data.dataObject!!)

                                if (!request.advanceFilter!!.currentLocation.isNullOrEmpty()) {

                                    val selectedLocationIdList = getStringDataFromPreferences(Constants.INTENT_KEY_DATA_SEVEN)
                                        .split(",")
                                for (location in locationList) {
                                    if(location.name=="Any"){
                                        location.isSelect = false
                                    }
                                      // Log.e(TAG, "job count "+selectedLocationIdList.size)
                                    for (value in selectedLocationIdList) {
                                          // Log.e(TAG, "job item "+value + ":"+location.name)
                                        if (value.trim() == location.name.trim()) {
                                              // Log.e(TAG, "job item "+value + "--"+location.name)
                                            locationMap[location.locationId] = location.name
                                            location.isSelect = true

                                        }
                                    }
                                }
                                }
                                  // Log.e(TAG, "job location map size  "+locationMap.size)
                                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                    getSkills()
                                }
                            }
                        } else {
                            onInfo(it.data!!.message!!)
                        }
                    }
                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)

                    //    onInfo("Something went wrong.")
                        processError(it.errorMessage, it.exception, it.statusCode)
                        if (Utils.isNetworkAvailableWithoutMessage(this)) {
                            getSkills()
                        }
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

internal fun AdvancedFilterActivity.getSkills() {
        viewModel.getSkillList(this)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        skillList.clear()
                        skillList.addAll(it.data.dataObject!!)
                        setDataOnUI()
                    }
                } else {
                    onInfo(it.data!!.message!!)
                }
            }
    }

internal fun AdvancedFilterActivity.setDataOnUI() {
        if (!request.advanceFilter!!.startDate.isNullOrEmpty()) {
            binding.tvDateValue.text = DateTimeUtils.getDateFromUTCString(
                request.advanceFilter!!.startDate,
                Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.FORMATE_dd_MMMM_yyyy
            )
            dobValue = request.advanceFilter!!.startDate!!
            binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_select)
        }
        if (request.advanceFilter!!.role != null) {
            selectRole(request.advanceFilter!!.role!!)
        }
        if (request.advanceFilter!!.currentLocation != null) {
            binding.tvLocationValue.text  = getStringDataFromPreferences(Constants.INTENT_KEY_DATA_SEVEN)
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
            if (request.advanceFilter!!.currentLocation!!.contains("0")) {
                binding.imvLocation.setBackgroundResource(R.drawable.ic_location_pin)
                binding.tvLocationValue.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color.black
                    )
                )
            } else {
                binding.imvLocation.setBackgroundResource(R.drawable.ic_location_pin)
                binding.tvLocationValue.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color.black
                    )
                )
            }
        }
        if (!request.advanceFilter!!.skills.isNullOrEmpty()) {
            binding.imvDuties.setBackgroundResource(R.drawable.ic_filter_skill)
            val skillsIds = request.advanceFilter!!.skills!!.split(",")
            for (ids in skillsIds) {
                for (item in skillList) {
                    if (ids.toInt() == item.id) {
                        item.isSelect = true

                    }
                }
            }
            isAnyDuty = false
            binding.tvDutyValue.text = Utils.getCommaSeparatedNameNoTitleServer(skillList)
            binding.tvDutyValue.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.btnAny.strokeColor =
                ContextCompat.getColor(this, R.color._EAEAEA)
            binding.btnAny.strokeWidth =  binding.btnAny.context.resources.getDimension(
                R.dimen.card_stroke_unselected
            ).toInt()
            adapterDuties.notifyDataSetChanged()
        } else {
            binding.imvDuties.setBackgroundResource(R.drawable.ic_filter_skill)
            isAnyDuty = true
            binding.tvDutyValue.text = resources.getString(R.string.any)
            binding.tvDutyValue.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.btnAny.strokeColor =
                ContextCompat.getColor(this, R.color._009AFA)
            binding.btnAny.strokeWidth =  binding.btnAny.context.resources.getDimension(
                R.dimen.card_stroke_selected
            ).toInt()
        }
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
          //  request.advanceFilter!!.role = selectedRole
            getFilterJobsCount(request)
        }
    }

internal fun AdvancedFilterActivity.getFilterJobsCount(request: FindJobFilterRequest) {
        request.limit = null
        request.page = null
        viewModel.findJobCount(this, request)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if(it.data.message!="Job locationList not found."){
                    if (it.data.status!! ) {
                            val totalRecord = it.data.dataObject!!.total!!
                            binding.tvResultCount.text =
                                buildString {
                                    append(totalRecord.toString())
                                    append(" ")
                                    append(resources.getString(R.string.job_listing))
                                }

                    } else {
                        if(it.data.message!="Job locationList not found.") {
                            onInfo(it.data.message!!)
                        }
                    }
                    }
                    else {
                        if(it.data.message!="Job locationList not found.") {
                            onInfo(it.data.message!!)
                        }
                        }
                } else {
                    if (it.data!!.message != "Job locationList not found.") {
                        onInfo(it.data.message!!)
                    }

                }
            }
    }

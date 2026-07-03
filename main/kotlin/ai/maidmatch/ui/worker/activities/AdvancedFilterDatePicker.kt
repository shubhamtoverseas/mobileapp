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
import ai.maidmatch.utils.DateWheelPicker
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

/** Date-picker dialog extracted from worker [AdvancedFilterActivity] (AN-27). Verbatim internal extension. */
internal fun AdvancedFilterActivity.openDatePickerDialog() {
        // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker). Job start-date filter:
        // today .. +2 years. Clear ("Hapus") resets the filter back to "Any".
        val minCal = Calendar.getInstance()
        val maxCal = Calendar.getInstance().apply { add(Calendar.YEAR, 2) }
        val prefill = dobValuePicker.takeIf { it.isNotEmpty() && it != "null" && it.contains("-") }
            ?.let {
                DateTimeUtils.getDateFromUTCString(
                    it, Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MM_yyyy
                )
            }

        DateWheelPicker(
            this, prefill, minCal, maxCal,
            onClear = {
                request.advanceFilter!!.startDate = ""
                binding.tvDateValue.text = getString(R.string.any)
            }
        ) { _, api ->
            binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_select)
            binding.tvDateValue.text = DateTimeUtils.getDateFromUTCString(
                api, Constants.DATE_FORMAT_yyyy_mm_dd, Constants.FORMATE_dd_MMMM_yyyy
            )
            dobValuePicker = api
            dobValue = api
            request.advanceFilter!!.startDate = api
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                getFilterJobsCount(request)
            }
        }.show()
    }



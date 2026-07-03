package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep2Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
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

/** Lookup-list builders extracted from [Step2Activity] (AN-27). Verbatim internal extensions. */
internal fun Step2Activity.getMaritalStatus() {
        // clear() first: this builder re-runs on each cache-then-network emission of the parent
        // API load, so without it the static list accumulates duplicate rows on scroll/reload.
        maritalStatusList.clear()
        maritalStatusList.addAll(
            listOf(
                1 to getString(R.string.married),
                2 to getString(R.string.single),
                3 to getString(R.string.divorced),
                4 to getString(R.string.widowed),
                5 to getString(R.string.separated)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
        getOldestChild()

    }
internal fun Step2Activity.getOldestChild() {
        childAgeList.clear()
        childAgeList.addAll(
            (1..18).map { id ->
                RolesResponse().apply {
                    this.id = id
                    this.name = when (id) {
                        1 -> "1 " + getString(R.string.year)
                        in 2..17 -> "$id " + getString(R.string.years)
                        18 -> "18+ " + getString(R.string.years)
                        else -> ""
                    }
                }
            }
        )

//        childAgeList.addAll(
//            (1..20).mapNotNull { id ->
//                when (id) {
//                    else -> RolesResponse().apply {
//                        this.id = id
//                        this.name = when (id) {
//                            1 -> getString(R.string._0_6_months)
//                            2 -> getString(R.string._7_12_months)
//                            3 -> "1 "+getString(R.string.year)
//                            in 4..18 -> "${id - 2} "+getString(R.string.years)
//                            19 -> "17 "+getString(R.string.years)
//                            20 -> "18+ "+getString(R.string.years) // Changed here
//                            else -> ""
//                        }
//                    }
//                }
//            }
//        )

        getHeight()
    }

/*    private fun getSpecialCourseListFromAPI() {
        userModel.getOldestChild(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        //  enableLoadingBar(true)
                    }
                    InternalStatus.SUCCESS -> {
                        enableLoadingBar(false)
                        if (it.data?.status != null) {
                            if (it.data.status!!) {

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
    }*/
internal fun Step2Activity.getHeight() {
        val heightStrings = listOf(
            "4’ 9 (145 cm)",
            "4’ 10 (148 cm)",
            "4’ 11 (150 cm)",
            "5’ 0 (153 cm)",
            "5’ 1 (155 cm)",
            "5’ 2 (158 cm)",
            "5’ 3 (161 cm)",
            "5’ 4 (163 cm)",
            "5’ 5 (166 cm)",
            "5’ 6 (168 cm)",
            "5’ 7 (171 cm)",
            "5’ 8 (173 cm)",
            "5’ 9 (176 cm)",
            "5’ 10 (178 cm)",
            "5’ 11 (181 cm)",
            "6’ 0 (183 cm)",
            "6’ 1 (186 cm)",
            "6’ 2 (189 cm)",
            "6’ 3 (191 cm)",
            "6’ 4 (194 cm)"
        )

        heightList.clear()
        heightList.addAll(heightStrings.mapIndexed { index, height ->
            RolesResponse().apply {
                id = index + 1
                name = height
            }
        })
        getReligionList()
    }

internal fun Step2Activity.getReligionList() {
        religionList.clear()
        religionList.addAll(
            listOf(
                1 to getString(R.string.christian),
                2 to getString(R.string.muslim),
                3 to getString(R.string.buddhist),
                4 to getString(R.string.not_religious),
                5 to getString(R.string.other)
            ).map { (id, name) -> RolesResponse().apply { this.id = id; this.name = name } }
        )
        getLanguageList()
        getSpecialCourseList()
    }

internal fun Step2Activity.getLanguageList() {
        languageList.clear()
        languageList.addAll(
            listOf(
                1 to getString(R.string.english),
                2 to getString(R.string.cantonese),
                3 to getString(R.string.mandarin),
                4 to getString(R.string.arabic),
                5 to getString(R.string.tagalog),
                6 to getString(R.string.indonesian),
                7 to getString(R.string.hindi),
                8 to getString(R.string.japanese),
                9 to getString(R.string.thai)
            ).map { (id, name) -> RolesResponse().apply { this.id = id; this.name = name } }
        )
    }

internal fun Step2Activity.getSpecialCourseList() {
        courseList.clear()
        courseList.addAll(
            listOf(
                1 to getString(R.string.caregiver_course),
                2 to getString(R.string.bachelor_in_education),
                3 to getString(R.string.maternity_course),
                4 to getString(R.string.midwifery_course),
                5 to getString(R.string.bachelor_of_nursing),
                0 to getString(R.string.none)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                    if (id == 0) isSelect = false
                }
            }
        )

        getEducationList()
    }

internal fun Step2Activity.getEducationList() {
        educationList.clear()
        educationList.addAll(
            listOf(
                1 to getString(R.string.elementary_primary),      // "Primary School"
                2 to getString(R.string.junior_high_school),       // "Junior High School"
                3 to getString(R.string.senior_high_school),        // "Senior High School"
                4 to getString(R.string.college_university)         // "College / University"
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
        getWorkExperienceList()
    }

internal fun Step2Activity.getWorkExperienceList() {
        experienceList.clear()
        // Add 2 to 19 years
        experienceList.addAll(
            (2..19).map { id ->
                RolesResponse().apply {
                    this.id = id
                    this.name = "$id "+getString(R.string.years)/*+ if (id > 1) "s" else ""*/
                }
            }
        )
        // Add 20+ years as last item, with id = 20
        experienceList.add(
            RolesResponse().apply {
                this.id = 20
                this.name = getString(R.string._20_years_plus) // Example: "20+ years"
            }
        )
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getProfile()
        }
    }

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

/** Profile-response → form population extracted from [Step5Activity] (AN-27). Verbatim internal extension. */
internal fun Step5Activity.setProfileData(dataObject: LoginResponse?) {

        if (dataObject!!.worker != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP,5)
            val worker = dataObject.worker
            role = worker.role!!

            currentLocationId = dataObject.worker.currentLocation!!
            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_OVERSEAS, currentLocationId)
            if (currentLocationId == 2) {
                isDomesticExp = dataObject.worker.domesticExperience != 0
            }
          //  if (role == 2) {
//                binding.txtNewBorn.visibility = View.GONE
//                binding.cardNewBorn.visibility = View.GONE
//                binding.txtDisability.visibility = View.GONE
//                binding.CardDisability.visibility = View.GONE
           //     binding.toolBar.tvTitle.text = getString(R.string.step_4_of_4)
         //   }
            if (worker.careNewborn != 0 || worker.careDisability != 0 || worker.shareRoom!=0) {
                    newBornBaby = worker.careNewborn ?: 1
                    disability = worker.careDisability ?: 1
                    roomShare = worker.shareRoom ?: 1
                    helper = worker.shareWork ?:1
                    when (newBornBaby) {
                        1 -> select(bornBabyYes)
                        0 -> select(bornBabyNo)
                        2 -> select(bornBabyConsider)
                        else -> select((bornBabyYes))
                    }
                    when (disability) {
                        1 -> select(divisibilityYes)
                        0 -> select(divisibilityNo)
                        2 -> select(divisibilityConsider)
                        else -> select((divisibilityYes))
                    }
                    when (roomShare) {
                        1 -> select(roomYes)
                        0 -> select(roomNo)
                        2 -> select(roomConsider)
                        else -> select((roomYes))
                    }
                    when (helper) {
                        1 -> select(helperYes)
                        0 -> select(helperNo)
                        2 -> select(helperConsider)
                        else -> select((helperYes))
                    }
                    dayOffId = dataObject.worker.dayOff!!
                    if (this.dayOffId != 0) {
                        lastDayOffId = dayOffId - 1
                        for (role in dayOffList) {
                            role.isSelect = role.id == dayOffId
                        }
                        binding.txtDayOff.text = dayOffList[lastDayOffId].name
                        binding.txtDayOff.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    }
                    if(!dataObject.worker.preferredInterviewLocations.isNullOrEmpty()) {
                        locationId = dataObject.worker.preferredInterviewLocations
                    }
                    if (locationId.isNotEmpty()) {
                        val ids2: List<String> = if(locationId.contains(",")) {
                            locationId.split(",")
                        }else{
                            listOf(locationId)
                        }
                        var names1 = ""
                        try{
                            if(interviewLocationList.isNotEmpty()) {
                                for (role in interviewLocationList) {
                                    for (id in ids2) {
                                        if (role.id == id.toInt()) {
                                            role.isSelect = true
                                            locationKeysMap[role.id] = role.name
                                            names1 = names1 + role.name + ", "
                                        }
                                    }
                                }
                            }
                        }catch (e:NumberFormatException){
                            Log.e(TAG, "Invalid preferred interview location id in '$locationId'", e)
                        }
                        if (names1.isNotEmpty() && binding.txtLocation.text.isNullOrEmpty()) {
                            names1 = names1.dropLast(2)

                            binding.txtLocation.text = names1
                            binding.txtLocation.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                        }

                    }

                    if (!dataObject.worker.interviewDay.isNullOrEmpty()) {
                        interviewId = dataObject.worker.interviewDay
                        val ids2 = interviewId.split(",")
                        var names1 = ""
                        for (role in interviewDay) {
                            for (id in ids2) {
                                if (role.id == id.toInt()) {
                                    role.isSelect = true
                                    interviewMap[role.id] = role.name
                                    names1 = names1 + role.name + ", "
                                }
                            }
                        }
                        if (names1.isNotEmpty()) {
                            names1 = names1.dropLast(2)
                        }
                        binding.txtInterview.text = names1
                        binding.txtInterview.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    }

                    if (worker.referenceLetter == 2) {
                        referenceLetter = 2
                        select(no)
                    } else {
                        referenceLetter = 1
                        select(yes)
                    }
                    if (!worker.anything.isNullOrEmpty()) {
                        binding.edtAnything.setText(worker.anything)
                        binding.tvAnythingCounter.text = buildString {
                            append(worker.anything.length)
                            append(" / 1000")
                        }
                    }
                }

        }

    }

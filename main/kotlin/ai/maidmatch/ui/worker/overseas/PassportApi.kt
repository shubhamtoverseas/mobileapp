package ai.maidmatch.ui.worker.overseas


import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.PreDepartureBuilder
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityNewPassportBinding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.enums.Role
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_NATIONALITY
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.ThankYouOrNextStepActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager

/** Save PT / passport-availability API actions extracted from [PassportActivity] (AN-27). Verbatim internal extensions. */
internal fun PassportActivity.apiSaveIndonesianPT(requestBuilder: PreDepartureBuilder, isPreDeparture:Boolean) {
        userModel.updateIndonesianPTAvailability(requestBuilder,isPreDeparture, this).observeResource(this, onError = {
                    startActivity(
                        Intent(
                            this,
                            ThankYouOrNextStepActivity::class.java)
                            .putExtra(
                                Constants.INTENT_KEY_DATA_THREE,
                                isPreDeparture
                            )
                            .putExtra(Constants.INTENT_KEY_DATA_TWO, getString(R.string.got_it))
                            .putExtra(
                                Constants.INTENT_KEY_DATA,
                                getString(R.string.for_now_please_continue_with_the_other_steps_in_your_application)
                            )
                    )
                    startAct(this)
                    finish()
                    processError(it.errorMessage, it.exception, it.statusCode)
        }) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                                if(it.data.message =="Predeparture details updated."){
                                 if(preDepartureCompleteStatus=="y") {
                                     startActivity(
                                         Intent(
                                             this,
                                             ThankYouOrNextStepActivity::class.java)
                                             .putExtra(
                                                 Constants.INTENT_KEY_DATA_THREE,
                                                 true
                                              )
                                             .putExtra(Constants.INTENT_KEY_DATA_TWO, getString(R.string.got_it))
                                             .putExtra(
                                                 Constants.INTENT_KEY_DATA,
                                                 getString(R.string.for_now_please_continue_with_the_other_steps_in_your_application)
                                             )
                                     )
                                     startAct(this)
                                     finish()
                                 }
                                 else{
                                     startActivity(
                                         Intent(
                                             this,
                                             OverseasUploadPTActivity::class.java
                                          )
                                             .putExtra(Constants.INTENT_KEY_DATA, title)
                                             .putExtra(Constants.INTENT_KEY_DATA_FOUR, "Not Yet")
                                             .putExtra(
                                                 Constants.INTENT_KEY_DATA_THREE,
                                                 getString(R.string.pre_departure_not_verified_txt)
                                             )
                                     )
                                     startAct(this)
                                     finish()
                                 }
                                }else if (requestBuilder.status==1) {
                                    startActivity(
                                        Intent(
                                            this,
                                            ThankYouOrNextStepActivity::class.java
                                        )
                                            .putExtra(
                                                Constants.INTENT_KEY_DATA_THREE,
                                                isPreDeparture
                                            )
                                            .putExtra(Constants.INTENT_KEY_DATA_TWO, getString(R.string.got_it))
                                            .putExtra(
                                                Constants.INTENT_KEY_DATA,
                                                getString(R.string.for_now_please_continue_with_the_other_steps_in_your_application)
                                            )
                                    )
                                    startAct(this)
                                    finish()
                                }  else {
                                    startActivity(
                                        Intent(
                                            this,
                                            OverseasUploadPTActivity::class.java
                                        )
                                            .putExtra(Constants.INTENT_KEY_DATA, title)
                                            .putExtra(Constants.INTENT_KEY_DATA_FOUR, "Not Yet")
                                            .putExtra(
                                                Constants.INTENT_KEY_DATA_THREE,
                                                getString(R.string.indno_pt_not_yet)
                                            )
                                    )
                                    startAct(this)
                                    finish()
                                }
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }

internal fun PassportActivity.apiSavePassportBirthAvailability(isPassport:Boolean,requestBuilder: RequestBuilder) {
        userModel.updatePassportBirthAvailability(isPassport,requestBuilder, this)
            .observeResource(this, onError = {
                    if(selectedPassportOptions ==3){
                        startActivity(Intent(this, PassportActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_FOUR, true))
                        startAct(this)
                    }
                    else {
                        startActivity(
                            Intent(this, MyApplicationActivity::class.java)
                                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                        )
                        startAct(this)
                    }
                     Log.e("OVERSEAS", "passport/birth exception>>"+it.exception)
                    processError(it.errorMessage, it.exception, it.statusCode)
            }) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            when (selectedPassportOptions) {
                                2 -> {
                                    startActivity(
                                        Intent(this, PassportActivity::class.java)
                                            .putExtra(Constants.INTENT_KEY_DATA_FIVE, true)
                                            .putExtra(Constants.INTENT_KEY_DATA_SIX, isBirthCertificate)
                                    )
                                    startAct(this)
                                    finish()
                                }
                                3 -> {
                                    startActivity(
                                        Intent(this, PassportActivity::class.java)
                                            .putExtra(Constants.INTENT_KEY_DATA_FOUR, true)
                                    )
                                    startAct(this)
                                    finish()
                                }
                                else -> {
                                    startActivity(
                                        Intent(this, MyApplicationActivity::class.java)
                                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                                    )
                                    startAct(this)
                                    finish()
                                }
                            }

                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }



package ai.maidmatch.ui.worker.overseas
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEndDatePickerBinding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_NATIONALITY
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent

@AndroidEntryPoint
class OverseasWorkedInActivity : BaseActivity() , OnItemClickListener<RolesResponse> {

    lateinit var binding: ActivityEndDatePickerBinding
    var requestBuilder = RequestBuilder()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    lateinit var locationList: ArrayList<RolesResponse> // For locations (multi-select)
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private var selectedLocations: MutableList<Int> = mutableListOf() // IDs of selected locations

    private var locations = listOf<RolesResponse>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_end_date_picker)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility = View.GONE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

   private fun init() {
       locations = listOf(
           RolesResponse().apply {
               id = 1
               name = ContextCompat.getString(this@OverseasWorkedInActivity,R.string.hong_kong)
           },
           RolesResponse().apply {
               id = 2
               name = ContextCompat.getString(this@OverseasWorkedInActivity,R.string.macau)
           },
           RolesResponse().apply {
               id = 3
               name = ContextCompat.getString(this@OverseasWorkedInActivity,R.string.other_location)
           })
       viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
       observeLoaderAndError(viewModel)
       userModel = ViewModelProvider(this)[UserViewModel::class.java]
       observeLoaderAndError(userModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            requestBuilder = intent.serializedExtra<RequestBuilder>(Constants.INTENT_KEY_DATA)!!
        }
       locationList = arrayListOf()
       // Initialize RecyclerView
       locationList.addAll(locations)

       val layoutManager = FlexboxLayoutManager(this)
       layoutManager.flexWrap = FlexWrap.WRAP
       layoutManager.flexDirection = FlexDirection.ROW
       layoutManager.justifyContent = JustifyContent.FLEX_START
       layoutManager.alignItems = AlignItems.FLEX_START
       binding.recyclerView.layoutManager = layoutManager
       adapter = RecyclerViewAdapter(locationList, this, R.layout.item_nationality)
       binding.recyclerView.itemAnimator = null
       binding.recyclerView.adapter = adapter
       binding.recyclerView.visibility = View.VISIBLE
   }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                endAct(this@OverseasWorkedInActivity)
                finish()
            }
            R.id.btnNext -> {
                if(selectedLocations.isEmpty()) {
                    binding.layoutNext.tvErrorMain.text = getString(R.string.please_select_location)
                    binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                } else {
                    requestBuilder.worked_in = Utils.getIdsString(selectedLocations)
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                    if(Utils.isNetworkAvailableWithoutMessage(this)){
                        apiUpdateBasicInfo(requestBuilder)
                    }else {
                        internetDialogShow()
                    }
                }
            }
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
         //   startActivity(Intent(this@OverseasWorkedInActivity, Step1Activity::class.java))
            endAct(this@OverseasWorkedInActivity)
            finish()
        }
    }
    private fun apiUpdateBasicInfo(requestBuilder: RequestBuilder) {
        userModel.saveOverseasWorkerOtherDetails(requestBuilder, this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if (getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY) == Nationality.Indonesian.id) {
                               val targetActivity = Intent(this@OverseasWorkedInActivity, PassportActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA_TWO, getString(R.string.do_you_have_a_valid_passport))
                                startActivity(targetActivity)
                                startAct(this)
                            } else {
                                goToHomeScreen()
                            }
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }


    private fun goToHomeScreen() {

        putIntDataInPreferences(PREFERENCE_KEY_NATIONALITY, getIntDataFromPreferences(
            PREFERENCE_KEY_NATIONALITY
        ))
        startActivity(
            Intent(this@OverseasWorkedInActivity, HomeActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                .putExtra(Constants.INTENT_KEY_SUPPRESS_WORKER_POPUP, true))

        startAct(this)
        finish()
    }


    override fun onItemClick(view: View, `object`: RolesResponse) {
        binding.layoutNext.tvErrorMain.visibility = View.GONE
        when (`object`.id) {
            1, 2, 3 -> toggleLocationSelection(`object`)
        }
    }

    private fun toggleLocationSelection(item: RolesResponse) {
        if (selectedLocations.contains(item.id)) {
            // Deselect the location
            item.isSelect = false
            selectedLocations.remove(item.id)
        } else {
            // Select the location
            item.isSelect = true
            selectedLocations.add(item.id)
        }
        //noinspection NotifyDataSetChanged
        adapter.notifyDataSetChanged()
    }

}

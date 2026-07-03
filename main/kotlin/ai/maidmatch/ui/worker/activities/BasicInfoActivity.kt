package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes


import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityBasicInfoBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent


@AndroidEntryPoint
class BasicInfoActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityBasicInfoBinding
    val requestBuilder = RequestBuilder()

    internal var nationalityId = 0
    internal var lastSelect = -1
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    lateinit var nationalityList: ArrayList<RolesResponse>
    internal lateinit var childAgeDialog: AlertDialog
    internal lateinit var childAgeDialogBuilder: AlertDialog.Builder
    // Exposed for BasicInfoProfileBind.kt: a lateinit `this::foo.isInitialized` check can't run from
    // an extension in another file (AN-27).
    internal val isChildAgeDialogBuilderInitialized get() = this::childAgeDialogBuilder.isInitialized
    // Shared between the activity (onClick/init) and the extracted location/profile extensions
    // (BasicInfoProfileBind.kt), so these must be class members, not file-private (AN-27).
    internal val selectedLocationIds = ArrayList<Int>()
    internal val selectedLocationNames = ArrayList<String>()

    internal lateinit var adapter1: RecyclerViewAdapter<BaseModel>
    var linearLayoutManager: LinearLayoutManager? = null
    lateinit var list: ArrayList<RolesResponse>
    internal lateinit var locationList: ArrayList<RolesResponse>
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null

    var openDialog = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_basic_info)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolBar()
        stopLocationUpdates()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finishAffinity()
        }
    }

    private fun setUpToolBar() {
        binding.toolBar.tvTitle.text = resources.getText(R.string.basic_info)
        binding.toolBar.ivBack.visibility = View.INVISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }
    private fun getLocations() {
        locationList = arrayListOf()
        locationList.addAll(
            listOf(
                RolesResponse().apply {
                    id = 1
                    name = getString(R.string.hong_kong)
                },
                RolesResponse().apply {
                    id = 119
                    name = getString(R.string.macau)
                }
            )
        )    }
    private fun init() {
        list = arrayListOf()
        nationalityList = arrayListOf()
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, true)
        getLocations()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)

        Utils.focusEditTextColorChange( binding.etSurname,this,false)
        Utils.focusEditTextColorChange( binding.etGivenName,this,false)
        binding.layoutNext.btnNext.text = ContextCompat.getString(this,R.string.next)
        binding.etSurname.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)

                        if (originalText != capitalizedText) {
                            // Update the EditText content without losing cursor position
                            binding.etSurname.setText(capitalizedText)
                            binding.etSurname.setSelection(capitalizedText.length)
                        }





































































































































































































































































































































































                    }
                    isUpdating = false
                }
                val name = s.toString().trim()
                if (name.isEmpty()) {
                    binding.tvErrorSurname.visibility = View.GONE
                    binding.etSurname.setBackgroundRes(R.drawable.editext_bg_white_round)
                } else if (name.isNotEmpty()) {
                    binding.tvErrorSurname.visibility = View.GONE
                    binding.etSurname.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                    binding.tvErrorSurname.text = resources.getString(R.string.please_enter_surname)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {

            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
        binding.etGivenName.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)

                        if (originalText != capitalizedText) {
                            // Update the EditText content without losing cursor position
                            binding.etGivenName.setText(capitalizedText)
                            binding.etGivenName.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
                val name = s.toString().trim()
                if (name.isEmpty()) {
                    binding.tvErrorGivenName.visibility = View.GONE
                    binding.etGivenName.setBackgroundRes(R.drawable.editext_bg_white_round)
                } else if (name.isNotEmpty()) {
                    binding.tvErrorGivenName.visibility = View.GONE
                    binding.etGivenName.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                    binding.tvErrorGivenName.text = resources.getString(R.string.please_enter_given_name)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {

            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
        setUpRecyclerView()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getNationality()
        }
    }

    private fun setUpRecyclerView() {
        val layoutManager = FlexboxLayoutManager(this)
        layoutManager.flexWrap = FlexWrap.WRAP
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        layoutManager.alignItems = AlignItems.FLEX_START
        binding.recyclerView1.layoutManager = layoutManager

//        linearLayoutManager = LinearLayoutManager(binding.root.context)
//        binding.recyclerView.layoutManager = linearLayoutManager
//        adapter = RecyclerViewAdapter(list, this, R.layout.item_likes_to)
//        binding.recyclerView.adapter = adapter
    }
    fun setOpenToWorkFromApi(apiValue: String?, isDialog:Boolean) {

        // 👉 NEW: Overseas rule
        if (!isLocalWorker()) {
            forceHongKongOnly()
            return
        }

        if (apiValue.isNullOrEmpty()) return

        val ids = apiValue.split(",")
            .mapNotNull { it.trim().toIntOrNull() }

        selectedLocationIds.clear()
        selectedLocationNames.clear()

        locationList.forEachIndexed { index, role ->
            val isMatched = role.id in ids
            role.isSelect = isMatched

            if (isMatched) {
                selectedLocationIds.add(role.id)
                selectedLocationNames.add(role.name)
            }
            if(isDialog) {
                adapterDialog.notifyItemChanged(index)
            }
        }

        updateOpenToWorkUI()
    }

    private fun updateOpenToWorkUI() {
        binding.txtOpenToWork.text =
            selectedLocationNames.joinToString(", ")

        binding.txtOpenToWork.setBackgroundRes(R.drawable.drawable_border_primary_bg)
    }
    internal fun forceHongKongOnly() {

        selectedLocationIds.clear()
        selectedLocationNames.clear()

        locationList.forEach {
            it.isSelect = it.id == 1   // Hong Kong only
            if (it.isSelect) {
                selectedLocationIds.add(it.id)
                selectedLocationNames.add(it.name)
            }
        }
        if(!isLocalWorker()) {
            binding.txtOpenToWork.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
        }
        updateOpenToWorkUI()
    }

    override fun onResume() {
        super.onResume()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.txtOpenToWork -> {
                openDialog = "Location"
                val list = if (isLocalWorker()) locationList else {
                    forceHongKongOnly()
                    ArrayList(locationList.filter { it.id == 1 })
                }
                if (isLocalWorker() && list.isNotEmpty()) {
                    childAgeDialog(getString(R.string.location), list)
                }
            }       R.id.btnNext -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    checkBasicFields()
                } else {
                    internetDialogShow()
                }
            }
        }
    }

    private fun getNationality() {
        val tempList = mutableListOf<RolesResponse>()
        tempList.addAll(
            listOf(
                RolesResponse().apply {
                    id = 71
                    name = getString(R.string.filipino)
                },
                RolesResponse().apply {
                    id = 95
                    name = getString(R.string.indonesian_nationality)
                }
            )
        )
        if (isLocalWorker()) {
            tempList.addAll(
                listOf(
                    RolesResponse().apply {
                        id = 198
                        name = getString(R.string.thai)
                    },
                    RolesResponse().apply {
                        id = 18
                        name = getString(R.string.bangladeshi)
                    }
                )
            )
        }
        nationalityList.clear()
        nationalityList.addAll(tempList)

        adapter1 = RecyclerViewAdapter(nationalityList, this, R.layout.item_nationality)
        binding.recyclerView1.itemAnimator = null
        binding.recyclerView1.adapter = adapter1

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getProfile()
        }
    }

    private fun checkBasicFields() {
        if (!StringUtility.validateString(binding.etSurname.text.toString().trim())) {
            binding.tvErrorSurname.visibility = View.VISIBLE
            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            binding.etSurname.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            binding.tvErrorSurname.text = resources.getString(R.string.please_enter_surname)
            binding.layoutNext.tvErrorMain.text = resources.getString(R.string.all_fields_required)
            scrollToPosition(binding.txtSurName, binding.nestedScroll)
            return
        }
        if (!StringUtility.validateString(binding.etGivenName.text.toString().trim())) {
            binding.tvErrorGivenName.visibility = View.VISIBLE
            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            binding.etGivenName.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            binding.tvErrorGivenName.text = resources.getString(R.string.please_enter_given_name)
            binding.layoutNext.tvErrorMain.text = resources.getString(R.string.all_fields_required)
            scrollToPosition(binding.txtGivenName, binding.nestedScroll)
            return
        }

        if (lastSelect == -1 && nationalityId==0) {
            binding.txtNationalityError.visibility = View.VISIBLE
            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            binding.layoutNext.tvErrorMain.text = resources.getString(R.string.all_fields_required)
            scrollToPosition(binding.textView, binding.nestedScroll)
            return
        }
        if ( selectedLocationIds.isEmpty()) {
            binding.txtOpenToWork.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtOpenToWork, binding.nestedScroll)
            return
        }
        //API call for verify Mobile
        if (StringUtility.validateString(
                binding.etSurname.text.toString().trim()
            ) && StringUtility.validateString(
                binding.etGivenName.text.toString().trim()
            )&& lastSelect != -1
        ) {
            updateBasicInfo()
        }
    }

    private fun updateBasicInfo() {
        requestBuilder.name = binding.etGivenName.text.toString().trim()
        requestBuilder.surname = binding.etSurname.text.toString().trim()
        requestBuilder.nationality = nationalityId
        requestBuilder.open_to_working_in = selectedLocationIds
        apiUpdateBasicInfo(requestBuilder)

//        if(!isLocalWorker()) {
//            startActivity(
//                Intent(
//                    this@BasicInfoActivity,
//                    PassportActivity::class.java
//                ).withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
//            )
//            startAct(this)
//        }else {

  //      }
    }

    private fun apiUpdateBasicInfo(requestBuilder: RequestBuilder) {
        userModel.updateBasicInfo(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    goToHomeScreen(it.data.dataObject)
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun goToHomeScreen(response: LoginResponse?) {
        if (response != null) {
            putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME,response.surname )
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 0)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME, response.name)
            startActivity(Intent(
                    this@BasicInfoActivity,
                    Step1Activity::class.java).withSerialized(Constants.INTENT_KEY_DATA, requestBuilder))
            startAct(this)
            finish()
        }else{
            onInfo(getString(R.string.something_went_wrong))
        }
    }


    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` !is RolesResponse) return
        
        // ================= LOCATION CLICK =================
        if (openDialog == "Location" && this::childAgeDialogBuilder.isInitialized  && childAgeDialog.isShowing) {
            handleLocationClick(`object`)
            return
        }

        // ================= NATIONALITY CLICK =================
        handleNationalityClick(`object`)
    }
}

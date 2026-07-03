package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
 
 
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySelectRoleBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager


@AndroidEntryPoint
class RoleSelectActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivitySelectRoleBinding
    lateinit var userModel: UserViewModel
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    var linearLayoutManager: LinearLayoutManager? = null
    lateinit var list: ArrayList<RolesResponse>
    private var roleSelect = false
    private var fromLanguage = true
    var from = ""

    private lateinit var internetAlertDialog: androidx.appcompat.app.AlertDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_select_role)
        binding.clickListener = this
        statusBarColor(R.color.white)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun init() {
        list = arrayListOf()
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            fromLanguage = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, true)        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            from = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO).toString()
        }
        list = arrayListOf()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setUpRecyclerView()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getRoles()
        }
    }

    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(binding.root.context)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(list, this, R.layout.item_roles)
        binding.recyclerView.adapter = adapter

    }

    // get Roles listing
    private fun getRoles() {
        userModel.getRolesList()
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        //  binding.shimmerLayout.startShimmer()
                        //  binding.shimmerLayout.visibility = View.VISIBLE
                        enableLoadingBar(true)
                    }
                    InternalStatus.SUCCESS -> {
                        //    binding.shimmerLayout.visibility = View.GONE
                        enableLoadingBar(false)
                        binding.nestedScroll.visibility = View.VISIBLE
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                binding.imvNext.visibility = View.VISIBLE
                                list.clear()
                                list.addAll(it.data.dataObject!!)
                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()
                            } else {
                                binding.imvNext.visibility = View.GONE
                                onInfo(it.data.message!!)
                            }
                        }
                    }

                    InternalStatus.ERROR -> {
                        binding.imvNext.visibility = View.GONE
                        binding.shimmerLayout.visibility = View.GONE
                        binding.nestedScroll.visibility = View.VISIBLE
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.card1 -> {
                    roleSelect = true
                    putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, `object`.id)
                    for (role in list) {
                        role.isSelect = role == `object`
                    }
                    //noinspection NotifyDataSetChanged
                    adapter.notifyDataSetChanged()
                }
            }
        }


    }

    private fun internetShow() {
        if (!internetAlertDialog.isShowing) {
            internetAlertDialog.show()
        }
        val btnRetry = internetAlertDialog.findViewById<TextView>(R.id.btnRetry) as TextView
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(internetAlertDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        internetAlertDialog.window?.attributes = lp
        btnRetry.setOnClickListener {
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                internetAlertDialog.dismiss()
                getRoles()
            }
        }
    }

    private fun internetDismiss() {
        if (internetAlertDialog.isShowing) {
            internetAlertDialog.dismiss()
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.imvNext -> {
                if (fromLanguage) {
                    if (roleSelect) {

                        if (MaidMatchApp.LANGUAGE_CODE == Constants.SIMPLIFIED_CHINESE_CODE) {
                            startActivity(
                                Intent(
                                    this@RoleSelectActivity,
                                    StartedActivity::class.java
                                )
                            )
                            startAct(this)
                        } else {
                            startActivity(
                                Intent(
                                    this@RoleSelectActivity,
                                    ConfirmHelperActivity::class.java
                                )
                            )
                            startAct(this)
                        }
                    }
                } else {
                    if (from == "Social") {
                        setResult(1001)
                        finish()
                        endAct(this@RoleSelectActivity)
                    } else {
                        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.EMPLOYEE) {
                            startActivity(
                                Intent(
                                    this@RoleSelectActivity,
                                    SignupEmployerActivity::class.java
                                )
                            )
                            startAct(this)
                        }else{
                            startActivity(
                                Intent(
                                    this@RoleSelectActivity,
                                    SignupWorkerActivity::class.java
                                )

                            )
                            startAct(this)
                        }

                    }
                }
            }

        }
    }

    override fun onResume() {
        super.onResume()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDismiss()
        } else {
            internetShow()
        }
    }


    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
}

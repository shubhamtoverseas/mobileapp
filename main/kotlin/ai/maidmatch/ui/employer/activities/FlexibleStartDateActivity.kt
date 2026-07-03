package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEmployeFlexibleStartBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager

@AndroidEntryPoint
class FlexibleStartDateActivity : BaseActivity(), OnItemClickListener<RolesResponse> {

    lateinit var binding: ActivityEmployeFlexibleStartBinding
    lateinit var list: ArrayList<RolesResponse>
    lateinit var viewModel: ApiViewModel
    private var flexibleStartDateId = -1
    private var lastFlexible = -1
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    var linearLayoutManager: LinearLayoutManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_employe__flexible_start)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun init() {
        list = ArrayList()
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            flexibleStartDateId = intent.getIntExtra(Constants.INTENT_KEY_DATA,0)
        }
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        binding.layoutDone.btnNext.text = getString(R.string.confirm)
        setupRecycleView()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getFlexibleDateList()
        }
    }

    private fun setupRecycleView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
        binding.recyclerView.adapter = adapter
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = ""
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
               finish()
            }
            R.id.btnNext -> {
                if(flexibleStartDateId!= -1) {
                    binding.layoutDone.tvErrorMain.visibility = View.GONE
                    setResult(
                        RESULT_OK,
                        Intent().putExtra(Constants.INTENT_KEY_DATA, flexibleStartDateId)
                    )
                    finish()
                }else{
                    binding.layoutDone.tvErrorMain.visibility = View.VISIBLE
                    binding.layoutDone.tvErrorMain.text = getString(R.string.please_select_one_of_them)
                }
            }
        }
    }
    private fun getFlexibleDateList() {
        viewModel.flexibleDateList(this).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)

                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    val response = result.data ?: return@observe
                    val isSuccess = response.status == true
                    val dataList = response.dataObject.orEmpty()

                    if (isSuccess && dataList.isNotEmpty()) {
                        list.apply {
                            clear()
                            addAll(dataList)
                        }
                        // Select previously chosen item or default first
                        val selectedItemIndex = list.indexOfFirst { it.id == flexibleStartDateId }
                            .takeIf { it != -1 } ?: 0
                        list.forEachIndexed { index, item ->
                            item.isSelect = index == selectedItemIndex
                        }
                        lastFlexible = selectedItemIndex
                        flexibleStartDateId = list[selectedItemIndex].id
                        //noinspection NotifyDataSetChanged
                        adapter.notifyDataSetChanged()
                        binding.layoutDone.btnNext.visibility = View.VISIBLE
                    } else {
                        binding.layoutDone.btnNext.visibility = View.GONE
                        onInfo(response.message.orEmpty())
                    }
                }

                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    binding.layoutDone.btnNext.visibility = View.GONE
                    processError(result.errorMessage, result.exception, result.statusCode)
                }

                InternalStatus.IDLE -> {
                    // No operation needed, or handle gracefully if required
                }
            }
        }
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        flexibleStartDateId = `object`.id
        adapter.resetListSelection()
        `object`.isSelect = true
        //noinspection NotifyDataSetChanged
        adapter.notifyDataSetChanged()
    }

}

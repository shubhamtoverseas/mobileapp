package ai.maidmatch.ui.employer.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentChatListBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ConversationListResponse
import ai.maidmatch.ui.main.activities.ChatActivity
import ai.maidmatch.ui.worker.activities.CustomerFeedbackActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.`object`.ChatPushEvents
import ai.maidmatch.`object`.ChatVisibilityManager
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch


@AndroidEntryPoint
class ChatListFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentChatListBinding
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    lateinit var viewModel: ApiViewModel
    private var conversationList: ArrayList<ConversationListResponse> = ArrayList()
    var linearLayoutManager: LinearLayoutManager? = null
    var app: MaidMatchApp? =null
    companion object {
        private const val ARG_TAB_INDEX = "tab_index"
        private const val ARG_CHAT_ID = "chat_id"
    }
    private var tabIndex: Int = 0
    private var chatID:Int = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabIndex = arguments?.getInt(ARG_TAB_INDEX, 0) ?: 0
        chatID = arguments?.getInt(ARG_CHAT_ID, 0) ?: 0
    }
    fun newInstance(tabIndex: Int, id:Int): ChatListFragment {
        val fragment = ChatListFragment()
        val args = Bundle()
        args.putInt(ARG_TAB_INDEX, tabIndex)
        args.putInt(ARG_CHAT_ID, id)
        fragment.arguments = args
        return fragment
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_chat_list, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
        binding.clickListener = this
        if(activity is HomeActivity) {
            (activity as HomeActivity).binding.toolbarLayout.tvRight.visibility = View.GONE
        }
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                ChatPushEvents.chatCountUpdated.collect {
                    getAllConversation(false)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        init()

    }
    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        binding.mcv.setOnClickListener(this)
        setUpRecyclerView()
        ChatVisibilityManager.isChatScreenVisible = true
        DataStoreUtils.putIntDataInPreferences(Constants.KEY_NOTIFICATION_CHAT, 0, requireContext())
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            getAllConversation(true)
        }
    }



    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(conversationList, this, R.layout.item_chat_list)
        binding.recyclerView.adapter = adapter
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.mcv -> {
                switchActivity(Intent(requireContext(), CustomerFeedbackActivity::class.java))
            }
        }
    }

   override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is ConversationListResponse) {
            when (view.id) {
                R.id.llMain -> {
                    resultLauncher.launch(
                        ChatActivity.intent(requireContext(), chatItem = `object`)
                    )
                    startAct(requireContext())
                }
            }
        }
    }


    //Fetch all conversations
    private fun getAllConversation(initialLoad:Boolean) {
        val requireBuilder = RequestBuilder()
        requireBuilder.platform = "app"
        requireBuilder.limit= 10
        requireBuilder.page = 1

        viewModel.allConversations(requireActivity(), requireBuilder)
            .observe(requireActivity()) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        if(initialLoad){
                            binding.recyclerView.visibility = View.GONE
                            binding.rlBottom.visibility = View.GONE
                            binding.shimmerLayout.visibility = View.VISIBLE
                            binding.shimmerLayout.startShimmer()
                        }

                    }
                    InternalStatus.SUCCESS -> {
                        // Always hide the shimmer once a result arrives — stopShimmer() alone only
                        // halts the animation, leaving the static skeleton rows visible (they were
                        // showing behind the empty state on non-initial loads). Hide it regardless of
                        // initialLoad so the empty/list state never renders on top of the skeletons.
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        if(initialLoad) {
                            binding.rlBottom.visibility = View.VISIBLE
                            binding.recyclerView.visibility = View.VISIBLE
                        }
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                conversationList.clear()
                                conversationList.addAll(it.data.dataObject!!)
                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()

                                if (conversationList.isNotEmpty()) {
                                    binding.txtNoData.visibility = View.GONE
                                    binding.imvNoData.visibility = View.GONE
                                    binding.recyclerView.visibility = View.VISIBLE
                                    if(chatID>0){
                                        for(item in conversationList){
                                            if(item.id == chatID){
                                                chatID =0
                                                openChat(chatItem = item)
                                            }
                                        }
                                    }
                                } else {
                                    binding.txtNoData.visibility = View.VISIBLE
                                    binding.imvNoData.visibility = View.VISIBLE
                                    binding.recyclerView.visibility = View.GONE
                                    binding.shimmerLayout.stopShimmer()
                                    binding.shimmerLayout.visibility = View.GONE
                                }

                            }
                        } else {
                            binding.txtNoData.visibility = View.VISIBLE
                            binding.imvNoData.visibility = View.VISIBLE
                            binding.recyclerView.visibility = View.GONE
                            binding.shimmerLayout.stopShimmer()
                            binding.shimmerLayout.visibility = View.GONE
                            onInfo(it.data!!.message!!)
                        }
                    }
                    InternalStatus.ERROR -> {
                        binding.txtNoData.visibility = View.VISIBLE
                        binding.imvNoData.visibility = View.VISIBLE
                        binding.recyclerView.visibility = View.GONE
                        enableLoadingBar(false)
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        processError(it.errorMessage, it.exception, it.statusCode)
                          // Log.e(TAG, "error exception: "+it.exception)
                    }
                    InternalStatus.IDLE -> {
                            // no-op
                    }
                }
            }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1002) {
                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                    getAllConversation(false)
                }
            }
        }

    override fun onDestroy() {
        super.onDestroy()
        ChatVisibilityManager.isChatScreenVisible = false
    }
}

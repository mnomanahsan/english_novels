package com.novels.book.stories.fragment

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.novels.book.stories.Apis.RetrofitClient
import com.novels.book.stories.R
import com.novels.book.stories.View_mode.HomeViewModel
import com.novels.book.stories.adapters.CategNovelListAdapter
import com.novels.book.stories.adapters.HomeCategsAdapter
import com.novels.book.stories.databinding.FragmentHomeFragmentBinding
import com.novels.book.stories.models.HomeCategory
import com.novels.book.stories.models.NovelsList
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.utils.Admobutils
import com.novels.book.stories.viewmodel_factory.HomeViewModelFac
import kotlin.collections.forEach

class HomeFragment : Fragment() {

    lateinit var binding: FragmentHomeFragmentBinding
    lateinit var repo: NovelsNetworkRepository
    lateinit var viewmodel: HomeViewModel

    val slider_list: ArrayList<NovelsList> = ArrayList()
    val homeCategList: ArrayList<HomeCategory> = ArrayList()

    lateinit var searchadapter: CategNovelListAdapter


    val search_list: ArrayList<NovelsList> = ArrayList()

    lateinit var HomeCategAdapter: HomeCategsAdapter

    private var isHomeLoaded = false
    private var isSliderLoaded = false
    private var isPopularLoaded = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentHomeFragmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = NovelsNetworkRepository(RetrofitClient.api)
        viewmodel = ViewModelProvider(
            requireActivity(),
            HomeViewModelFac(repo)
        )[HomeViewModel::class.java]


    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ///// toolbar text
//        binding.toolBar.toolbarText.text=getString(R.string.app_name_short)

//        / shimmer
       /* binding.shimmerLayout.startShimmer()
        binding.MainLayout.visibility = View.GONE
        binding.shimmerLayout.visibility = View.VISIBLE*/

        // init search adapters
        searchadapter = CategNovelListAdapter(search_list, requireActivity())
        binding.rcvSearchNovels.adapter=searchadapter

        ///// Homeadapter
        HomeCategAdapter = HomeCategsAdapter(homeCategList, requireActivity())
        binding.rcvHomeCategs.adapter = HomeCategAdapter

        val currentState = viewmodel.homecategLD.value

        setHomeLoading(currentState !is Response.Success)

        init_observers()
        searchNovel()

        if (
            currentState !is Response.Success &&
            currentState !is Response.Loading
        ) {
            viewmodel.load_home()
        }

//        init_observers()
//        viewmodel.load_home()
//
//        searchNovel()


    }

//    fun init_observers() {
//        viewmodel.homecategLD.observe(viewLifecycleOwner)
//        {
//            when (it) {
//                is Response.Success -> {
//                    val templist = it.data
//                    homeCategList.clear()
//                    templist?.forEach {
//                        homeCategList.add(it)
//                    }
//                    HomeCategAdapter.notifyDataSetChanged()
//                    binding.shimmerLayout.stopShimmer()
//                    binding.MainLayout.visibility = View.VISIBLE
//                    binding.shimmerLayout.visibility = View.GONE
//                }
//
//                is Response.Loading -> {
//                    binding.shimmerLayout.startShimmer()
//                    binding.MainLayout.visibility = View.GONE
//                    binding.shimmerLayout.visibility = View.VISIBLE
//                }
//
//                is Response.Error -> {
//                    Log.d("homeres", it.toString())
//                    binding.shimmerLayout.stopShimmer()
//                    binding.MainLayout.visibility = View.VISIBLE
//                    binding.shimmerLayout.visibility = View.GONE
//                }
//            }
//        }
//
//    }

    private fun init_observers() {
        viewmodel.homecategLD.observe(viewLifecycleOwner) { response ->
            when (response) {
                is Response.Success -> {
                    homeCategList.clear()

                    response.data?.let {
                        homeCategList.addAll(it)
                    }

                    HomeCategAdapter.notifyDataSetChanged()
                    setHomeLoading(false)
                }

                is Response.Loading -> {
                    setHomeLoading(true)
                }

                is Response.Error -> {
                    setHomeLoading(false)

                    Toast.makeText(
                        requireContext(),
                        "Unable to load novels. Please try again.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun hideKeyboard() {
        val v = requireActivity().currentFocus ?: return
        val imm =
            requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(v.windowToken, 0)
    }

    fun initSearchObservers() {
        viewmodel.searchLD.observe(viewLifecycleOwner) {
            when (it) {
                is Response.Success -> {
                    val templist = it.data
                    search_list.clear()
                    templist?.forEach {
                        search_list.add(it)
                    }
                    if (search_list.isEmpty()) {
                        Log.d("sr", "is empty")
                        binding.notFoundLayout.notFText.text = "Novel Not Found Try Any Other"
                        binding.loadingLayout.root.visibility = View.GONE
                        binding.notFoundLayout.root.visibility = View.VISIBLE
                        binding.rcvSearchNovels.visibility = View.GONE
                    } else {
                        Log.d("sr", "not empty")
                        binding.loadingLayout.root.visibility = View.GONE
                        binding.notFoundLayout.root.visibility = View.GONE
                        binding.rcvSearchNovels.visibility = View.VISIBLE
                        searchadapter.notifyDataSetChanged()
                    }
                }

                is Response.Loading -> {
                    Log.d("sr", "loading")
                    binding.loadingLayout.root.visibility = View.VISIBLE
                    binding.notFoundLayout.root.visibility = View.GONE
                    binding.rcvSearchNovels.visibility = View.GONE
                }

                is Response.Error -> {
                    binding.notFoundLayout.notFText.text = "Novel Not Found Try Any Other"
                    binding.loadingLayout.root.visibility = View.GONE
                    binding.notFoundLayout.root.visibility = View.VISIBLE
                    binding.rcvSearchNovels.visibility = View.GONE

                }
            }
        }
    }


    fun searchNovel() {
        // Observe only once per Fragment view.
        initSearchObservers()

        binding.searchLayout.btnSearchSubmit.setOnClickListener {
            if (binding.searchDataLayout.visibility == View.VISIBLE) {
                showHomeMode()
            } else {
                submitSearch()
            }
        }

        binding.searchLayout.etSearchInput.setOnEditorActionListener {
                _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch()
                true
            } else {
                false
            }
        }
    }

    private fun submitSearch() {
        val query = binding.searchLayout.etSearchInput.text
            ?.toString()
            ?.trim()
            .orEmpty()

        if (query.isBlank()) {
            binding.searchLayout.etSearchInput.error =
                "Enter a novel or author name"

            binding.searchLayout.etSearchInput.requestFocus()
            return
        }

        // Keep a reference to this view, so a delayed ad callback
        // cannot update a destroyed or recreated Fragment view.
        val searchView = binding.root

        Admobutils.handleClick(
            requireActivity(),
            getString(R.string.INTERSID)
        ) {
            if (isAdded && view === searchView) {
                showSearchMode()
                hideKeyboard()

                // Reset previous results immediately.
                binding.loadingLayout.root.visibility = View.VISIBLE
                binding.notFoundLayout.root.visibility = View.GONE
                binding.rcvSearchNovels.visibility = View.GONE

                viewmodel.searchNovel(query)
            }
        }
    }

    private fun showHomeMode() {
        hideKeyboard()

        binding.rcvHomeCategs.visibility = View.VISIBLE
        binding.searchDataLayout.visibility = View.GONE

        binding.searchLayout.etSearchInput.apply {
            text?.clear()
            error = null
        }

        binding.searchLayout.btnSearchSubmit.apply {
            setImageResource(R.drawable.ic_search)
            contentDescription = "Search novels"
        }
    }

    private fun showSearchMode() {
        binding.rcvHomeCategs.visibility = View.GONE
        binding.searchDataLayout.visibility = View.VISIBLE

        binding.searchLayout.btnSearchSubmit.apply {
            setImageResource(R.drawable.ic_close)
            contentDescription = "Close search results"
        }
    }

    override fun onResume() {
        super.onResume()

        if (binding.shimmerLayout.visibility == View.VISIBLE) {
            binding.shimmerLayout.startShimmer()
        }
    }

    override fun onPause() {
        binding.shimmerLayout.stopShimmer()
        super.onPause()
    }


    private fun setHomeLoading(loading: Boolean) {
        val showShimmer = loading && homeCategList.isEmpty()

        binding.MainLayout.visibility =
            if (showShimmer) View.GONE else View.VISIBLE

        binding.shimmerLayout.visibility =
            if (showShimmer) View.VISIBLE else View.GONE

        if (showShimmer) {
            if (isResumed) {
                binding.shimmerLayout.startShimmer()
            }
        } else {
            binding.shimmerLayout.stopShimmer()
        }
    }


    fun retryFailedRequests() {
        if (!::viewmodel.isInitialized || view == null) return
        if (viewmodel.homecategLD.value is Response.Error) viewmodel.load_home()
        if (binding.searchDataLayout.visibility == View.VISIBLE &&
            viewmodel.searchLD.value is Response.Error
        ) {
            val query = binding.searchLayout.etSearchInput.text?.toString()?.trim().orEmpty()
            if (query.isNotBlank()) viewmodel.searchNovel(query)
        }
    }

    fun reloadHome() {
        viewmodel.load_home()
    }

}
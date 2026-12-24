package com.novels.book.stories.fragment


import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import com.novels.book.stories.Apis.RetrofitClient
import com.novels.book.stories.View_mode.CategoriesViewModel
import com.novels.book.stories.adapters.CategoryAdapter
import com.novels.book.stories.databinding.FragmentLibraryFragmentBinding
import com.novels.book.stories.models.CategoriesModel
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.viewmodel_factory.CategoriesViewModelFac


class CategoriesFragment : Fragment() {

    lateinit var binding: FragmentLibraryFragmentBinding

    lateinit var repo: NovelsNetworkRepository
    lateinit var viewmodel: CategoriesViewModel

    val categ_list_list: ArrayList<CategoriesModel> = ArrayList()

    lateinit var adapter: CategoryAdapter


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentLibraryFragmentBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ///// toolbar text
        binding.toolbar.toolbarText.text="All Categories"

        /// add text to no found
        binding.notFoundLayout.notFText.text="No Category Found"

        /// init adapter
        adapter= CategoryAdapter(categ_list_list,requireActivity())
        binding.rcvCateg.adapter=adapter

        repo = NovelsNetworkRepository(RetrofitClient.api)
        viewmodel = ViewModelProvider(
            requireActivity(),
            CategoriesViewModelFac(repo)
        )[CategoriesViewModel::class.java]
        init_observe()
        viewmodel.loadCategories()
    }

    fun init_observe() {
        viewmodel.catagoriesLD.observe(viewLifecycleOwner)
        {
            when (it) {
                is Response.Success -> {
                    val templist=it.data
                    categ_list_list.clear()
                    templist?.forEach {
                        categ_list_list.add(it)
                    }
                    if (categ_list_list.isEmpty())
                    {
                        Log.e("categ", "Failed to fetch data: ${categ_list_list}")
                        binding.notFoundLayout.root.visibility= View.VISIBLE
                        binding.rcvCateg.visibility= View.GONE
                    }
                    else
                    {
                        binding.notFoundLayout.root.visibility= View.GONE
                        binding.rcvCateg.visibility= View.VISIBLE
                    }
                    adapter.notifyDataSetChanged()
                    binding.loadingLayout.root.visibility= View.GONE

                }
                is Response.Loading -> {
                    binding.loadingLayout.root.visibility= View.VISIBLE
                    binding.notFoundLayout.root.visibility= View.GONE
                    binding.rcvCateg.visibility= View.GONE
                }
                is Response.Error -> {
                    binding.loadingLayout.root.visibility= View.GONE
                    binding.notFoundLayout.root.visibility= View.VISIBLE
                    binding.rcvCateg.visibility= View.GONE
                }
            }
        }
    }

    fun retryFailedRequests() {
        if (::viewmodel.isInitialized && view != null &&
            viewmodel.catagoriesLD.value is Response.Error
        ) {
            viewmodel.loadCategories()
        }
    }

    override fun onResume() {
        super.onResume()
        viewmodel.loadCategories()
    }
}
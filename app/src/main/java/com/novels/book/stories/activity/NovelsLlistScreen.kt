package com.novels.book.stories.activity

import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import com.novels.book.stories.Apis.RetrofitClient
import com.novels.book.stories.R
import com.novels.book.stories.View_mode.NovelsListViewModel
import com.novels.book.stories.adapters.CategNovelListAdapter
import com.novels.book.stories.databinding.ActivityNovelsListScreenBinding
import com.novels.book.stories.models.NovelsList
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.utils.Admobutils
import com.novels.book.stories.viewmodel_factory.NovelsListViewModelFac

class NovelsLlistScreen : BaseActivity() {
    lateinit var binding: ActivityNovelsListScreenBinding
    lateinit var repo: NovelsNetworkRepository
    lateinit var viewmodel: NovelsListViewModel

    var id: Int = -1

    val novels_list: ArrayList<NovelsList> = ArrayList()

    lateinit var adapter: CategNovelListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNovelsListScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ///// edge to edge
        setupEdgeToEdge(binding.root)

        /// back button
        binding.toolbar.toolbarBackBtn.setOnClickListener {
            Admobutils.handleClick(this, getString(R.string.INTERSID))
            { finish() }
        }
        /// add text to no found
        binding.notFoundLayout.notFText.text = "Novels not available yet"

        /// init adapter
        adapter = CategNovelListAdapter(novels_list, this@NovelsLlistScreen)
        binding.rcvNovels.adapter = adapter

        /// geting id
        id = intent.getIntExtra("id", 0)
        val categname=intent.getStringExtra("name").toString()
        binding.toolbar.tvToolbarTitle.text=categname
        repo = NovelsNetworkRepository(apiService = RetrofitClient.api)
        viewmodel = ViewModelProvider(
            this@NovelsLlistScreen, NovelsListViewModelFac(repo)
        )[NovelsListViewModel::class.java]
        observer_data()
        if (id >= 0) {
            viewmodel.loadNovelsList(id)
        }
    }

    override fun onInternetRestored() {
        if (::viewmodel.isInitialized && id >= 0 &&
            viewmodel.NovelsListLD.value is Response.Error
        ) {
            viewmodel.loadNovelsList(id)
        }
    }

    fun observer_data() {
        viewmodel.NovelsListLD.observe(this@NovelsLlistScreen)
        {
            when (it) {
                is Response.Success -> {
                    val templist = it.data
                    novels_list.clear()
                    templist?.forEach {
                        novels_list.add(it)
                    }
                    if (novels_list.isEmpty()) {
                        binding.notFoundLayout.root.visibility = View.VISIBLE
                        binding.rcvNovels.visibility = View.GONE
                    } else {
                        binding.notFoundLayout.root.visibility = View.GONE
                        binding.rcvNovels.visibility = View.VISIBLE
                    }
                    adapter.notifyDataSetChanged()
                    binding.loadingLayout.root.visibility = View.GONE
                }

                is Response.Loading -> {
                    binding.loadingLayout.root.visibility = View.VISIBLE
                    binding.notFoundLayout.root.visibility = View.GONE
                    binding.rcvNovels.visibility = View.GONE
                }

                is Response.Error -> {
                    binding.loadingLayout.root.visibility = View.GONE
                    binding.notFoundLayout.root.visibility = View.VISIBLE
                    binding.rcvNovels.visibility = View.GONE
                }
            }
        }
    }
}
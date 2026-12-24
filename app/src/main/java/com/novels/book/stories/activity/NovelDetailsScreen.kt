package com.novels.book.stories.activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.novels.book.stories.Apis.RetrofitClient
import com.novels.book.stories.R
import com.novels.book.stories.View_mode.NovelDetailViewModel
import com.novels.book.stories.View_mode.FavViewModel
import com.novels.book.stories.databinding.ActivityNovelDetailsScreenBinding
import com.novels.book.stories.models.NovelDetails
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.repository.FavRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.room_db.App_Db
import com.novels.book.stories.room_db.entity.fav_novel
import com.novels.book.stories.utils.Admobutils
import com.novels.book.stories.viewmodel_factory.NovelDetailViewModelFac
import com.novels.book.stories.viewmodel_factory.FavViewModelFac
import kotlinx.coroutines.launch

class NovelDetailsScreen : BaseActivity() {
    lateinit var binding: ActivityNovelDetailsScreenBinding
    lateinit var repo: NovelsNetworkRepository
    lateinit var viewmodel: NovelDetailViewModel

    lateinit var favrepo: FavRepository
    lateinit var fav_viewmodel: FavViewModel

    private var is_fav = false

    var id: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNovelDetailsScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ///// edge to edge
        setupEdgeToEdge(binding.root)

        ////// native ad
        Admobutils.loadNativeAd(this@NovelDetailsScreen, getString(R.string.NATIVEID))

        /// back button
        binding.toolbar.toolbarBackBtn.setOnClickListener {
            Admobutils.handleClick(this, getString(R.string.INTERSID))
            {finish() }}
        binding.toolbar.tvToolbarTitle.text="Novel Details"
        /// add text to no found
        binding.llNoData.notFText.text = "Novels not Found"

        //// fav repo
        val database = App_Db.getDB(this@NovelDetailsScreen)
        favrepo = FavRepository(database.fav_nov_dao())
        fav_viewmodel = ViewModelProvider(
            this@NovelDetailsScreen,
            FavViewModelFac(favrepo)
        )[FavViewModel::class.java]


//        /// geting id
        id = intent.getIntExtra("id", 0)
        fav_button_ui(id)
//
        //// check fav
        lifecycleScope.launch { is_fav = fav_viewmodel.checkFavNovel(id) }


        repo = NovelsNetworkRepository(apiService = RetrofitClient.api)
        viewmodel = ViewModelProvider(
            this@NovelDetailsScreen, NovelDetailViewModelFac(repo)
        )[NovelDetailViewModel::class.java]
        observer_data()
        if (id != 0) {
            viewmodel.loadNovelDetail(id)
        }
    }

    override fun onInternetRestored() {
        if (::viewmodel.isInitialized && id != 0 &&
            viewmodel.NovelsDetailLD.value is Response.Error
        ) {
            viewmodel.loadNovelDetail(id)
        }
    }

    fun observer_data() {
        viewmodel.NovelsDetailLD.observe(this@NovelDetailsScreen)
        {
            when (it) {
                is Response.Success -> {

                    if (it.data != null) {
                        Log.d("novel",it.data.toString())
                        update_ui(it.data!!)
                        binding.llNoData.root.visibility = View.GONE
                        binding.nsView.visibility = View.VISIBLE

                    } else {
                        binding.llNoData.root.visibility = View.VISIBLE
                        binding.nsView.visibility = View.GONE
                    }
                    binding.loadingLayout.visibility = View.GONE
                }


                is Response.Loading -> {
                    binding.loadingLayout.visibility = View.VISIBLE
                    binding.llNoData.root.visibility = View.GONE
                    binding.nsView.visibility = View.GONE
                }

                is Response.Error -> {
                    binding.loadingLayout.visibility = View.GONE
                    binding.llNoData.root.visibility = View.VISIBLE
                    binding.nsView.visibility = View.GONE
                }
            }
        }
    }

    fun update_ui(data: NovelDetails) {
        Log.d("novel",data.toString())
        Glide.with(this@NovelDetailsScreen).load(data.cover_image)
            .placeholder(R.drawable.ic_placeholder_port)
            .error(R.drawable.ic_placeholder_port)
            .into(binding.ivNovelCover)
        binding.tvNovelName.text = data.title
        binding.tvNovelAuthor.text = data.author
        binding.tvViewsNovel.text = "${data.views}K"
//        binding.tvRatingValue.text = "★ ${data.rate}"
        binding.tvNovelSummary.text = data.summary
        binding.tvNovelChaps.text = "Chaps ${data.episodes.size}"
        binding.tvCategName.text=data.category_name
        binding.tvStatusText.text=data.status
//        binding.tvCateg.text = data.category_name



        ///// read_button
        binding.readButton.setOnClickListener {
            Admobutils.handleClick(this, getString(R.string.INTERSID))
            {
            val intent = Intent(this@NovelDetailsScreen, ChapsListScreen::class.java)
            intent.putExtra("novel", data)
            startActivity(intent)
        }}

        // add to frav
        binding.llFavourite.setOnClickListener {
            Admobutils.handleClick(this, getString(R.string.INTERSID))
            { ad_fav_novel(data) }
        }
    }
//
    fun fav_button_ui(id: Int) {
        lifecycleScope.launch {
            if(fav_viewmodel.checkFavNovel(id))
            {
                binding.ivFav.setImageResource(R.drawable.icfillfav)
            }
            else
            {
                binding.ivFav.setImageResource(R.drawable.icemptyfav)
            }
        }
    }


    fun ad_fav_novel(data: NovelDetails) {
        lifecycleScope.launch {
            try {
                val novel_tofav = fav_novel(
                    novId = data.id,
                    title = data.title,
                    author = data.author,
                    views = data.views,
                    rate = data.rate,
                    cover_image = data.cover_image,
                    category_name = data.category_name,
                )
                if (!fav_viewmodel.checkFavNovel(data.id))
                {
                    fav_viewmodel.adNovelfav(novel_tofav)
                    Toast.makeText(this@NovelDetailsScreen, "Added To Favorite", Toast.LENGTH_SHORT)
                        .show()
                }
                else
                {
                    fav_viewmodel.delFeavNovel(novel_tofav)
                    Toast.makeText(this@NovelDetailsScreen, "Remove Favorite", Toast.LENGTH_SHORT)
                        .show()
                }
                fav_button_ui(data.id)

            } catch (e: Exception) {
                Log.d("fav", e.toString())
            }
        }
    }
}
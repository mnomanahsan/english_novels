package com.novels.book.stories.activity

import android.Manifest
import android.app.Dialog
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.novels.book.stories.R
import com.novels.book.stories.databinding.ActivityMainBinding
import com.novels.book.stories.fragment.CategoriesFragment
import com.novels.book.stories.fragment.DownloadsFragment
import com.novels.book.stories.fragment.FavFragment
import com.novels.book.stories.fragment.HomeFragment
import com.novels.book.stories.fragment.SettingFragment
import com.novels.book.stories.utils.AdEligibility
import com.novels.book.stories.utils.AdFreePassUtils
import com.novels.book.stories.utils.Admobutils
import com.novels.book.stories.utils.NoInternet
import com.novels.book.stories.utils.FirebaseUtils
import com.novels.book.stories.utils.RewardAdUtils

class MainActivity : BaseActivity() {

    lateinit var binding: ActivityMainBinding

    private lateinit var networkUtils: NoInternet
    
    private var activeFragment: Fragment? = null


    // ✅ Cache all fragments - create once, reuse forever
    private var homeFragment: HomeFragment? = null
    private var libraryFragment: CategoriesFragment? = null
    private var favFragment: FavFragment? = null
    private var downloadFragment: DownloadsFragment? = null
    private var settingFragment: SettingFragment? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission Granted
        } else {
            // Permission Denied / Cancel
        }
    }


    private var navigationRequestId = 0

    protected override val enableInternetListener: Boolean = false


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ///// edge to edge
        setupMainActivityEdgeToEdge(binding.root)

        //// banner ad
        Admobutils.BannerAd(this@MainActivity, getString(R.string.BANNERID))


//        networkUtils = NoInternet(this@MainActivity)
        networkUtils = NoInternet(
            context = this@MainActivity,
            onInternetAvailable = { refreshOnlineConfiguration() }
        ) {
            if (
                !isFinishing &&
                !isDestroyed &&
                !supportFragmentManager.isStateSaved
            ) {
                navigationRequestId++

                // Go Offline: directly Downloads open karo.
                switchFragment { getDownloadFragment() }
                binding.bottomNavig.selectedItemId = R.id.download_id
            }
        }

        //// bottom navig
        binding.bottomNavig.itemActiveIndicatorColor =
            ColorStateList.valueOf(
                Color.TRANSPARENT
            )
        //// notification
        askNotificationPermission()
        restoreFragments()

        if (activeFragment == null) {
            switchFragment { getHomeFragment() }
        }


//        val onBackPressedCallback: OnBackPressedCallback = object : OnBackPressedCallback(true) {
//            override fun handleOnBackPressed() {
//                when (activeFragment) {
//                    is HomeFragment -> {
//                        exitdialog()
//                    }
//
//                    else -> {
//                        binding.bottomNavig.selectedItemId = R.id.explore_id
//                    }
//                }
//            }
//        }
//        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
//        val onBackPressedCallback = object : OnBackPressedCallback(true) {
//
//            override fun handleOnBackPressed() {
//                if (
//                    activeFragment is HomeFragment ||
//                    (
//                            activeFragment is DownloadsFragment &&
//                                    !networkUtils.isInternetConnected()
//                            )
//                ) {
//                } else {
//                    // Pehle Home open karo.
//
//                        // Cancel any older pending navigation callback.
//                        navigationRequestId++
//
//                        switchFragment { getHomeFragment() }
//                        binding.bottomNavig.selectedItemId = R.id.explore_id
//
//                }
//            }
//        }

        val onBackPressedCallback = object : OnBackPressedCallback(true) {

            override fun handleOnBackPressed() {
                if (
                    activeFragment is HomeFragment ||
                    (
                            activeFragment is DownloadsFragment &&
                                    !networkUtils.isInternetConnected()
                            )
                ) {
                    exitdialog()
                } else {
                    navigationRequestId++

                    switchFragment { getHomeFragment() }
                    binding.bottomNavig.selectedItemId = R.id.explore_id
                }
            }
        }

        onBackPressedDispatcher.addCallback(
            this,
            onBackPressedCallback
        )


        setupBottomNavigation()

        if (
            savedInstanceState == null &&
            intent.getBooleanExtra("open_downloads", false)
        ) {
            navigationRequestId++

            switchFragment { getDownloadFragment() }
            binding.bottomNavig.selectedItemId = R.id.download_id

            intent.removeExtra("open_downloads")
        }

//        if (
//            savedInstanceState == null &&
//            activeFragment !is DownloadsFragment &&
//            networkUtils.isInternetConnected() &&
//            AdEligibility.canShowAds(this)
//        ) {
//            binding.root.post {
//                if (
//                    !isFinishing &&
//                    !isDestroyed &&
//                    lifecycle.currentState.isAtLeast(
//                        androidx.lifecycle.Lifecycle.State.RESUMED
//                    ) &&
//                    networkUtils.isInternetConnected() &&
//                    AdEligibility.canShowAds(this)
//                ) {
//                    showAdFreePassDialog()
//                }
//            }
//        }

//        if (
//            savedInstanceState == null &&
//            activeFragment !is DownloadsFragment &&
//            networkUtils.isInternetConnected() &&
//            AdEligibility.canShowAds(this)
//        ) {
//            binding.root.post {
//                if (
//                    !isFinishing &&
//                    !isDestroyed &&
//                    lifecycle.currentState.isAtLeast(
//                        androidx.lifecycle.Lifecycle.State.RESUMED
//                    ) &&
//                    networkUtils.isInternetConnected() &&
//                    AdEligibility.canShowAds(this)
//                ) {
//                    showAdFreePassDialog()
//                }
//            }
//        }

    }

    private var passOfferHandled = false

    override fun onPostResume() {
        super.onPostResume()

        if (
            passOfferHandled ||
            isFinishing ||
            isDestroyed ||
            supportFragmentManager.isStateSaved ||
            activeFragment !is HomeFragment ||
            !networkUtils.isInternetConnected() ||
            !AdEligibility.canShowAds(this)
        ) {
            return
        }

        passOfferHandled = true
        showAdFreePassDialog()
    }


//    private fun setupBottomNavigation() {
//        binding.bottomNavig.setOnItemSelectedListener { item ->
//            Admobutils.handleClick(this@MainActivity, getString(R.string.INTERSID)) {
//                when (item.itemId) {
//                    R.id.explore_id -> switchFragment { getHomeFragment() }
//                    R.id.library_id -> switchFragment { getLibraryFragment() }
//                    R.id.favourite_id -> switchFragment { getFavFragment() }
//                    R.id.download_id -> switchFragment { getDownloadFragment() }
//                    R.id.setting_id -> switchFragment { getSettingFragment() }
//                }
//            }
//
//            true
//        }
//    }


    private fun setupBottomNavigation() {
        binding.bottomNavig.setOnItemSelectedListener { item ->

            val targetId = item.itemId

            val fragmentProvider: () -> Fragment = when (targetId) {
                R.id.explore_id -> ({ getHomeFragment() })
                R.id.library_id -> ({ getLibraryFragment() })
                R.id.favourite_id -> ({ getFavFragment() })
                R.id.download_id -> ({ getDownloadFragment() })
                R.id.setting_id -> ({ getSettingFragment() })

                else -> return@setOnItemSelectedListener false
            }

            // Latest tap invalidates any older pending ad callback.
            navigationRequestId++
            val currentRequest = navigationRequestId

            val alreadyActive = when (targetId) {
                R.id.explore_id -> activeFragment is HomeFragment
                R.id.library_id -> activeFragment is CategoriesFragment
                R.id.favourite_id -> activeFragment is FavFragment
                R.id.download_id -> activeFragment is DownloadsFragment
                R.id.setting_id -> activeFragment is SettingFragment
                else -> false
            }

            if (alreadyActive) {
                return@setOnItemSelectedListener true
            }
            if (!networkUtils.isInternetConnected()) {
                switchFragment(fragmentProvider)
                return@setOnItemSelectedListener true
            }

            Admobutils.handleClick(
                this@MainActivity,
                getString(R.string.INTERSID)
            ) {
                runOnUiThread {
                    if (
                        currentRequest == navigationRequestId &&
                        !isFinishing &&
                        !isDestroyed &&
                        !supportFragmentManager.isStateSaved
                    ) {
                        switchFragment(fragmentProvider)
                    }
                }
            }

            true
        }

        binding.bottomNavig.setOnItemReselectedListener {
            // No extra action on repeated taps.
        }
    }
    // ✅ Get or create fragments (lazy initialization)
    private fun getHomeFragment(): HomeFragment {
        if (homeFragment == null) {
            homeFragment = HomeFragment()
        }
        return homeFragment!!
    }


    private fun getLibraryFragment(): CategoriesFragment {
        if (libraryFragment == null) {
            libraryFragment = CategoriesFragment()
        }
        return libraryFragment!!
    }

    private fun getFavFragment(): FavFragment {
        if (favFragment == null) {
            favFragment = FavFragment()
        }
        return favFragment!!
    }

    private fun getDownloadFragment(): DownloadsFragment {
        if (downloadFragment == null) {
            downloadFragment = DownloadsFragment()
        }
        return downloadFragment!!
    }

    private fun getSettingFragment(): SettingFragment {
        if (settingFragment == null) {
            settingFragment = SettingFragment()
        }
        return settingFragment!!
    }

    // ✅ CRITICAL: Use show/hide instead of replace
    private fun switchFragment(
        fragmentProvider: () -> Fragment
    ) {
        val manager = supportFragmentManager

        if (isFinishing || isDestroyed || manager.isStateSaved) {
            return
        }

        val newFragment = fragmentProvider()

        if (newFragment === activeFragment) return

        val shouldReloadHome =
            activeFragment != null &&
                    activeFragment !is HomeFragment &&
                    newFragment is HomeFragment &&
                    newFragment.isAdded

        manager.beginTransaction().apply {
            setReorderingAllowed(true)

            activeFragment?.let { current ->
                hide(current)

                setMaxLifecycle(
                    current,
                    androidx.lifecycle.Lifecycle.State.STARTED
                )
            }

            if (newFragment.isAdded) {
                show(newFragment)
            } else {
                add(
                    R.id.frame_view,
                    newFragment,
                    newFragment.javaClass.simpleName
                )
            }

            setMaxLifecycle(
                newFragment,
                androidx.lifecycle.Lifecycle.State.RESUMED
            )

            setPrimaryNavigationFragment(newFragment)

            // This function runs from main-thread UI callbacks.
            commitNow()
        }

        activeFragment = newFragment
        networkUtils.setDialogEnabled(
            newFragment !is DownloadsFragment
        )

        if (shouldReloadHome) {
            (newFragment as HomeFragment).reloadHome()
        }
        if (networkUtils.isInternetConnected() && !FirebaseUtils.Api_key.isNullOrBlank()) {
            retryVisibleRequests()
        }
    }


    fun exitdialog() {
        val dialog = Dialog(this@MainActivity, R.style.rounddialog)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.setContentView(R.layout.layout_exit_dialog)
        dialog.setCancelable(true)
        dialog.show()

        (dialog.findViewById<View>(R.id.no_btn) as MaterialButton).setOnClickListener { view: View? -> dialog.dismiss() }
        (dialog.findViewById<View>(R.id.yes_btn) as MaterialButton).setOnClickListener { view: View? ->
            dialog.dismiss()
            finishAffinity()
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // Do your task on permission granted
            } else if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                // TODO: display an educational UI explaining to the user the features that will be enabled
                //       by them granting the POST_NOTIFICATION permission. This UI should provide the user
                //       "OK" and "No thanks" buttons. If the user selects "OK," directly request the permission.
                //       If the user selects "No thanks," allow the user to continue without notifications.
            } else {
                // Directly ask for the permission
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

//    override fun onStart() {
//        super.onStart()
//        networkUtils.registerNetworkListener()
//    }
override fun onStart() {
    super.onStart()

    networkUtils.setDialogEnabled(
        activeFragment !is DownloadsFragment
    )

    networkUtils.registerNetworkListener()
}

    override fun onStop() {
        networkUtils.unregisterNetworkListener()
        super.onStop()
    }

    private fun restoreFragments() {
        val manager = supportFragmentManager

        homeFragment = manager.findFragmentByTag(
            HomeFragment::class.java.simpleName
        ) as? HomeFragment

        libraryFragment = manager.findFragmentByTag(
            CategoriesFragment::class.java.simpleName
        ) as? CategoriesFragment

        favFragment = manager.findFragmentByTag(
            FavFragment::class.java.simpleName
        ) as? FavFragment

        downloadFragment = manager.findFragmentByTag(
            DownloadsFragment::class.java.simpleName
        ) as? DownloadsFragment

        settingFragment = manager.findFragmentByTag(
            SettingFragment::class.java.simpleName
        ) as? SettingFragment

        activeFragment = manager.fragments.firstOrNull {
            it.id == R.id.frame_view && !it.isHidden
        }
    }

    private fun refreshOnlineConfiguration() {
        FirebaseUtils.refreshConfiguration(this) { _, key ->
            if (!isFinishing && !isDestroyed &&
                lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) &&
                networkUtils.isInternetConnected() && !key.isNullOrBlank()
            ) {
                retryVisibleRequests()
            }
        }
    }

    private fun retryVisibleRequests() {
        when (val fragment = activeFragment) {
            is HomeFragment -> fragment.retryFailedRequests()
            is CategoriesFragment -> fragment.retryFailedRequests()
        }
    }

    private fun showAdFreePassDialog() {
        AdFreePassUtils.showDialog(
            activity = this@MainActivity,
            onWatchAd = { onReward, onFinished ->
                RewardAdUtils.showCreditRewardAd(
                    activity = this@MainActivity,
                    onReward = onReward,
                    onFinished = onFinished
                )
            },
            onPassActivated = {
                Admobutils.hideAdsForPass(this@MainActivity)
            }
        )
    }


}
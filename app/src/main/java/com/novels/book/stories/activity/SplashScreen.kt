package com.novels.book.stories.activity

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.novels.book.stories.R
import com.novels.book.stories.databinding.ActivitySplashScreenBinding
import com.novels.book.stories.utils.Admobutils
import com.novels.book.stories.utils.FirebaseUtils
import com.novels.book.stories.utils.PrefUtils
import com.novels.book.stories.utils.RewardAdUtils

class SplashScreen : BaseActivity() {

    private lateinit var binding: ActivitySplashScreenBinding

    private var hasNavigated = false

    protected override val enableInternetListener: Boolean = false


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySplashScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupEdgeToEdge(binding.root)
        setupSplashInsets()
        FirebaseUtils.restoreCachedConfiguration(this)

        if (isInternetAvailable()) {
            fetchAppConfiguration()
        } else {
            openNextScreen(openDownloads = true)
        }
    }

    private fun setupSplashInsets() {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        WindowCompat.getInsetsController(
            window,
            binding.root
        ).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val safeInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout()
            )

            view.setPadding(
                safeInsets.left,
                safeInsets.top,
                safeInsets.right,
                safeInsets.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun isInternetAvailable(): Boolean {
        val manager = getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        val network = manager.activeNetwork ?: return false

        val capabilities = manager.getNetworkCapabilities(network)
            ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }

    private fun fetchAppConfiguration() {
        FirebaseUtils.refreshConfiguration(this) { isAdEnable, apiKey ->
            runOnUiThread {
                if (
                    isFinishing ||
                    isDestroyed ||
                    hasNavigated
                ) {
                    return@runOnUiThread
                }

                // Internet fetch ke dauran disconnect ho gaya ho.
                if (!isInternetAvailable()) {
                    openNextScreen(openDownloads = true)
                    return@runOnUiThread
                }

                PrefUtils.setCachedAdsEnabled(
                    this@SplashScreen,
                    isAdEnable
                )

                if (!apiKey.isNullOrBlank()) {
                    PrefUtils.setCachedApiKey(
                        this@SplashScreen,
                        apiKey
                    )
                }

                if (isAdEnable) {
                    Admobutils.load_inters(
                        this@SplashScreen,
                        getString(R.string.INTERSID)
                    )

                    RewardAdUtils.loadRewardAd(
                        this@SplashScreen
                    )
                }

                openNextScreen()
            }
        }
    }

    private fun openNextScreen(openDownloads: Boolean = false) {
        if (hasNavigated || isFinishing || isDestroyed) return

        hasNavigated = true

        val destination = when {
            openDownloads -> MainActivity::class.java

            PrefUtils.isFirstTime(this) ->
                OnBoardingScreens::class.java

            else -> MainActivity::class.java
        }

        val nextIntent = Intent(this, destination).apply {
            putExtra("open_downloads", openDownloads)
        }

        startActivity(nextIntent)
        finish()
    }
}
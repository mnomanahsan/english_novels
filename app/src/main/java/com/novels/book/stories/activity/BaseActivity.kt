package com.novels.book.stories.activity

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.novels.book.stories.R
import com.novels.book.stories.utils.Admobutils
import com.novels.book.stories.utils.NoInternet
import com.novels.book.stories.utils.FirebaseUtils

abstract class BaseActivity : AppCompatActivity() {

    // Offline screens aur apna listener rakhne wali activities
    // is property ko false override kar sakti hain.
    protected open val enableInternetListener: Boolean = true

    private var baseNetworkUtils: NoInternet? = null

    override fun onStart() {
        super.onStart()

        if (!enableInternetListener) return

        val listener = baseNetworkUtils ?: NoInternet(
            context = this,
            onInternetAvailable = { refreshOnlineConfiguration() },
            onOpenDownloads = { openDownloads() }
        ).also {
            baseNetworkUtils = it
        }

        listener.registerNetworkListener()
    }

    override fun onStop() {
        baseNetworkUtils?.unregisterNetworkListener()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        Admobutils.resumeBanner(this)
    }

    override fun onPause() {
        Admobutils.pauseBanner(this)
        super.onPause()
    }

    override fun onDestroy() {
        Admobutils.releaseAds(this)
        super.onDestroy()
    }

    protected open fun onInternetRestored() = Unit

    private fun refreshOnlineConfiguration() {
        FirebaseUtils.refreshConfiguration(this) { _, key ->
            if (!isFinishing && !isDestroyed &&
                lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) &&
                baseNetworkUtils?.isInternetConnected() == true &&
                !key.isNullOrBlank()
            ) {
                onInternetRestored()
            }
        }
    }

    private fun openDownloads() {
        if (isFinishing || isDestroyed) return

        val nextIntent = Intent(this, MainActivity::class.java).apply {
            putExtra("open_downloads", true)
        }

        startActivity(nextIntent)
        finish()
    }

    fun setupEdgeToEdge(view: View) {
        applyLightSystemBars(
            view = view,
            includeBottomInset = true
        )
    }

    fun setupMainActivityEdgeToEdge(view: View) {
        applyLightSystemBars(
            view = view,
            includeBottomInset = false
        )
    }

    @Suppress("DEPRECATION")
    private fun applyLightSystemBars(
        view: View,
        includeBottomInset: Boolean
    ) {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val backgroundColor = ContextCompat.getColor(
            this,
            R.color.primary_bg
        )

        window.decorView.setBackgroundColor(backgroundColor)
        view.setBackgroundColor(backgroundColor)

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        val initialLeft = view.paddingLeft
        val initialTop = view.paddingTop
        val initialRight = view.paddingRight
        val initialBottom = view.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val safeInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout()
            )

            v.setPadding(
                initialLeft + safeInsets.left,
                initialTop + safeInsets.top,
                initialRight + safeInsets.right,
                initialBottom + if (includeBottomInset) {
                    safeInsets.bottom
                } else {
                    0
                }
            )

            insets
        }

        ViewCompat.requestApplyInsets(view)
    }
}
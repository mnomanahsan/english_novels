package com.novels.book.stories.utils

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import com.google.android.material.button.MaterialButton
import com.novels.book.stories.R

class NoInternet(
    private val context: Context,
    private val onInternetAvailable: (() -> Unit)? = null,
    private val onOpenDownloads: (() -> Unit)? = null
) {

    private val connectivityManager =
        context.getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

    private val mainHandler = Handler(Looper.getMainLooper())

    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var noInternetDialog: AlertDialog? = null

    private var isRegistered = false
    private var dialogEnabled = true
    private var lastConnected: Boolean? = null

    fun isInternetConnected(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }

    fun registerNetworkListener() {
        if (isRegistered) return

        val callback = object : ConnectivityManager.NetworkCallback() {

            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                refreshConnectionState()
            }

            override fun onLost(network: Network) {
                refreshConnectionState()
            }
        }

        connectivityManager.registerDefaultNetworkCallback(callback)

        networkCallback = callback
        isRegistered = true

        // App pehle se offline open ho to bhi dialog aaye.
        refreshConnectionState()
    }

    fun unregisterNetworkListener() {
        isRegistered = false
        lastConnected = null

        networkCallback?.let {
            connectivityManager.unregisterNetworkCallback(it)
        }

        networkCallback = null

        mainHandler.removeCallbacksAndMessages(null)
        dismissDialog()
    }

    // Downloads par false, online screens par true.
    fun setDialogEnabled(enabled: Boolean) {
        dialogEnabled = enabled
        refreshConnectionState()
    }

    private fun refreshConnectionState() {
        mainHandler.post {
            if (!isRegistered) return@post

            val connected = isInternetConnected()
            val becameAvailable = connected && lastConnected != true
            lastConnected = connected

            if (connected) {
                dismissDialog()
                if (becameAvailable) onInternetAvailable?.invoke()
            } else if (dialogEnabled) {
                showNoInternetDialog()
            } else {
                dismissDialog()
            }
        }
    }

    private fun showNoInternetDialog() {
        val activity = context as? Activity ?: return

        if (
            activity.isFinishing ||
            activity.isDestroyed ||
            noInternetDialog?.isShowing == true
        ) {
            return
        }

        val content = LayoutInflater.from(context)
            .inflate(R.layout.item_no_internet, null)

        val retryBtn =
            content.findViewById<MaterialButton>(R.id.retry_btn)

        val downloadsBtn =
            content.findViewById<MaterialButton>(R.id.downloads_btn)

        val dialog = AlertDialog.Builder(context, R.style.rounddialog)
            .setView(content)
            .setCancelable(false)
            .create()

        noInternetDialog = dialog

        retryBtn.setOnClickListener {
            // Allow an explicit retry after a configuration fetch failed.
            if (isInternetConnected()) lastConnected = false
            refreshConnectionState()
        }

        downloadsBtn.visibility =
            if (onOpenDownloads != null) View.VISIBLE else View.GONE

        downloadsBtn.setOnClickListener {
            // Offline reading ke dauran dialog dobara na aaye.
            dialogEnabled = false
            dismissDialog()
            onOpenDownloads?.invoke()
        }

        dialog.setOnDismissListener {
            if (noInternetDialog === dialog) {
                noInternetDialog = null
            }
        }

        dialog.show()
        dialog.window?.setGravity(Gravity.CENTER)
    }

    private fun dismissDialog() {
        noInternetDialog?.dismiss()
        noInternetDialog = null
    }
}
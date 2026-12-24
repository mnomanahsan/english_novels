package com.novels.book.stories.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.firebase.database.FirebaseDatabase

object FirebaseUtils {
    var isAdEnable: Boolean? = null
    var Api_key: String? = null
    private val handler = Handler(Looper.getMainLooper())
    private var fetching = false
    private val callbacks = mutableListOf<(Boolean, String?) -> Unit>()

    fun restoreCachedConfiguration(context: Context) {
        if (Api_key.isNullOrBlank()) {
            Api_key = PrefUtils.getCachedApiKey(context)?.takeIf { it.isNotBlank() }
        }
        if (isAdEnable == null) {
            isAdEnable = PrefUtils.getCachedAdsEnabled(context)
        }
    }

    fun refreshConfiguration(context: Context, onComplete: (Boolean, String?) -> Unit) {
        val appContext = context.applicationContext
        handler.post {
            restoreCachedConfiguration(appContext)
            fetchAppData { enabled, key ->
                PrefUtils.setCachedAdsEnabled(appContext, enabled)
                if (!key.isNullOrBlank()) PrefUtils.setCachedApiKey(appContext, key)
                onComplete(enabled, key)
            }
        }
    }

    // Existing callers retain the same API. A failed refresh preserves usable configuration.
    fun fetchAppData(onComplete: (Boolean, String?) -> Unit) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { fetchAppData(onComplete) }
            return
        }
        callbacks.add(onComplete)
        if (fetching) return
        fetching = true
        var finished = false

        fun complete() {
            if (finished) return
            finished = true
            fetching = false
            val pending = callbacks.toList()
            callbacks.clear()
            pending.forEach { callback -> callback(isAdEnable == true, Api_key) }
        }

        val timeout = Runnable { complete() }
        handler.postDelayed(timeout, 15_000L)
        FirebaseDatabase.getInstance().getReference("APP_DATA").get()
            .addOnSuccessListener { snapshot ->
                if (finished) return@addOnSuccessListener
                handler.removeCallbacks(timeout)
                try {
                    val adsStatus = snapshot.child("ADS").getValue(String::class.java)
                    isAdEnable = adsStatus?.equals("on", ignoreCase = true) == true
                    val key = snapshot.child("API_KEY").getValue(String::class.java)
                    if (!key.isNullOrBlank()) Api_key = key
                } catch (error: Exception) {
                    Log.w("FirebaseUtils", "Configuration could not be parsed", error)
                }
                complete()
            }
            .addOnFailureListener { error ->
                if (finished) return@addOnFailureListener
                handler.removeCallbacks(timeout)
                Log.w("FirebaseUtils", "Configuration refresh failed", error)
                complete()
            }
    }
}

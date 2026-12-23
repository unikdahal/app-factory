package com.inkfernstudio.streettospace

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/** Videos that a player may choose to watch for a gift. Without one ready, the offer isn't shown at all. Nothing is ever locked behind them. */
object Rewards {
    private var ad: RewardedAd? = null
    private var loading = false
    var ready by mutableStateOf(false)
        private set

    /** Only after the shared ads code says that consent and the SDK are in place. */
    fun load(activity: Activity) {
        val unit = BuildConfig.REWARDED_UNIT
        if (ad != null || loading || unit.isBlank()) return
        loading = true
        RewardedAd.load(
            activity.applicationContext, unit, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(loaded: RewardedAd) {
                    ad = loaded
                    loading = false
                    ready = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                }
            },
        )
    }

    fun show(activity: Activity, gift: () -> Unit) {
        val now = ad ?: return
        ad = null
        ready = false
        now.show(activity) { gift() }
        load(activity)
    }
}

package com.inkfernstudio.shiftcalendar

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Consent first, then one banner, and at most one full-screen ad a day after an export. Nothing in the app waits for this. */
object Ads {
    private const val TAG = "Ads"
    private const val DAY = 24 * 60 * 60_000L
    private val started = AtomicBoolean(false)
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready
    private var session = 0
    private var exported = false
    private var full: InterstitialAd? = null

    /** False in the first session, which has no ads at all. */
    fun allowed(context: Context): Boolean {
        if (session == 0) {
            val p = prefs(context)
            session = p.getInt("sessions", 0) + 1
            p.edit().putInt("sessions", session).apply()
            if (!p.contains("first")) p.edit().putLong("first", System.currentTimeMillis()).apply()
        }
        return session > 1
    }

    fun start(activity: Activity) {
        if (!allowed(activity)) return
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    initialize(activity, consent)
                }
            },
            { error ->
                Log.w(TAG, "Consent update: ${error.message}")
                initialize(activity, consent)
            },
        )
        initialize(activity, consent)
    }

    fun needsPrivacyChoices(context: Context): Boolean =
        UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyChoices(activity: Activity) =
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error -> if (error != null) Log.w(TAG, "Privacy choices: ${error.message}") }

    private fun initialize(context: Context, consent: ConsentInformation) {
        if (!consent.canRequestAds() || !started.compareAndSet(false, true)) return
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(app) {
                CoroutineScope(Dispatchers.Main).launch { _ready.value = true }
            }
        }
    }

    private fun mayFill(context: Context): Boolean {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        return session > 1 && now - p.getLong("first", now) > 3 * DAY && now - p.getLong("full", 0) > DAY
    }

    /** Call when an export was made. The ad may only come after the user is back from the share screen. */
    fun exported(context: Context) {
        if (!_ready.value || !mayFill(context) || full != null) { exported = full != null; return }
        exported = true
        InterstitialAd.load(
            context.applicationContext, BuildConfig.INTERSTITIAL_UNIT, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { full = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { Log.d(TAG, "Full screen: $error") }
            },
        )
    }

    fun backFromExport(activity: Activity) {
        val ad = full
        if (!exported || ad == null || !mayFill(activity)) return
        exported = false
        full = null
        prefs(activity).edit().putLong("full", System.currentTimeMillis()).apply()
        ad.show(activity)
    }

    private fun prefs(context: Context) = context.getSharedPreferences("ads", Context.MODE_PRIVATE)
}

/** One banner in a space that is there from the start, so nothing under a thumb ever moves. */
@Composable
fun Banner() {
    val activity = LocalActivity.current ?: return
    if (!Ads.allowed(activity)) return
    val ready by Ads.ready.collectAsState()
    val width = LocalConfiguration.current.screenWidthDp
    val size = remember(width) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, width) }
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(size.height.dp), Alignment.Center) {
        if (ready) {
            val view = remember(width) {
                AdView(activity).apply {
                    adUnitId = BuildConfig.BANNER_UNIT
                    setAdSize(size)
                    adListener = object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) { Log.d("Ads", "Banner: $error") }
                    }
                    loadAd(AdRequest.Builder().build())
                }
            }
            DisposableEffect(view) { onDispose { view.destroy() } }
            key(view) { AndroidView(factory = { view }) }
        }
    }
}

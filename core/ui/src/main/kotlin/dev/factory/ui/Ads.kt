package dev.factory.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dev.factory.core.AdPacing
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AdConfig(val appId: String, val bannerUnit: String, val interstitialUnit: String)

/** Consent first, then the ads SDK. No ad request happens before consent allows it. */
object Ads {
    private const val TAG = "Ads"
    private val started = AtomicBoolean(false)
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    private val pacing = AdPacing()
    private var session = 0
    private var interstitialUnit = ""
    @Volatile private var nextInterstitial: InterstitialAd? = null

    /** Call once from the activity's onCreate. */
    fun start(activity: Activity, config: AdConfig) {
        interstitialUnit = config.interstitialUnit
        if (session == 0) session = nextSession(activity)
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    initialize(activity, config, consent)
                }
            },
            { error ->
                Log.w(TAG, "Consent update: ${error.message}")
                initialize(activity, config, consent)
            },
        )
        initialize(activity, config, consent)
    }

    fun needsPrivacyChoices(context: Context): Boolean =
        UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyChoices(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy choices: ${error.message}")
        }
    }

    /** Call after a real task ends (a file saved, a bill shared). Shows an ad only if pacing allows it. */
    fun onTaskFinished(activity: Activity) {
        pacing.onTaskFinished()
        val ad = nextInterstitial ?: return
        val now = System.currentTimeMillis()
        if (!pacing.mayShow(session, now)) return
        nextInterstitial = null
        pacing.onShown(now)
        ad.show(activity)
        loadInterstitial()
    }

    private fun initialize(context: Context, config: AdConfig, consent: ConsentInformation) {
        if (!consent.canRequestAds() || !started.compareAndSet(false, true)) return
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(app, InitializationConfig.Builder(config.appId).build()) {
                _ready.value = true
                loadInterstitial()
            }
        }
    }

    private fun loadInterstitial() {
        if (interstitialUnit.isBlank()) return
        InterstitialAd.load(
            AdRequest.Builder(interstitialUnit).build(),
            object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) {
                    nextInterstitial = ad
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.d(TAG, "Interstitial: $adError")
                }
            },
        )
    }

    private fun nextSession(context: Context): Int {
        val prefs = context.getSharedPreferences("factory", Context.MODE_PRIVATE)
        val value = prefs.getInt("sessions", 0) + 1
        prefs.edit().putInt("sessions", value).apply()
        return value
    }
}

/** A bottom banner. It keeps its space while loading, so buttons don't jump under a thumb. */
@Composable
fun BottomBanner(unitId: String) {
    val ready by Ads.ready.collectAsState()
    val activity = LocalActivity.current
    if (!ready || activity == null || unitId.isBlank()) return
    val width = LocalConfiguration.current.screenWidthDp
    val view = remember(width) {
        AdView(activity).apply {
            loadAd(
                BannerAdRequest.Builder(unitId, AdSize.getLargeAnchoredAdaptiveBannerAdSize(activity, width)).build(),
                object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) = Unit

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        Log.d("Ads", "Banner: $adError")
                    }
                },
            )
        }
    }
    DisposableEffect(view) { onDispose { view.destroy() } }
    AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp))
}

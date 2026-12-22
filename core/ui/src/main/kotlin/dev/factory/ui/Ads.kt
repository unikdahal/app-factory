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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AgeRestrictedTreatment
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dev.factory.core.AdPacing
import dev.factory.core.AdTreatment
import dev.factory.core.AgeBand
import dev.factory.core.AudienceProfile
import dev.factory.core.adTreatment
import dev.factory.core.needsAge
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AdConfig(
    val appId: String,
    val bannerUnit: String,
    val interstitialUnit: String,
    val audience: AudienceProfile = AudienceProfile.GENERAL,
)

/**
 * Age first in apps for mixed ages, then consent, then the ads SDK.
 * No ad request happens before all of them allow it.
 */
object Ads {
    private const val TAG = "Ads"
    private val started = AtomicBoolean(false)
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    private val _ageNeeded = MutableStateFlow(false)

    /** True while an app for mixed ages still has to ask for a birth date. [AppFrame] shows the question. */
    val ageNeeded: StateFlow<Boolean> = _ageNeeded

    /** True in an app made only for children. */
    val childDirected: Boolean get() = config?.audience == AudienceProfile.CHILD_DIRECTED

    private val pacing = AdPacing()
    private var session = 0
    private var config: AdConfig? = null
    @Volatile private var nextInterstitial: InterstitialAd? = null

    /** Call once from the activity's onCreate, before setContent. */
    fun start(activity: Activity, config: AdConfig) {
        this.config = config
        if (session == 0) session = nextSession(activity)
        val band = savedBand(activity)
        _ageNeeded.value = needsAge(config.audience, band)
        if (_ageNeeded.value) return
        val treatment = adTreatment(config.audience, band)
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(treatment.underAgeOfConsent).build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    initialize(activity, treatment, consent)
                }
            },
            { error ->
                Log.w(TAG, "Consent update: ${error.message}")
                initialize(activity, treatment, consent)
            },
        )
        initialize(activity, treatment, consent)
    }

    /** Keeps only the age band. The birth date itself is never stored. */
    internal fun answerAge(activity: Activity, band: AgeBand) {
        prefs(activity).edit().putString(AGE_BAND, band.name).apply()
        config?.let { start(activity, it) }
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
        loadInterstitial(activity.applicationContext)
    }

    private fun initialize(context: Context, treatment: AdTreatment, consent: ConsentInformation) {
        if (!consent.canRequestAds() || !started.compareAndSet(false, true)) return
        val app = context.applicationContext
        // Before initialize, so that the very first request already carries it.
        apply(treatment)
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(app) {
                CoroutineScope(Dispatchers.Main).launch {
                    _ready.value = true
                    loadInterstitial(app)
                }
            }
        }
    }

    private fun apply(treatment: AdTreatment) {
        val request = MobileAds.getRequestConfiguration().toBuilder()
        when (treatment) {
            AdTreatment.CHILD ->
                request.setAgeRestrictedTreatment(AgeRestrictedTreatment.CHILD)
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            AdTreatment.TEEN ->
                request.setAgeRestrictedTreatment(AgeRestrictedTreatment.TEEN)
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            AdTreatment.FAMILY_ADULT -> request.setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
            AdTreatment.STANDARD -> return
        }
        MobileAds.setRequestConfiguration(request.build())
    }

    private fun loadInterstitial(app: Context) {
        val unit = config?.interstitialUnit.orEmpty()
        if (unit.isBlank()) return
        InterstitialAd.load(
            app,
            unit,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    nextInterstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.d(TAG, "Interstitial: $error")
                }
            },
        )
    }

    private const val AGE_BAND = "ageBand"

    private fun prefs(context: Context) = context.getSharedPreferences("factory", Context.MODE_PRIVATE)

    private fun savedBand(context: Context): AgeBand? {
        val name = prefs(context).getString(AGE_BAND, null)
        return AgeBand.entries.find { it.name == name }
    }

    private fun nextSession(context: Context): Int {
        val value = prefs(context).getInt("sessions", 0) + 1
        prefs(context).edit().putInt("sessions", value).apply()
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
    val view = remember(width, unitId) {
        AdView(activity).apply {
            adUnitId = unitId
            setAdSize(AdSize.getLargeAnchoredAdaptiveBannerAdSize(activity, width))
            adListener = object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.d("Ads", "Banner: $error")
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }
    DisposableEffect(view) { onDispose { view.destroy() } }
    key(view) { AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)) }
}

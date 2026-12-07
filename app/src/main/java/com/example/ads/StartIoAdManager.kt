package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import kotlin.math.roundToInt

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object StartIoAdManager {
    private const val TAG = "StartIoAdManager"
    private const val INTERSTITIAL_COOLDOWN_MS = 20_000L

    @Volatile
    private var sdkInitialized = false
    private var interstitialAd: StartAppAd? = null
    private var isInterstitialReady = false
    private var isInterstitialLoading = false
    private var lastShownAtMs = 0L

    fun ensureInitialized(context: Context) {
        if (sdkInitialized) return
        synchronized(this) {
            if (sdkInitialized) return
            try {
                val appContext = context.applicationContext
                val appId = appContext.getString(R.string.startio_app_id)

                // Configure original live ads and consent BEFORE StartAppSDK.initParams().init()
                StartAppSDK.setTestAdsEnabled(false)
                StartAppSDK.setUserConsent(
                    appContext,
                    "pas",
                    System.currentTimeMillis(),
                    true
                )
                StartAppSDK.enableReturnAds(false)
                StartAppAd.disableSplash()

                StartAppSDK.initParams(appContext, appId)
                    .setCallback {
                        Log.d(
                            TAG,
                            "Start.io SDK initialized with original live ads for App ID $appId"
                        )
                        preloadInterstitial(appContext)
                    }
                    .init()

                sdkInitialized = true
            } catch (e: Throwable) {
                Log.w(TAG, "Start.io ensureInitialized failed: ${e.message}")
            }
        }
    }

    fun preloadInterstitial(context: Context) {
        ensureInitialized(context)
        val existingReady = interstitialAd?.isReady == true
        if (existingReady || isInterstitialReady || isInterstitialLoading) return
        try {
            val hostContext = context.findActivity() ?: context.applicationContext
            val ad = StartAppAd(hostContext).also { interstitialAd = it }
            isInterstitialLoading = true
            ad.loadAd(
                StartAppAd.AdMode.AUTOMATIC,
                object : AdEventListener {
                    override fun onReceiveAd(loadedAd: Ad) {
                        isInterstitialLoading = false
                        isInterstitialReady = true
                        Log.d(TAG, "Start.io interstitial loaded and ready")
                    }

                    override fun onFailedToReceiveAd(failedAd: Ad?) {
                        isInterstitialLoading = false
                        isInterstitialReady = false
                        Log.w(TAG, "Start.io interstitial failed to load: ${failedAd?.errorMessage}")
                    }
                }
            )
        } catch (e: Throwable) {
            isInterstitialLoading = false
            isInterstitialReady = false
            Log.w(TAG, "Unable to preload interstitial: ${e.message}")
        }
    }

    fun showInterstitialAfterWorkout(context: Context) {
        ensureInitialized(context)
        val now = System.currentTimeMillis()
        if (now - lastShownAtMs < INTERSTITIAL_COOLDOWN_MS) {
            preloadInterstitial(context)
            return
        }
        val ad = interstitialAd
        val ready = ad != null && (ad.isReady || isInterstitialReady)
        if (!ready || ad == null) {
            preloadInterstitial(context)
            return
        }
        try {
            val hostContext = context.findActivity() ?: context.applicationContext
            isInterstitialReady = false
            val shown = ad.showAd(object : AdDisplayListener {
                override fun adHidden(hiddenAd: Ad) {
                    lastShownAtMs = System.currentTimeMillis()
                    preloadInterstitial(hostContext)
                }

                override fun adDisplayed(displayedAd: Ad) {
                    lastShownAtMs = System.currentTimeMillis()
                    Log.d(TAG, "Start.io interstitial displayed")
                }

                override fun adClicked(clickedAd: Ad) {
                    Log.d(TAG, "Start.io interstitial clicked")
                }

                override fun adNotDisplayed(notDisplayedAd: Ad) {
                    Log.w(TAG, "Start.io interstitial not displayed: ${notDisplayedAd.errorMessage}")
                    preloadInterstitial(hostContext)
                }
            })
            if (!shown) {
                preloadInterstitial(hostContext)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Error showing Start.io interstitial: ${e.message}")
            preloadInterstitial(context)
        }
    }
}

@Composable
fun StartIoBannerAd(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var bannerFailed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        StartIoAdManager.ensureInitialized(context)
        onDispose { }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .then(if (bannerFailed) Modifier.height(0.dp) else Modifier)
            .testTag("startio_banner_ad")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!bannerFailed) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (bannerFailed) 0.dp else 52.dp)
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    factory = { ctx ->
                        val hostCtx = activity ?: ctx.findActivity() ?: ctx
                        val density = hostCtx.resources.displayMetrics.density
                        val bannerHeightPx = (50f * density).roundToInt()

                        val container = FrameLayout(hostCtx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                bannerHeightPx
                            )
                        }

                        try {
                            lateinit var banner: Banner
                            val listener = object : BannerListener {
                                override fun onReceiveAd(bannerView: View) {
                                    bannerFailed = false
                                    bannerView.visibility = View.VISIBLE
                                    banner.showBanner()
                                    Log.d("StartIoBannerAd", "Banner received and displayed")
                                }

                                override fun onFailedToReceiveAd(bannerView: View) {
                                    bannerFailed = true
                                    val error = banner.errorMessage ?: "NO FILL"
                                    Log.w("StartIoBannerAd", "Banner failed to receive: $error")
                                }

                                override fun onImpression(bannerView: View) {
                                    Log.d("StartIoBannerAd", "Banner impression recorded")
                                }

                                override fun onClick(bannerView: View) {
                                    Log.d("StartIoBannerAd", "Banner clicked")
                                }
                            }

                            banner = Banner(hostCtx, listener).apply {
                                visibility = View.VISIBLE
                            }

                            val lp = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                bannerHeightPx,
                                Gravity.CENTER
                            )
                            container.addView(banner, lp)
                        } catch (e: Throwable) {
                            bannerFailed = true
                            Log.w("StartIoBannerAd", "Banner init failed: ${e.message}")
                        }
                        container
                    }
                )
            }
        }
    }
}

package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.view.Gravity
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
import com.wortise.ads.AdError
import com.wortise.ads.AdSettings
import com.wortise.ads.AdSize
import com.wortise.ads.RevenueData
import com.wortise.ads.WortiseSdk
import com.wortise.ads.banner.BannerAd
import kotlin.math.roundToInt

private tailrec fun Context.findWortiseActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWortiseActivity()
    else -> null
}

object WortiseAdManager {
    private const val TAG = "WortiseAdManager"

    @Volatile
    private var sdkInitialized = false

    fun ensureInitialized(context: Context) {
        if (sdkInitialized) return
        synchronized(this) {
            if (sdkInitialized) return
            try {
                val appContext = context.applicationContext
                val appId = appContext.getString(R.string.wortise_app_id)
                AdSettings.testEnabled = false
                WortiseSdk.initialize(appContext, appId) {
                    Log.d(TAG, "Wortise SDK initialized for App ID $appId")
                }
                sdkInitialized = true
            } catch (e: Throwable) {
                Log.w(TAG, "Wortise ensureInitialized failed: ${e.message}")
            }
        }
    }
}

@Composable
fun WortiseBannerAd(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findWortiseActivity() }
    var bannerFailed by remember { mutableStateOf(false) }
    var bannerAdRef by remember { mutableStateOf<BannerAd?>(null) }

    DisposableEffect(Unit) {
        WortiseAdManager.ensureInitialized(context)
        onDispose {
            bannerAdRef?.destroy()
            bannerAdRef = null
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .then(if (bannerFailed) Modifier.height(0.dp) else Modifier)
            .testTag("wortise_banner_ad")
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
                        val hostCtx = activity ?: ctx.findWortiseActivity() ?: ctx
                        val density = hostCtx.resources.displayMetrics.density
                        val bannerHeightPx = (50f * density).roundToInt()

                        val container = FrameLayout(hostCtx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                bannerHeightPx
                            )
                        }

                        try {
                            val adUnitId = hostCtx.getString(R.string.wortise_banner_id)
                            val banner = BannerAd(hostCtx).apply {
                                this.adSize = AdSize.HEIGHT_50
                                this.adUnitId = adUnitId
                                this.listener = object : BannerAd.Listener {
                                    override fun onBannerClicked(ad: BannerAd) {
                                        Log.d("WortiseBannerAd", "Wortise banner clicked")
                                    }

                                    override fun onBannerFailedToLoad(ad: BannerAd, error: AdError) {
                                        bannerFailed = true
                                        Log.w("WortiseBannerAd", "Wortise banner failed: ${error.message}")
                                    }

                                    override fun onBannerImpression(ad: BannerAd) {
                                        Log.d("WortiseBannerAd", "Wortise banner impression")
                                    }

                                    override fun onBannerLoaded(ad: BannerAd) {
                                        bannerFailed = false
                                        Log.d("WortiseBannerAd", "Wortise banner loaded")
                                    }

                                    override fun onBannerRevenuePaid(ad: BannerAd, data: RevenueData) {
                                        Log.d("WortiseBannerAd", "Wortise revenue: ${data.revenue.value} ${data.revenue.currency}")
                                    }
                                }
                            }
                            bannerAdRef = banner
                            val lp = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                bannerHeightPx,
                                Gravity.CENTER
                            )
                            container.addView(banner, lp)
                            banner.loadAd()
                        } catch (e: Throwable) {
                            bannerFailed = true
                            Log.w("WortiseBannerAd", "Wortise banner init failed: ${e.message}")
                        }
                        container
                    },
                    onRelease = {
                        bannerAdRef?.destroy()
                        bannerAdRef = null
                    }
                )
            }
        }
    }
}

package com.example.snakecuan

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var rewardedAd: RewardedAd? = null
    private var isLoadingAd = false

    // Test Rewarded Ad Unit ID resmi Google untuk uji coba.
    private val rewardedAdUnitId = "ca-app-pub-3940256099942544/5224354917"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(AndroidBridge(), "AndroidBridge")
        }
        setContentView(webView)

        MobileAds.initialize(this) {
            loadRewardedAd()
        }

        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun loadRewardedAd() {
        if (isLoadingAd || rewardedAd != null) return
        isLoadingAd = true

        val request = AdRequest.Builder().build()
        RewardedAd.load(
            this,
            rewardedAdUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoadingAd = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    isLoadingAd = false
                }
            }
        )
    }

    private fun notifyJs(jsCode: String) {
        runOnUiThread {
            webView.evaluateJavascript(jsCode, null)
        }
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun showRewardedAd() {
            runOnUiThread {
                val ad = rewardedAd
                if (ad == null) {
                    loadRewardedAd()
                    notifyJs("window.onAdFailed && window.onAdFailed('Iklan sedang dimuat, coba lagi.');")
                    return@runOnUiThread
                }

                var earnedReward = false

                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        rewardedAd = null
                        loadRewardedAd()
                        if (!earnedReward) {
                            notifyJs("window.onAdFailed && window.onAdFailed('Iklan ditutup sebelum selesai.');")
                        }
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        rewardedAd = null
                        loadRewardedAd()
                        notifyJs("window.onAdFailed && window.onAdFailed('Gagal memutar iklan.');")
                    }
                }

                ad.show(this@MainActivity) {
                    earnedReward = true
                    notifyJs("window.onAdRewarded && window.onAdRewarded();")
                }
            }
        }
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}

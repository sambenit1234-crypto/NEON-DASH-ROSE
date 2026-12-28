package com.neondashrose.game

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.util.TypedValue
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class MainActivity : Activity() {
    private var rewardedAd: RewardedAd? = null
    private lateinit var gameView: GameView

    // Google's official TEST banner and rewarded ad unit IDs. Replace with your own IDs for release.
    private val bannerId = "ca-app-pub-3940256099942544/6300978111"
    private val rewardedId = "ca-app-pub-3940256099942544/5224354917"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        loadRewardedAd()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(8, 6, 17))
        }
        gameView = GameView(this) { requestRewardedContinue() }
        root.addView(gameView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val adView = AdView(this).apply {
            adUnitId = bannerId
            setAdSize(AdSize.BANNER)
            loadAd(AdRequest.Builder().build())
        }
        root.addView(adView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        setContentView(root)
    }

    private fun loadRewardedAd() {
        RewardedAd.load(this, rewardedId, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewardedAd = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { rewardedAd = null }
            })
    }

    private fun requestRewardedContinue() {
        val ad = rewardedAd
        if (ad == null) {
            gameView.onRewardUnavailable()
            loadRewardedAd()
            return
        }
        ad.show(this) { gameView.onRewardEarned() }
        rewardedAd = null
        loadRewardedAd()
    }

    override fun onPause() {
        super.onPause()
        if (::gameView.isInitialized) gameView.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        if (::gameView.isInitialized) gameView.resumeGame()
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}

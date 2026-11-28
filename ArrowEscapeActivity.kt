package com.arrowescape.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import java.util.concurrent.Executors

class ArrowEscapeActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var board: PuzzleBoardView
    private lateinit var status: TextView
    private lateinit var coinsLabel: TextView
    private var level = 1
    private var lives = 3
    private var coins = 0
    private var rewarded: RewardedAd? = null
    private var interstitial: InterstitialAd? = null
    private var banner: AdView? = null
    private var adSdkReady = false
    private var levelsSinceInterstitial = 0

    companion object {
        // Google's official test IDs. Replace with your own AdMob IDs before release.
        private const val SAMPLE_APP_ID = "ca-app-pub-3940256099942544~3347511713"
        private const val BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
        private const val REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
        private const val INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val PREFS = "arrow_escape_save"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 15, 27)
        window.navigationBarColor = Color.rgb(9, 15, 27)
        window.decorView.systemUiVisibility = 0
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        level = prefs.getInt("level", 1)
        coins = prefs.getInt("coins", 0)
        buildUi()
        startLevel()
        initializeAds()
    }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(8))
            setBackgroundColor(Color.rgb(9, 15, 27))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "ARROW ESCAPE"
            textSize = 23f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            letterSpacing = 0.10f
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(54), 1f))
        coinsLabel = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.rgb(255, 207, 91))
            gravity = Gravity.CENTER
        }
        header.addView(coinsLabel)
        root.addView(header)

        status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.rgb(178, 195, 218))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(14))
        }
        root.addView(status)

        board = PuzzleBoardView(this)
        val boardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        )
        boardParams.gravity = Gravity.CENTER
        root.addView(board, boardParams)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(makeButton("HINT  •  5 COINS") { useHint() }, weightParams())
        controls.addView(makeButton("RESTART") { startLevel() }, weightParams())
        root.addView(controls)

        val rewardedButton = makeButton("WATCH VIDEO  •  +30 COINS") { showRewardedAd() }
        root.addView(rewardedButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        ).apply { topMargin = dp(9) })

        val bannerHolder = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            minimumHeight = dp(54)
        }
        root.addView(bannerHolder, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(60)
        ))
        setContentView(root)
        bannerContainer = bannerHolder
        updateLabels()
    }

    private lateinit var bannerContainer: LinearLayout

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(27, 48, 72)))
            setOnClickListener { action() }
        }

    private fun weightParams() = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        marginEnd = dp(6)
    }

    private fun startLevel() {
        lives = 3
        val size = (5 + (level - 1) / 10).coerceIn(5, 9)
        board.setPuzzle(PuzzleGenerator.generate(size, level * 7919 + 41), size) {
            if (board.remaining() == 0) onLevelWon()
        }
        updateLabels()
    }

    private fun updateLabels() {
        if (!::status.isInitialized) return
        status.text = "LEVEL $level     •     LIVES $lives / 3"
        coinsLabel.text = "◆  $coins"
    }

    private fun onWrongMove() {
        lives--
        updateLabels()
        if (lives <= 0) {
            Toast.makeText(this, "No lives left — restarting level", Toast.LENGTH_SHORT).show()
            startLevel()
        } else {
            Toast.makeText(this, "Path blocked! Try another arrow.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun onLevelWon() {
        coins += 10 + level
        level++
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putInt("level", level).putInt("coins", coins).apply()
        updateLabels()
        Toast.makeText(this, "Level complete! Coins earned.", Toast.LENGTH_LONG).show()
        levelsSinceInterstitial++
        if (levelsSinceInterstitial >= 3) {
            showInterstitialThenNext()
        } else {
            startLevel()
        }
    }

    private fun showInterstitialThenNext() {
        levelsSinceInterstitial = 0
        val ad = interstitial
        if (ad == null) {
            startLevel()
            loadInterstitial()
            return
        }
        interstitial = null
        ad.adEventCallback = object : com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() { runOnUiThread { startLevel(); loadInterstitial() } }
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError) {
                runOnUiThread { startLevel(); loadInterstitial() }
            }
        }
        ad.show(this)
    }

    private fun useHint() {
        if (coins < 5) {
            Toast.makeText(this, "Watch a video to earn coins.", Toast.LENGTH_SHORT).show()
            return
        }
        if (board.removeOneValid()) {
            coins -= 5
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("coins", coins).apply()
            updateLabels()
        } else {
            Toast.makeText(this, "No valid move found.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initializeAds() {
        Executors.newSingleThreadExecutor().execute {
            try {
                MobileAds.initialize(this, InitializationConfig.Builder(SAMPLE_APP_ID).build()) {
                    runOnUiThread {
                        adSdkReady = true
                        loadBanner()
                        loadRewarded()
                        loadInterstitial()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Ads unavailable right now.", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun loadBanner() {
        if (!adSdkReady) return
        try {
            val adView = AdView(this)
            val widthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
            val size = AdSize.getLargeAnchoredAdaptiveBannerAdSize(this, widthDp)
            val request = BannerAdRequest.Builder(BANNER_ID, size).build()
            adView.loadAd(request, object : AdLoadCallback<com.google.android.libraries.ads.mobile.sdk.banner.BannerAd> {
                override fun onAdLoaded(ad: com.google.android.libraries.ads.mobile.sdk.banner.BannerAd) {
                    runOnUiThread {
                        bannerContainer.removeAllViews()
                        bannerContainer.addView(adView)
                    }
                }
                override fun onAdFailedToLoad(error: LoadAdError) { }
            })
            banner = adView
        } catch (_: Exception) { }
    }

    private fun loadRewarded() {
        if (!adSdkReady) return
        RewardedAd.load(AdRequest.Builder(REWARDED_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null }
            })
    }

    private fun showRewardedAd() {
        val ad = rewarded
        if (ad == null) {
            Toast.makeText(this, "Video ad is loading. Try again shortly.", Toast.LENGTH_SHORT).show()
            loadRewarded()
            return
        }
        rewarded = null
        var earned = false
        ad.adEventCallback = object : com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                runOnUiThread {
                    if (earned) {
                        coins += 30
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("coins", coins).apply()
                        updateLabels()
                        Toast.makeText(this@ArrowEscapeActivity, "+30 coins", Toast.LENGTH_SHORT).show()
                    }
                    loadRewarded()
                }
            }
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError) {
                runOnUiThread { loadRewarded() }
            }
        }
        ad.show(this, object : OnUserEarnedRewardListener {
            override fun onUserEarnedReward(rewardItem: com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem) {
                earned = true
            }
        })
    }

    private fun loadInterstitial() {
        if (!adSdkReady) return
        InterstitialAd.load(AdRequest.Builder(INTERSTITIAL_ID).build(),
            object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null }
            })
    }

    override fun onDestroy() {
        banner?.destroy()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

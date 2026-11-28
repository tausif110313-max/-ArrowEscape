package com.arrowescape.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class ArrowEscapeActivity : Activity(), PuzzleBoardView.Listener {
    private lateinit var board: PuzzleBoardView
    private lateinit var status: TextView
    private lateinit var coinsLabel: TextView
    private lateinit var bannerHolder: LinearLayout
    private var level = 1; private var lives = 3; private var coins = 0
    private var rewardedAd: RewardedAd? = null; private var interstitialAd: InterstitialAd? = null; private var levelsSinceAd = 0
    private val prefs by lazy { getSharedPreferences("arrow_escape_save", MODE_PRIVATE) }
    companion object {
        private const val BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
        private const val REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
        private const val INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 15, 27); window.navigationBarColor = Color.rgb(9, 15, 27)
        level = prefs.getInt("level", 1); coins = prefs.getInt("coins", 0)
        buildUi(); startLevel()
        MobileAds.initialize(this) { runOnUiThread { loadBanner(); loadRewarded(); loadInterstitial() } }
    }
    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(14), dp(18), dp(8)); setBackgroundColor(Color.rgb(9, 15, 27)) }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply { text = "ARROW ESCAPE"; textSize = 23f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif", Typeface.BOLD); letterSpacing = .10f }
        header.addView(title, LinearLayout.LayoutParams(0, dp(54), 1f))
        coinsLabel = TextView(this).apply { textSize = 15f; setTextColor(Color.rgb(255, 207, 91)); gravity = Gravity.CENTER }
        header.addView(coinsLabel); root.addView(header)
        status = TextView(this).apply { textSize = 16f; setTextColor(Color.rgb(178, 195, 218)); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(14)) }
        root.addView(status)
        board = PuzzleBoardView(this).also { it.listener = this }; root.addView(board, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        controls.addView(makeButton("HINT • 5 COINS") { useHint() }, weightedButton()); controls.addView(makeButton("RESTART") { startLevel() }, weightedButton()); root.addView(controls)
        root.addView(makeButton("WATCH VIDEO • +30 COINS") { showRewardedAd() }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(9) })
        bannerHolder = LinearLayout(this).apply { gravity = Gravity.CENTER }; root.addView(bannerHolder, LinearLayout.LayoutParams(-1, dp(60)))
        setContentView(root); updateLabels()
    }
    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply { text = label; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE); backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(27, 48, 72)); setOnClickListener { action() } }
    private fun weightedButton() = LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(6) }
    private fun startLevel() { lives = 3; val size = (5 + (level - 1) / 10).coerceIn(5, 9); board.setPuzzle(PuzzleGenerator.generate(size, level * 7919 + 41), size); updateLabels() }
    private fun updateLabels() { status.text = "LEVEL $level     •     LIVES $lives / 3"; coinsLabel.text = "◆  $coins" }
    override fun onWrongMove() { lives--; updateLabels(); if (lives <= 0) { Toast.makeText(this, "No lives left — restarting level", Toast.LENGTH_SHORT).show(); startLevel() } else Toast.makeText(this, "Path blocked! Try another arrow.", Toast.LENGTH_SHORT).show() }
    override fun onPuzzleSolved() {
        coins += 10 + level; level++; prefs.edit().putInt("level", level).putInt("coins", coins).apply(); updateLabels(); Toast.makeText(this, "Level complete! Coins earned.", Toast.LENGTH_SHORT).show(); levelsSinceAd++
        if (levelsSinceAd >= 3 && interstitialAd != null) {
            val ad = interstitialAd; interstitialAd = null; levelsSinceAd = 0
            ad?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() { startLevel(); loadInterstitial() }
                override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) { startLevel(); loadInterstitial() }
            }
            ad?.show(this) ?: startLevel()
        } else startLevel()
    }
    private fun useHint() { if (coins < 5) { Toast.makeText(this, "Watch a video to earn coins.", Toast.LENGTH_SHORT).show(); return }; if (board.removeOneValid()) { coins -= 5; prefs.edit().putInt("coins", coins).apply(); updateLabels() } }
    private fun loadBanner() { val view = AdView(this).apply { adUnitId = BANNER_ID; setAdSize(AdSize.BANNER) }; bannerHolder.removeAllViews(); bannerHolder.addView(view); view.loadAd(AdRequest.Builder().build()) }
    private fun loadRewarded() { RewardedAd.load(this, REWARDED_ID, AdRequest.Builder().build(), object : RewardedAdLoadCallback() { override fun onAdLoaded(ad: RewardedAd) { rewardedAd = ad }; override fun onAdFailedToLoad(error: LoadAdError) { rewardedAd = null } }) }
    private fun showRewardedAd() {
        val ad = rewardedAd
        if (ad == null) { Toast.makeText(this, "Video ad is loading. Try again shortly.", Toast.LENGTH_SHORT).show(); loadRewarded(); return }
        rewardedAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() { override fun onAdDismissedFullScreenContent() { loadRewarded() }; override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) { loadRewarded() } }
        ad.show(this) { coins += 30; prefs.edit().putInt("coins", coins).apply(); updateLabels(); Toast.makeText(this, "+30 coins", Toast.LENGTH_SHORT).show() }
    }
    private fun loadInterstitial() { InterstitialAd.load(this, INTERSTITIAL_ID, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() { override fun onAdLoaded(ad: InterstitialAd) { interstitialAd = ad }; override fun onAdFailedToLoad(error: LoadAdError) { interstitialAd = null } }) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

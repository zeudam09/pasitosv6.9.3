package com.pasitos.app

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.time.LocalDate
import kotlin.random.Random

/**
 * Anuncios con Google AdMob. Los usuarios Premium no los ven y ni siquiera se inicia el SDK.
 * Antes de pedir anuncios se muestra el formulario de consentimiento (UMP) donde la ley lo exige (EEE, Reino Unido...).
 * No se envia a los anunciantes ningun dato de pasos, plan ni salud.
 */
object Ads {
    /** true cuando ya se puede mostrar el banner. */
    var ready by mutableStateOf(false)
        private set
    private var started = false
    @Volatile private var initializing = false

    // Anuncios a pantalla completa (a veces de video): pocos y sin molestar.
    private const val GRACE_MS = 24L * 60 * 60 * 1000   // ninguno durante las primeras 24 h
    private const val COOLDOWN_MS = 5L * 60 * 1000      // minimo 5 minutos entre uno y otro
    private const val MAX_PER_DAY = 3                   // maximo 3 al dia
    private var interstitial: InterstitialAd? = null
    private var loadingInterstitial = false

    private fun adPrefs(c: Context) =
        c.applicationContext.getSharedPreferences("pasitos_ads", Context.MODE_PRIVATE)

    fun start(act: Activity) {
        if (started) return
        started = true
        adPrefs(act).let { if (!it.contains("first")) it.edit().putLong("first", System.currentTimeMillis()).apply() }
        val info = UserMessagingPlatform.getConsentInformation(act)
        val params = ConsentRequestParameters.Builder().build()
        info.requestConsentInfoUpdate(
            act, params,
            ConsentInformation.OnConsentInfoUpdateSuccessListener {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(
                    act, ConsentForm.OnConsentFormDismissedListener { initIfAllowed(act) }
                )
            },
            ConsentInformation.OnConsentInfoUpdateFailureListener { initIfAllowed(act) }
        )
        initIfAllowed(act)   // consentimiento guardado de una sesion anterior
    }

    private fun initIfAllowed(ctx: Context) {
        if (ready || initializing) return
        if (!UserMessagingPlatform.getConsentInformation(ctx).canRequestAds()) return
        initializing = true
        val app = ctx.applicationContext
        // Iniciar el SDK de anuncios pesa (puede trabar la pantalla varios segundos):
        // se hace en otro hilo para que la app y el boton de conteo respondan al instante.
        Thread {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder()
                    .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                    .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                    .build()
            )
            MobileAds.initialize(app) {
                Handler(Looper.getMainLooper()).post {
                    ready = true
                    preloadInterstitial(app)
                }
            }
        }.start()
    }

    /** Deja un anuncio a pantalla completa listo para mostrarlo despues (nunca bloquea nada). */
    fun preloadInterstitial(ctx: Context) {
        if (!ready || interstitial != null || loadingInterstitial) return
        loadingInterstitial = true
        InterstitialAd.load(
            ctx.applicationContext, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad; loadingInterstitial = false }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null; loadingInterstitial = false }
            }
        )
    }

    /**
     * Muestra un anuncio con cierta probabilidad. Solo si: no eres Premium, ya paso el primer dia,
     * pasaron 5 minutos desde el ultimo y no se llego a 3 hoy. Si no hay anuncio listo, no pasa nada.
     * En versiones de prueba (debug) se muestra siempre (cada 20 s) para poder verlo.
     */
    fun maybeShowInterstitial(act: Activity, chance: Double) {
        if (!ready || BillingManager.cachedPremium(act)) return
        val ad = interstitial
        if (ad == null) { preloadInterstitial(act); return }
        val p = adPrefs(act)
        val now = System.currentTimeMillis()
        val debug = BuildConfig.DEBUG
        if (!debug && now - p.getLong("first", now) < GRACE_MS) return
        if (now - p.getLong("last", 0L) < (if (debug) 20_000L else COOLDOWN_MS)) return
        val today = LocalDate.now().toString()
        val n = if (p.getString("day", "") == today) p.getInt("n", 0) else 0
        if (!debug && n >= MAX_PER_DAY) return
        if (!debug && Random.nextDouble() >= chance) return
        p.edit().putLong("last", now).putString("day", today).putInt("n", n + 1).apply()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { preloadInterstitial(act) }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { preloadInterstitial(act) }
        }
        interstitial = null
        ad.show(act)
    }

    /** true si la ley obliga a ofrecer un acceso a las opciones de privacidad de anuncios. */
    fun privacyOptionsRequired(ctx: Context): Boolean =
        UserMessagingPlatform.getConsentInformation(ctx).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(act: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(act, ConsentForm.OnConsentFormDismissedListener { })
    }
}

/** Banner inferior. */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { c ->
            AdView(c).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() }
    )
}

package com.pasitos.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Premium = suscripcion MENSUAL con renovacion automatica (suscripcion "pasitos_premium_monthly" en Play Console).
 * El PRECIO lo pones tu en Play Console; la app lo muestra tal cual lo devuelve Google Play.
 * Premium quita los anuncios y desbloquea el contenido extra del Plan.
 */
class BillingManager private constructor(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("pasitos_billing", Context.MODE_PRIVATE)
    private val _premium = MutableStateFlow(prefs.getBoolean("premium", false) || debugPremium())
    val premium: StateFlow<Boolean> = _premium
    private val _price = MutableStateFlow<String?>(null)
    val price: StateFlow<String?> = _price
    private var details: ProductDetails? = null
    private var offerToken: String? = null

    private val listener = PurchasesUpdatedListener { result, purchases ->
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) handle(purchases)
    }

    private val client: BillingClient = BillingClient.newBuilder(ctx)
        .setListener(listener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun connect() {
        if (client.isReady) { refresh(); return }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) refresh()
            }
            override fun onBillingServiceDisconnected() {}
        })
    }

    /** Consulta el precio y comprueba si ya compraste Premium (tambien sirve para "Restaurar compra"). */
    fun refresh() {
        if (!client.isReady) { connect(); return }
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID).setProductType(BillingClient.ProductType.SUBS).build()
        client.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        ) { _, res ->
            val d = res.productDetailsList.firstOrNull()
            details = d
            val offer = d?.subscriptionOfferDetails?.firstOrNull()
            offerToken = offer?.offerToken
            // la ultima fase es el precio normal mensual (si hubiera una prueba gratis, va antes)
            _price.value = offer?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice
        }
        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val owned = purchases.any { PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
                if (owned) handle(purchases) else setPremium(false)
            }
        }
    }

    fun buy(act: Activity) {
        val d = details ?: run { connect(); return }
        val token = offerToken ?: run { refresh(); return }
        val p = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).setOfferToken(token).build()
        client.launchBillingFlow(act, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(p)).build())
    }

    private fun handle(purchases: List<Purchase>) {
        purchases.filter { PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }.forEach { p ->
            if (!p.isAcknowledged) {
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
                ) { }
            }
            setPremium(true)
        }
    }

    /** Enlace de Google Play para ver o cancelar la suscripcion. */
    fun manageUrl(): String =
        "https://play.google.com/store/account/subscriptions?sku=$PRODUCT_ID&package=${ctx.packageName}"

    private fun setPremium(v: Boolean) {
        prefs.edit().putBoolean("premium", v).apply()
        _premium.value = v || debugPremium()
    }

    private fun debugPremium(): Boolean =
        BuildConfig.DEBUG && prefs.getBoolean("debug_premium", false)

    /** SOLO versiones de prueba (debug): activa o desactiva Premium para ver como se ve. En release no hace nada. */
    fun debugTogglePremium() {
        if (!BuildConfig.DEBUG) return
        prefs.edit().putBoolean("debug_premium", !prefs.getBoolean("debug_premium", false)).apply()
        _premium.value = prefs.getBoolean("premium", false) || debugPremium()
    }

    companion object {
        const val PRODUCT_ID = "pasitos_premium_monthly"
        @Volatile private var inst: BillingManager? = null
        fun get(c: Context): BillingManager = inst ?: synchronized(this) {
            inst ?: BillingManager(c.applicationContext).also { inst = it }
        }
        /** Lectura rapida (sin esperar a Google Play) para decidir si se inician los anuncios. */
        fun cachedPremium(c: Context): Boolean =
            c.applicationContext.getSharedPreferences("pasitos_billing", Context.MODE_PRIVATE).let {
                it.getBoolean("premium", false) || (BuildConfig.DEBUG && it.getBoolean("debug_premium", false))
            }
    }
}

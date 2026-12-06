package com.trinineba.quotesonlock

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/**
 * The Seasons pass through Google Play Billing. Google Play handles payment, renewal and cancelling; the app only
 * asks whether the pass is active, acknowledges new purchases, and remembers the answer for when it is offline.
 */
object SeasonsStores {
    fun create(context: Context): SeasonsStore = if (BuildConfig.PREVIEW) PretendStore else PlaySeasons.get(context)
}

/** The test build's store: no Google Play, no charge; "buying" turns the pass on, so the whole flow can be tried. */
private object PretendStore : SeasonsStore {
    override val available = true
    override fun refresh(context: Context) = Unit
    override fun price(context: Context, onPrice: (String?) -> Unit) = onPrice("$9.99 (test, no charge)")
    override fun buy(activity: Activity) = Seasons.setOwned(activity, true)
}

private class PlaySeasons private constructor(private val app: Context) : SeasonsStore {
    override val available = true
    private val main = Handler(Looper.getMainLooper())
    private var details: ProductDetails? = null

    private val client: BillingClient = BillingClient.newBuilder(app)
        .setListener { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) handle(purchases)
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Runs [then] once connected to Google Play; drops it quietly if Play isn't there. */
    private fun connected(then: () -> Unit) {
        if (client.isReady) { then(); return }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) then()
            }
            override fun onBillingServiceDisconnected() = Unit
        })
    }

    override fun refresh(context: Context) = connected {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            // Only a definite answer changes anything: offline, the last known state stands.
            if (result.responseCode == BillingClient.BillingResponseCode.OK) handle(purchases)
        }
    }

    private fun handle(purchases: List<Purchase>) {
        val active = purchases.filter { Seasons.PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
        active.filter { !it.isAcknowledged }.forEach { p ->
            // Unacknowledged purchases are refunded by Google after three days.
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { }
        }
        main.post { Seasons.setOwned(app, active.isNotEmpty()) }
    }

    private fun product(then: (ProductDetails?) -> Unit) {
        details?.let { then(it); return }
        connected {
            val params = QueryProductDetailsParams.newBuilder().setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(Seasons.PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build(),
                ),
            ).build()
            client.queryProductDetailsAsync(params) { result, found ->
                val d = if (result.responseCode == BillingClient.BillingResponseCode.OK) found.productDetailsList.firstOrNull() else null
                details = d
                main.post { then(d) }
            }
        }
    }

    override fun price(context: Context, onPrice: (String?) -> Unit) = product { d ->
        // The yearly base plan's last pricing phase is the renewing price (earlier phases are any trial or intro offer).
        onPrice(d?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice)
    }

    override fun buy(activity: Activity) = product { d ->
        val offer = d?.subscriptionOfferDetails?.firstOrNull() ?: return@product
        val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).setOfferToken(offer.offerToken).build()),
        ).build()
        client.launchBillingFlow(activity, flow)
    }

    companion object {
        @Volatile private var instance: PlaySeasons? = null
        fun get(context: Context): PlaySeasons = instance ?: synchronized(this) {
            instance ?: PlaySeasons(context.applicationContext).also { instance = it }
        }
    }
}

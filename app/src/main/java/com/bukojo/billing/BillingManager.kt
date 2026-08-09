package com.bukojo.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Tip jar over Google Play Billing (see TIPJAR_kotlin_handoff.md).
 * Consumable products only — a tip unlocks NOTHING, ever. Consuming immediately
 * doubles as Google's required acknowledgement and lets fans tip again.
 */
class BillingManager(
    context: Context,
    private val scope: CoroutineScope,
) : PurchasesUpdatedListener {

    companion object {
        // Must match the product IDs created in Play Console.
        val TIP_PRODUCT_IDS = listOf("tip_coffee", "tip_snack", "tip_meal")
    }

    private val _tips = MutableStateFlow<List<ProductDetails>>(emptyList())
    val tips: StateFlow<List<ProductDetails>> = _tips

    private val _thanks = MutableStateFlow(false)
    val thanks: StateFlow<Boolean> = _thanks
    fun clearThanks() { _thanks.value = false }

    private val billingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    fun start() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch { queryTips() }
                    scope.launch { drainUnconsumed() } // recover crashed-before-consume purchases
                }
            }

            override fun onBillingServiceDisconnected() {
                // ponytail: no reconnect loop — a tip jar retries on next app start
            }
        })
    }

    fun end() = billingClient.endConnection()

    private suspend fun queryTips() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                TIP_PRODUCT_IDS.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it)
                        .setProductType(ProductType.INAPP)
                        .build()
                }
            ).build()

        val result = billingClient.queryProductDetails(params)
        _tips.value = (result.productDetailsList ?: emptyList()).sortedBy {
            it.oneTimePurchaseOfferDetails?.priceAmountMicros ?: 0L
        }
    }

    fun tip(activity: Activity, product: ProductDetails) {
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(product)
                        .build()
                )
            ).build()
        billingClient.launchBillingFlow(activity, params)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK ->
                purchases?.forEach { scope.launch { handle(it) } }
            BillingClient.BillingResponseCode.USER_CANCELED -> { /* silent; not an error */ }
            else -> { /* do not thank */ }
        }
    }

    private suspend fun handle(purchase: Purchase) {
        // PENDING (cash/slow payments) consumes later, via drainUnconsumed on next launch
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        consume(purchase)
    }

    /** Consume = acknowledge + make re-purchasable. Thank only on success. */
    private suspend fun consume(purchase: Purchase) {
        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        val result = billingClient.consumePurchase(params)
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            _thanks.value = true
        }
    }

    private suspend fun drainUnconsumed() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(ProductType.INAPP).build()
        val result = billingClient.queryPurchasesAsync(params)
        result.purchasesList.forEach { scope.launch { handle(it) } }
    }
}

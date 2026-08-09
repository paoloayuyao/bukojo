# Handoff: "Support the developer" tip jar (native Kotlin / Google Play Billing)

**Audience:** the dev agent building the app. **Goal for the human:** the app is 100% free, nothing is ever behind a paywall. A tip jar lets users voluntarily support future updates. A tip unlocks **nothing** — it just says "thank you."

This is the Google-intended pattern for exactly this use case and is fully within the Play [Payments policy](https://support.google.com/googleplay/android-developer/answer/9858738). All money flows through Google Play Billing (required, since we are not a tax-exempt charity). Google's fee applies: **15%** on the first $1M/year, 30% above.

---

## 1. Design decisions (do not skip — these are the load-bearing ones)

- **Products are CONSUMABLE, not managed/non-consumable.** A non-consumable can be purchased only once per account — that would block a fan who wants to tip again later. Consumables can be re-purchased indefinitely. We consume the purchase **immediately** on receipt.
- **Consuming satisfies the acknowledgement requirement.** Google auto-refunds any purchase not acknowledged within 3 days; for consumables, calling `consumeAsync` *is* the acknowledgement. So: purchase → consume → show thanks. Never leave a purchase un-consumed.
- **No entitlement, no server.** A tip grants nothing, so there is nothing to unlock, verify server-side, or restore. Client-only is fine here. (If we ever add perks, that changes — see §7.)
- **Idempotent thank-you.** Show the thanks on a successful consume, not on click, so a failed/cancelled purchase doesn't falsely thank the user.

---

## 2. Google Play Console setup (human does this once)

1. Play Console → your app → **Monetize → Products → In-app products → Create product**.
2. Create a few tiers. Suggested IDs (lowercase, stable, never reuse/rename after launch):

   | Product ID   | Suggested name        | Price band |
   |--------------|-----------------------|------------|
   | `tip_coffee` | Buy me a coffee       | ~$0.99     |
   | `tip_snack`  | Buy me a snack        | ~$2.99     |
   | `tip_meal`   | Buy me a meal         | ~$4.99     |

   Add more/higher tiers freely. Keep IDs in sync with the `TIP_PRODUCT_IDS` list in code.
3. Set each product **Active**.
4. **License testers** (Play Console → Setup → License testing): add tester Google accounts so they can run test purchases **without being charged**. Test purchases still exercise the real flow end-to-end.
5. The app must be uploaded to at least an **internal testing** track for billing to work — billing does **not** work on a debug build sideloaded outside a Play track, and product queries return empty until the store has processed the release (can take a few hours after first upload).

---

## 3. Dependency

`build.gradle.kts` (module):

```kotlin
dependencies {
    // Play Billing Library — check release-notes for the latest patch before pinning:
    // https://developer.android.com/google/play/billing/release-notes
    implementation("com.android.billingclient:billing-ktx:9.1.0")
}
```

The `-ktx` artifact gives the coroutine suspend functions used below.

`AndroidManifest.xml` — the billing permission (usually added automatically by the library, but confirm it's present):

```xml
<uses-permission android:name="com.android.vending.BILLING" />
```

---

## 4. Implementation

> **VERSION NOTE for the implementing agent:** signatures below target Billing Library **9.x**. A few shapes changed across v6→v9 — most notably `queryProductDetails` returns a **result wrapper** (`QueryProductDetailsResult` / `ProductDetailsResult`) exposing `productDetailsList`, rather than a bare `List<ProductDetails>`, since v8. If the pinned version differs, reconcile against that version's [release notes](https://developer.android.com/google/play/billing/release-notes) — the overall flow (connect → query → launch → onPurchasesUpdated → consume) is unchanged.

`BillingManager.kt`:

```kotlin
import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import com.android.billingclient.api.BillingClient.ProductType
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Tip jar over Google Play Billing. Consumable products only, no entitlements.
 * Lifecycle: create one instance (e.g. app-scoped or screen-scoped), call start(),
 * call end() when done.
 */
class BillingManager(
    context: Context,
    private val scope: CoroutineScope,
) : PurchasesUpdatedListener {

    companion object {
        // Must match the product IDs created in Play Console (§2).
        val TIP_PRODUCT_IDS = listOf("tip_coffee", "tip_snack", "tip_meal")
    }

    // UI observes these.
    private val _tips = MutableStateFlow<List<ProductDetails>>(emptyList())
    val tips: StateFlow<List<ProductDetails>> = _tips

    private val _thanks = MutableStateFlow(false)   // flip true on a successful tip
    val thanks: StateFlow<Boolean> = _thanks
    fun clearThanks() { _thanks.value = false }

    private val billingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    /** Connect (with simple reconnect) then load product details. */
    fun start() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch { queryTips() }
                    scope.launch { drainUnconsumed() } // recover crashed-before-consume purchases
                }
            }
            override fun onBillingServiceDisconnected() {
                // Reconnect lazily on next call; for a tip jar, retry on next start() is enough.
                // ponytail: no exponential-backoff reconnect loop — this isn't a subscription app.
            }
        })
    }

    fun end() = billingClient.endConnection()

    /** Load the sellable tip products for display. */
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

        val result = billingClient.queryProductDetails(params) // suspend (ktx)
        // v9: result.productDetailsList holds the fetched ProductDetails.
        val list = result.productDetailsList ?: emptyList()
        // Sort by price so tiers render low→high.
        _tips.value = list.sortedBy {
            it.oneTimePurchaseOfferDetails?.priceAmountMicros ?: 0L
        }
    }

    /** Launch the purchase UI for a chosen tip. Call from an Activity. */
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

    /** Callback for every purchase state change. */
    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK ->
                purchases?.forEach { scope.launch { handle(it) } }
            BillingClient.BillingResponseCode.USER_CANCELED -> { /* silent; not an error */ }
            else -> { /* log for diagnostics; do not thank */ }
        }
    }

    private suspend fun handle(purchase: Purchase) {
        // PENDING (e.g. cash/slow payment) grants nothing yet; consume only when PURCHASED.
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        consume(purchase)
    }

    /** Consume = acknowledge + make re-purchasable. Idempotent on the token. */
    private suspend fun consume(purchase: Purchase) {
        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        val result = billingClient.consumePurchase(params) // suspend (ktx)
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            _thanks.value = true // UI shows the thank-you, then calls clearThanks()
        }
    }

    /** On startup, consume anything left un-consumed from a prior crash/interruption. */
    private suspend fun drainUnconsumed() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(ProductType.INAPP).build()
        val result = billingClient.queryPurchasesAsync(params) // suspend (ktx)
        result.purchasesList.forEach { scope.launch { handle(it) } }
    }
}
```

Minimal UI wiring (Compose sketch — adapt to the app's actual UI):

```kotlin
@Composable
fun TipJar(billing: BillingManager, activity: Activity) {
    val tips by billing.tips.collectAsState()
    val thanks by billing.thanks.collectAsState()

    Column {
        Text("Everything's free. If it's useful and you'd like to support updates — thank you 💛")
        tips.forEach { p ->
            val price = p.oneTimePurchaseOfferDetails?.formattedPrice ?: ""
            Button(onClick = { billing.tip(activity, p) }) {
                Text("${p.name}  $price")
            }
        }
    }

    if (thanks) {
        // Snackbar / dialog: "Thank you so much! 💛"
        LaunchedEffect(Unit) { /* show */ ; billing.clearThanks() }
    }
}
```

Wire lifecycle: `billing.start()` when the screen/app starts, `billing.end()` when it's disposed.

---

## 5. Edge cases the code already handles

- **User cancels** → `USER_CANCELED`, silent, no thanks. ✅
- **Pending payment** (cash/carrier) → not consumed until it flips to `PURCHASED`; `drainUnconsumed()` catches the later completion on next launch. ✅
- **App killed after pay, before consume** → `drainUnconsumed()` on next `start()` consumes it and thanks the user. ✅
- **Repeat tips** → consumable, so unlimited. ✅
- **Empty product list** → usually means the release hasn't propagated to the store yet, IDs mismatch, or the account isn't a license tester on a non-published build. See §6.

---

## 6. Testing

- Add the tester's Google account under **License testing** in Play Console → real UI, **no charge**.
- Install the app **from a Play track** (internal testing is fine) with that account — billing doesn't work on an off-Play sideload.
- First upload: product queries can return empty for a few hours until Google processes the products/release.
- Google's [test guide](https://developer.android.com/google/play/billing/test) covers static test responses too.

---

## 7. Policy / ToS notes (why it's built this way)

- Money for in-app things **must** use Google Play Billing unless it's a tax-exempt (charity) donation — which this isn't — so external tip links (Ko-fi/PayPal) inside the app are **not** a safe substitute here. See the [Payments policy](https://support.google.com/googleplay/android-developer/answer/9858738). (US-only apps got an exemption Oct 2025, but don't rely on it for a global release.)
- Nothing is gated, so this stays a pure "tip jar," which is explicitly fine.
- **If perks are ever added** (e.g. "supporters get a badge"), it stops being a pure tip: you'd likely switch that item to a **non-consumable** entitlement, persist it, and add a "restore purchases" path (`queryPurchasesAsync` on launch). Not needed for tips-only.

---

## References
- [Integrate the Play Billing Library](https://developer.android.com/google/play/billing/integrate)
- [Billing Library release notes](https://developer.android.com/google/play/billing/release-notes)
- [Test Play Billing](https://developer.android.com/google/play/billing/test)
- [Play Payments policy](https://support.google.com/googleplay/android-developer/answer/9858738)

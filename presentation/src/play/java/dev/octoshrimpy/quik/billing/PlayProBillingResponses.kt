package dev.octoshrimpy.quik.billing

import com.android.billingclient.api.BillingClient

internal object PlayProBillingResponses {

    fun shouldShowPurchaseIncompleteToast(responseCode: Int): Boolean {
        return responseCode != BillingClient.BillingResponseCode.OK &&
            responseCode != BillingClient.BillingResponseCode.USER_CANCELED &&
            responseCode != BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED
    }
}
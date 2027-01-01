package dev.octoshrimpy.quik.billing

import com.android.billingclient.api.BillingClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayProBillingPurchaseIncompleteTest {

    @Test
    fun incompleteToast_forGenericBillingError() {
        assertTrue(
            PlayProBillingResponses.shouldShowPurchaseIncompleteToast(
                BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            ),
        )
    }

    @Test
    fun noIncompleteToast_forUserCanceledOrOwnedOrOk() {
        assertFalse(
            PlayProBillingResponses.shouldShowPurchaseIncompleteToast(
                BillingClient.BillingResponseCode.USER_CANCELED,
            ),
        )
        assertFalse(
            PlayProBillingResponses.shouldShowPurchaseIncompleteToast(
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED,
            ),
        )
        assertFalse(
            PlayProBillingResponses.shouldShowPurchaseIncompleteToast(
                BillingClient.BillingResponseCode.OK,
            ),
        )
    }
}
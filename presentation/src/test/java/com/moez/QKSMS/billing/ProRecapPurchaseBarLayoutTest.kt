package dev.octoshrimpy.quik.billing

import android.view.LayoutInflater
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.databinding.ProRecapControllerBinding
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class ProRecapPurchaseBarLayoutTest {

    @Test
    fun playLayoutDeclaresFixedPurchaseBar() {
        val context = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        val binding = ProRecapControllerBinding.inflate(LayoutInflater.from(context), null, false)
        assertNotNull(binding.proPurchaseBar)
        assertNotNull(binding.proPrice)
    }
}
/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.gallery

import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import com.github.chrisbanes.photoview.PhotoView
import dev.octoshrimpy.quik.databinding.GalleryActivityBinding
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = android.app.Application::class,
)
class GalleryViewerInsetsTest {

    @Before
    fun setUp() {
        dev.octoshrimpy.quik.feature.compose.GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun applyMediaPadding_offsetsPagerBelowToolbarAndStatusBar() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(dev.octoshrimpy.quik.R.style.AppTheme)

        val binding = GalleryActivityBinding.inflate(activity.layoutInflater)
        activity.setContentView(binding.root)
        GalleryViewerInsets.applyMediaPadding(binding)
        binding.toolbarTitle.text = "bnb-dinan-salon.jpg"

        val photo = PhotoView(activity)
        binding.pager.adapter = object : androidx.recyclerview.widget.RecyclerView.Adapter<androidx.recyclerview.widget.RecyclerView.ViewHolder>() {
            override fun getItemCount() = 1
            override fun onCreateViewHolder(
                parent: android.view.ViewGroup,
                viewType: Int,
            ): androidx.recyclerview.widget.RecyclerView.ViewHolder {
                val frame = FrameLayout(parent.context).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    addView(photo, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                }
                return object : androidx.recyclerview.widget.RecyclerView.ViewHolder(frame) {}
            }
            override fun onBindViewHolder(holder: androidx.recyclerview.widget.RecyclerView.ViewHolder, position: Int) = Unit
        }

        val density = activity.resources.displayMetrics.density
        val statusBarPx = (24 * density).toInt()
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, statusBarPx, 0, 0))
            .build()
        ViewCompat.dispatchApplyWindowInsets(binding.root, insets)

        binding.root.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.EXACTLY),
        )
        binding.root.layout(0, 0, 1080, 2400)

        val metrics = GalleryViewerInsets.measure(binding, photo)
        assertTrue(metrics.statusBarInsetPx >= statusBarPx - 2)
        assertTrue(metrics.pagerPaddingTopPx >= statusBarPx + binding.toolbar.height - 4)
    }
}
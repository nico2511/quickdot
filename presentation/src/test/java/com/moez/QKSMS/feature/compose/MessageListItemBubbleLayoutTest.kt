/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    qualifiers = "w412dp-h892dp-xxhdpi",
    packageName = "app.quickdot.sms",
    manifest = Config.NONE,
    application = RobolectricQKApplication::class,
)
class MessageListItemBubbleLayoutTest {

    @Before
    fun setUp() {
        GalleryStripRobolectric.ensureAppComponent()
    }

    @Test
    fun incomingLayoutHasNoAccentDotOverlay() {
        val activity = themedActivity(night = false)
        val root = LayoutInflater.from(activity).inflate(R.layout.message_list_item_in, null, false)
        val bubble = root.findViewById<ViewGroup>(R.id.bubble)
        assertEquals(1, bubble.childCount)
    }

    @Test
    fun asymmetricIncomingBubbleUsesGradientDrawableWithAccent() {
        val activity = themedActivity(night = false)
        val bubble = View(activity)
        val accent = 0xFFE91E63.toInt()
        AsymmetricBubbleStyle.apply(
            bubble,
            activity,
            isOutgoing = false,
            segment = AsymmetricBubbleStyle.Segment.ONLY,
            night = false,
            customOutgoingFill = null,
            threadAccent = accent,
        )
        val drawable = bubble.background
        assertTrue(drawable is GradientDrawable)
        assertEquals(AsymmetricBubbleStyle.incomingFill(night = false), (drawable as GradientDrawable).color?.defaultColor)
    }

    @Test
    fun incomingBubbleStaysInsideScreenWithEndInset() {
        val activity = themedActivity(night = false)
        val root = LayoutInflater.from(activity).inflate(R.layout.message_list_item_in, null, false)
        val body = root.findViewById<TextView>(R.id.body)
        val bubble = root.findViewById<View>(R.id.bubble)

        body.maxWidth = BubbleUtils.bodyMaxWidthPx(activity)
        body.text = "Bonjour, ceci est un message reçu assez long pour tester la marge."
        bubble.setBackgroundResource(R.drawable.message_in_only)

        layoutAtScreenWidth(activity, root)

        assertTrue("bulle entrante hors écran", bubble.right <= root.width)
        val endGap = root.width - bubble.right
        assertTrue("marge droite absente ($endGap px)", endGap >= dp(activity, 24))
        assertNoNegativeHorizontalMarginOnContentWrapper(root, incoming = true)
    }

    @Test
    fun outgoingBubbleWithLinkKeepsTintAndStaysNarrowerThanRow() {
        val activity = themedActivity(night = true)
        val root = LayoutInflater.from(activity).inflate(R.layout.message_list_item_out, null, false)
        val body = root.findViewById<TextView>(R.id.body)
        val bubble = root.findViewById<View>(R.id.bubble)

        body.maxWidth = BubbleUtils.bodyMaxWidthPx(activity)
        body.text = "Regarde https://example.com/path/to/resource pour les détails"
        val bubbleInk = ContextCompat.getColor(activity, R.color.bubbleOutgoingText)
        body.setTextColor(bubbleInk)
        body.setLinkTextColor(bubbleInk)
        bubble.setBackgroundResource(R.drawable.message_only)
        bubble.backgroundTintList = ContextCompat.getColorStateList(activity, R.color.bubbleOutgoing)

        layoutAtScreenWidth(activity, root)

        assertTrue("bulle sortante pleine largeur", bubble.width < root.width - dp(activity, 48))
        assertNotNull(bubble.background)
        assertEquals(bubbleInk, body.currentTextColor)
        assertEquals(bubbleInk, body.linkTextColors.defaultColor)
        assertTrue("padding bulle absent", bubble.paddingLeft > 0 || bubble.paddingTop > 0)
        assertNoNegativeHorizontalMarginOnContentWrapper(root, incoming = false)
    }

    @Test
    fun bodyMaxWidthCapsLongUrlLine() {
        val activity = themedActivity(night = false)
        val max = BubbleUtils.bodyMaxWidthPx(activity)
        val screen = activity.resources.displayMetrics.widthPixels
        assertTrue(max < screen)
        assertTrue(max >= (screen * 0.7f).toInt())
    }

    private fun themedActivity(night: Boolean): Activity {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        if (night) {
            activity.resources.configuration.uiMode =
                activity.resources.configuration.uiMode or android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
        return activity
    }

    private fun layoutAtScreenWidth(activity: Activity, root: View) {
        val width = activity.resources.displayMetrics.widthPixels
        val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        root.measure(widthSpec, heightSpec)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
    }

    private fun assertNoNegativeHorizontalMarginOnContentWrapper(root: View, incoming: Boolean) {
        val wrappers = mutableListOf<LinearLayout>()
        collectLinearLayouts(root, wrappers)
        val contentWrapper = wrappers.firstOrNull { layout ->
            val lp = layout.layoutParams as? ViewGroup.MarginLayoutParams ?: return@firstOrNull false
            when {
                incoming -> lp.marginEnd >= dp(layout.context, 36) - 2
                else -> lp.marginStart >= dp(layout.context, 36) - 2 && lp.marginEnd >= dp(layout.context, 12) - 2
            }
        }
        assertNotNull("conteneur à marge positive introuvable", contentWrapper)
        val wrapperLp = contentWrapper!!.layoutParams as ViewGroup.MarginLayoutParams
        assertTrue(wrapperLp.marginStart >= 0)
        assertTrue(wrapperLp.marginEnd >= 0)
    }

    private fun collectLinearLayouts(view: View, out: MutableList<LinearLayout>) {
        if (view is LinearLayout) {
            out += view
        }
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                collectLinearLayouts(view.getChildAt(i), out)
            }
        }
    }

    private fun dp(context: android.content.Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
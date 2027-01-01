package dev.octoshrimpy.quik.test.ui

import android.graphics.Canvas
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.feature.conversations.ConversationItemTouchCallback
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import android.preference.PreferenceManager
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import io.reactivex.disposables.CompositeDisposable
import android.os.Looper
import org.robolectric.Shadows.shadowOf

object UxLot4SwipeCapture {

    fun renderSwipedRow(activity: AppCompatActivity, variant: UiScreenshotHarness.ThemeVariant): View {
        val inflater = activity.layoutInflater
        val row = inflater.inflate(R.layout.conversation_list_item, null, false)
        row.findViewById<android.widget.TextView>(R.id.title).text = "Alex"
        row.findViewById<android.widget.TextView>(R.id.snippet).text = "Prêt pour demain ?"
        UiScreenshotHarness.measureExactWidth(row, UiScreenshotHarness.SCREEN_WIDTH_PX)

        val shared = PreferenceManager.getDefaultSharedPreferences(activity)
        val prefs = Preferences(activity, RxSharedPreferences.create(shared), shared)
        prefs.theme().set(AccentPresets.COBALT)
        prefs.swipeRight.set(Preferences.SWIPE_ACTION_ARCHIVE)
        val colors = Colors(activity, prefs, ProBillingHook(prefs, PlayStyleEnforcement()))
        val callback = ConversationItemTouchCallback(colors, CompositeDisposable(), prefs, activity)
        shadowOf(Looper.getMainLooper()).idle()
        val parent = RecyclerView(activity).apply {
            layoutManager = androidx.recyclerview.widget.LinearLayoutManager(activity)
        }
        val holder = object : RecyclerView.ViewHolder(row) {}
        val bitmap = android.graphics.Bitmap.createBitmap(
            UiScreenshotHarness.SCREEN_WIDTH_PX,
            row.height,
            android.graphics.Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(bitmap)
        canvas.drawColor(activity.resolveThemeColor(android.R.attr.windowBackground))
        row.draw(canvas)
        callback.onChildDraw(
            canvas,
            parent,
            holder,
            UiScreenshotHarness.SCREEN_WIDTH_PX * 0.35f,
            0f,
            ItemTouchHelper.ACTION_STATE_SWIPE,
            true,
        )
        val image = android.widget.ImageView(activity).apply {
            setImageBitmap(bitmap)
        }
        UiScreenshotHarness.measureExactWidth(image, UiScreenshotHarness.SCREEN_WIDTH_PX)
        return image
    }
}
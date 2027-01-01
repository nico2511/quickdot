package dev.octoshrimpy.quik.feature.ux

import android.app.Activity
import android.view.View
import android.widget.ImageView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
  sdk = [33],
  packageName = "app.quickdot.sms",
  manifest = Config.NONE,
  application = android.app.Application::class,
)
class UxLot1TouchTargetRobolectricTest {

  private fun touchPx(activity: Activity) = (48 * activity.resources.displayMetrics.density).toInt()

  @Test
  fun mmsAudioPlayPause_has48dpTouchTarget() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val item = activity.layoutInflater.inflate(R.layout.mms_audio_preview_list_item, null, false)
    val play = item.findViewById<ImageView>(R.id.playPause)
    measure(activity, item)
    val touchPx = touchPx(activity)
    assertEquals(touchPx, play.measuredWidth)
    assertEquals(touchPx, play.measuredHeight)
    assertEquals(activity.getString(R.string.compose_record_audio_msg_play_pause_cd), play.contentDescription)
  }

  @Test
  fun contactsClear_has48dpTouchTarget() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val root = activity.layoutInflater.inflate(R.layout.contacts_activity, null, false)
    measure(activity, root)
    val clear = root.findViewById<ImageView>(R.id.cancel)
    clear.visibility = View.VISIBLE
    measure(activity, root)
    val touchPx = touchPx(activity)
    assertEquals(touchPx, clear.measuredWidth)
    assertEquals(touchPx, clear.measuredHeight)
  }

  @Test
  fun qkreplySendAndSim_have48dpTouchTargets() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val root = activity.layoutInflater.inflate(R.layout.qkreply_activity, null, false)
    val send = root.findViewById<ImageView>(R.id.send)
    val sim = root.findViewById<ImageView>(R.id.sim)
    measure(activity, root)
    val touchPx = touchPx(activity)
    assertEquals(touchPx, send.measuredHeight)
    assertEquals(touchPx, sim.measuredHeight)
    assertTrue(send.measuredWidth >= touchPx - 1)
  }

  private fun measure(activity: Activity, view: View) {
    val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
    val height = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY)
    view.measure(width, height)
    view.layout(0, 0, view.measuredWidth, view.measuredHeight)
  }
}
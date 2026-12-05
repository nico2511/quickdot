package dev.octoshrimpy.quik.feature.camerapill

import android.content.Context
import android.preference.PreferenceManager
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillBridgeImpl
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.manager.ActiveConversationManager
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.Preferences
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class)
class CameraPillActivityDelegateAttachTest {

    private lateinit var context: Context
    private lateinit var prefs: Preferences
    private lateinit var sharedPrefs: android.content.SharedPreferences
    private lateinit var bridge: CameraPillBridgeImpl

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        context = app
        AppComponentManager.init(app)
        sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs = Preferences(context, RxSharedPreferences.create(sharedPrefs), sharedPrefs)
        bridge = CameraPillBridgeImpl(context, object : ActiveConversationManager {
            override fun setActiveConversation(threadId: Long?) = Unit
            override fun getActiveConversation(): Long? = null
        })
    }

    @Test
    fun attachIfEnabled_settingOff_doesNotAddOverlay() {
        sharedPrefs.edit().putBoolean("cameraPillEnabled", false).apply()
        val delegate = CameraPillActivityDelegate(
            prefs = prefs,
            bridge = bridge,
            navigator = Navigator(context),
            calibrationPreferences = CameraPillCalibrationPreferences(context),
        )
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        delegate.attachIfEnabled(activity)
        val decor = activity.window.decorView as ViewGroup
        assertNull(decor.findViewById(R.id.cameraPillOverlay))
        assertNull(delegate.overlayForTest())
    }

    @Test
    fun attachIfEnabled_settingOn_addsDecorOverlay() {
        sharedPrefs.edit().putBoolean("cameraPillEnabled", true).apply()
        val delegate = CameraPillActivityDelegate(
            prefs = prefs,
            bridge = bridge,
            navigator = Navigator(context),
            calibrationPreferences = CameraPillCalibrationPreferences(context),
        )
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        delegate.attachIfEnabled(activity)
        val decor = activity.window.decorView as ViewGroup
        assertNotNull(decor.findViewById(R.id.cameraPillOverlay))
        assertNotNull(delegate.overlayForTest())
    }
}
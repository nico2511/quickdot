package dev.octoshrimpy.quik.feature.camerapill

import android.content.Context
import android.preference.PreferenceManager
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.PlayStyleEnforcement
import dev.octoshrimpy.quik.camerapill.CameraPillBridgeImpl
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.manager.ActiveConversationManager
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import org.junit.Assert.assertEquals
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
    private lateinit var colors: Colors
    private lateinit var fontProvider: FontProvider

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
        val prefsForColors = Preferences(context, RxSharedPreferences.create(sharedPrefs), sharedPrefs)
        colors = Colors(context, prefsForColors, ProBillingHook(prefsForColors, PlayStyleEnforcement()))
        fontProvider = FontProvider(context)
    }

    private fun delegate() = CameraPillActivityDelegate(
        prefs = prefs,
        bridge = bridge,
        navigator = Navigator(context),
        calibrationPreferences = CameraPillCalibrationPreferences(context),
        colors = colors,
        fontProvider = fontProvider,
    )

    @Test
    fun attachIfEnabled_settingOff_doesNotAddOverlay() {
        sharedPrefs.edit().putBoolean("cameraPillEnabled", false).apply()
        val delegate = delegate()
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        delegate.attachIfEnabled(activity)
        val decor = activity.window.decorView as ViewGroup
        assertNull(decor.findViewById(R.id.cameraPillOverlay))
        assertNull(delegate.overlayForTest())
    }

    @Test
    fun syncSystemUi_settingOff_doesNotInstallPillFullscreen() {
        sharedPrefs.edit().putBoolean("cameraPillEnabled", false).apply()
        val delegate = delegate()
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setContentView(android.widget.FrameLayout(activity))
        delegate.syncSystemUi(activity)
        val content = activity.findViewById<android.view.View>(android.R.id.content)!!
        androidx.core.view.ViewCompat.dispatchApplyWindowInsets(
            content,
            androidx.core.view.WindowInsetsCompat.Builder()
                .setInsets(
                    androidx.core.view.WindowInsetsCompat.Type.statusBars(),
                    androidx.core.graphics.Insets.of(0, 80, 0, 0),
                )
                .build(),
        )
        assertEquals(80, content.paddingTop)
    }

    @Test
    fun attachIfEnabled_settingOn_addsDecorOverlay() {
        sharedPrefs.edit().putBoolean("cameraPillEnabled", true).apply()
        val delegate = delegate()
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        delegate.attachIfEnabled(activity)
        val decor = activity.window.decorView as ViewGroup
        assertNotNull(decor.findViewById(R.id.cameraPillOverlay))
        assertNotNull(delegate.overlayForTest())
    }
}
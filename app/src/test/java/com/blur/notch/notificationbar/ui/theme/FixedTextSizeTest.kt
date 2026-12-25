package com.blur.notch.notificationbar.ui.theme

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.blur.notch.notificationbar.MainActivity
import com.blur.notch.notificationbar.ui.callend.CallEndActivity
import com.blur.notch.notificationbar.ui.localization.AppLocaleContext
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** D-146: a phone set to 200% text must not change any Blur Notch surface. */
@RunWith(RobolectricTestRunner::class)
class FixedTextSizeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun phoneFontSizeNeverReachesTheApp() {
        RuntimeEnvironment.setFontScale(2f)
        val app = RuntimeEnvironment.getApplication()
        assertEquals("the phone really is at 200%", 2f, app.resources.configuration.fontScale)
        assertEquals("overlay, reply and after-call text", 1f, AppLocaleContext.wrap(app, "en").resources.configuration.fontScale)
        // attach only: no onCreate, so no Firebase or ads start here
        assertEquals("main window and its dialogs", 1f,
            Robolectric.buildActivity(MainActivity::class.java).get().resources.configuration.fontScale)
        assertEquals("after-call window", 1f,
            Robolectric.buildActivity(CallEndActivity::class.java).get().resources.configuration.fontScale)

        var inside = 0f
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, 2f)) {
                AppTheme { inside = LocalDensity.current.fontScale }
            }
        }
        compose.waitForIdle()
        assertEquals("everything drawn in AppTheme", 1f, inside)
    }
}

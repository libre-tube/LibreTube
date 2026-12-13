package com.github.libretube.helpers

import android.app.Application
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.github.libretube.constants.PreferenceKeys
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, manifest = Config.NONE, sdk = [35])
class CallPlaybackPreferenceTest {
    @Test
    fun playerStartsWithStringPreferenceFromPreviousInstall() {
        val context = RuntimeEnvironment.getApplication()
        PreferenceHelper.initialize(context)
        // The first debug build used a newer preference schema than v32.1.
        PreferenceHelper.putInt(PreferenceKeys.PREFERENCE_VERSION, 13)
        val key = PreferenceKeys.ALLOW_PLAYBACK_DURING_CALL
        for ((stored, expected) in listOf("true" to true, "false" to false, "invalid" to false)) {
            PreferenceHelper.putString(key, stored)
            PreferenceHelper.migrate()
            PlayerHelper.createPlayer(context, DefaultTrackSelector(context)).release()
            assertEquals(expected, PreferenceHelper.settings.all[key])
        }
    }
}

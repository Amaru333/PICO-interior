package com.example.picointerior.p83c4a91e

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.picointerior.p83c4a91e.platform.LaunchActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StarterLaunchTest {
    @Test
    fun launchStarterActivity() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, LaunchActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            assertEquals(LaunchActivity::class.java, activity.javaClass)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}

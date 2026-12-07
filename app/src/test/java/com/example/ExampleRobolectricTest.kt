package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DifficultyLevel
import com.example.data.model.ExerciseCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("FitnessApp", appName)
    }

    @Test
    fun `exercise catalog supports 20s and 60s across difficulty levels`() {
        val dumbbell = ExerciseCatalog.byId("dumbbell_curl")
        val pushup = ExerciseCatalog.byId("pushup_classic")

        val easy20 = dumbbell.estimatedReps(20, DifficultyLevel.EASY)
        val adv60 = dumbbell.estimatedReps(60, DifficultyLevel.ADVANCE)
        assertTrue(adv60 > easy20)

        val pushupCal = pushup.estimatedCalories(60, DifficultyLevel.INTERMEDIATE)
        assertTrue(pushupCal > 0)
    }
}

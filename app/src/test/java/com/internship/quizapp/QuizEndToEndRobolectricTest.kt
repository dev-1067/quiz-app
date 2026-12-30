package com.internship.quizapp

import android.content.Intent
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.content.IntentCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.internship.quizapp.ui.MainActivity
import com.internship.quizapp.ui.QuizActivity
import com.internship.quizapp.ui.ResultActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuizEndToEndRobolectricTest {

    @Test
    fun mainActivityStartsQuizWithSelectedTopicAndCount() {
        val main = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        main.findViewById<Chip>(R.id.chipTopicAndroid).isChecked = true
        main.findViewById<Chip>(R.id.chipCount5).isChecked = true
        main.findViewById<Button>(R.id.btnStartQuiz).performClick()

        val started = shadowOf(main).nextStartedActivity
        assertNotNull(started)
        assertEquals(QuizActivity::class.java.name, started.component?.className)
        assertEquals(5, started.getIntExtra(QuizActivity.EXTRA_COUNT, 0))
    }

    @Test
    fun quizFlowSelectsOptionsHandlesTimeoutAndOpensResultsReview() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), QuizActivity::class.java).apply {
            putExtra(QuizActivity.EXTRA_TOPIC, "Android & Kotlin")
            putExtra(QuizActivity.EXTRA_COUNT, 5)
            putExtra(QuizActivity.EXTRA_USE_LIVE_API, false)
        }
        val quiz = Robolectric.buildActivity(QuizActivity::class.java, intent).setup().get()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("Question 1 of 5", quiz.findViewById<TextView>(R.id.tvQuestionProgress).text.toString())

        // Question 1: select option 0
        quiz.findViewById<MaterialCardView>(R.id.cardOption0).performClick()
        assertEquals(View.VISIBLE, quiz.findViewById<View>(R.id.tvFeedback).visibility)
        assertEquals(View.VISIBLE, quiz.findViewById<View>(R.id.btnNextQuestion).visibility)
        quiz.findViewById<Button>(R.id.btnNextQuestion).performClick()

        // Question 2: simulate timer expiration
        assertEquals("Question 2 of 5", quiz.findViewById<TextView>(R.id.tvQuestionProgress).text.toString())
        quiz.handleTimeout()
        assertEquals("0s", quiz.findViewById<TextView>(R.id.tvTimer).text.toString())
        quiz.findViewById<Button>(R.id.btnNextQuestion).performClick()

        // Questions 3..5: select options and finish
        for (step in 3..5) {
            assertEquals("Question $step of 5", quiz.findViewById<TextView>(R.id.tvQuestionProgress).text.toString())
            quiz.findViewById<MaterialCardView>(R.id.cardOption1).performClick()
            quiz.findViewById<Button>(R.id.btnNextQuestion).performClick()
        }

        val resultIntent = shadowOf(quiz).nextStartedActivity
        assertNotNull(resultIntent)
        assertEquals(ResultActivity::class.java.name, resultIntent.component?.className)
        assertEquals(5, resultIntent.getIntExtra(ResultActivity.EXTRA_TOTAL, 0))

        val resultActivity = Robolectric.buildActivity(ResultActivity::class.java, resultIntent).setup().get()
        val reviewRv = resultActivity.findViewById<RecyclerView>(R.id.recyclerViewReview)
        assertEquals(5, reviewRv.adapter?.itemCount)

        // Share score intent
        resultActivity.findViewById<Button>(R.id.btnShareScore).performClick()
        val shareChooser = shadowOf(resultActivity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, shareChooser.action)
        val send = IntentCompat.getParcelableExtra(shareChooser, Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SEND, send?.action)
        assertTrue(send?.getStringExtra(Intent.EXTRA_TEXT)?.contains("QuizMaster") == true)
    }
}

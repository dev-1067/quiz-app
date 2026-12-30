package com.internship.quizapp

import android.content.Intent
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.IntentCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.materialswitch.MaterialSwitch
import com.internship.quizapp.data.HighScoreStorage
import com.internship.quizapp.data.remote.QuizApiClient
import com.internship.quizapp.ui.MainActivity
import com.internship.quizapp.ui.QuizActivity
import com.internship.quizapp.ui.ResultActivity
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuizEndToEndRobolectricTest {

    private lateinit var server: MockWebServer

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        QuizApiClient.overrideBaseUrlForTesting(server.url("/").toString())
    }

    @After
    fun tearDown() {
        QuizApiClient.overrideBaseUrlForTesting(null)
        server.shutdown()
    }

    private fun waitUntil(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(40)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun mainActivityTopicCountAndSwitchControlsWork() {
        val main = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        main.findViewById<Chip>(R.id.chipTopicScience).performClick()
        main.findViewById<Chip>(R.id.chipTopicGeneral).performClick()
        main.findViewById<Chip>(R.id.chipTopicAll).performClick()
        main.findViewById<Chip>(R.id.chipTopicAndroid).performClick()
        main.findViewById<Chip>(R.id.chipCount10).performClick()
        main.findViewById<Chip>(R.id.chipCount5).performClick()
        main.findViewById<MaterialSwitch>(R.id.switchLiveApi).isChecked = true

        main.findViewById<Button>(R.id.btnStartQuiz).performClick()

        val started = shadowOf(main).nextStartedActivity
        assertNotNull(started)
        assertEquals(QuizActivity::class.java.name, started.component?.className)
        assertEquals(5, started.getIntExtra(QuizActivity.EXTRA_COUNT, 0))
        assertTrue(started.getBooleanExtra(QuizActivity.EXTRA_USE_LIVE_API, false))
    }

    @Test
    fun liveOpenTdbApiQuestionsLoadAndDecodeHtml() {
        val openTdbJson = """
            {
              "response_code": 0,
              "results": [
                {
                  "category": "Science: Computers",
                  "difficulty": "easy",
                  "question": "What does &quot;CPU&quot; stand for?",
                  "correct_answer": "Central Processing Unit",
                  "incorrect_answers": ["Computer Personal Unit", "Central Process Unit", "Core Processing Unit"]
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(openTdbJson))

        val intent = Intent(ApplicationProvider.getApplicationContext(), QuizActivity::class.java).apply {
            putExtra(QuizActivity.EXTRA_TOPIC, "Science & Tech")
            putExtra(QuizActivity.EXTRA_COUNT, 1)
            putExtra(QuizActivity.EXTRA_USE_LIVE_API, true)
        }
        val quiz = Robolectric.buildActivity(QuizActivity::class.java, intent).setup().get()
        val tvQuestion = quiz.findViewById<TextView>(R.id.tvQuestionText)

        waitUntil { tvQuestion.text.toString().contains("CPU") }
        assertEquals("What does \"CPU\" stand for?", tvQuestion.text.toString())
    }

    @Test
    fun quizFlowAllButtonsTimerTimeoutScoreAndResultReviewWork() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), QuizActivity::class.java).apply {
            putExtra(QuizActivity.EXTRA_TOPIC, "Android & Kotlin")
            putExtra(QuizActivity.EXTRA_COUNT, 5)
            putExtra(QuizActivity.EXTRA_USE_LIVE_API, false)
        }
        val quiz = Robolectric.buildActivity(QuizActivity::class.java, intent).setup().get()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("Question 1 of 5", quiz.findViewById<TextView>(R.id.tvQuestionProgress).text.toString())

        // Question 1: click option 0 (options lock after selection)
        val card0 = quiz.findViewById<MaterialCardView>(R.id.cardOption0)
        card0.performClick()
        assertFalse(card0.isEnabled)
        assertEquals(View.VISIBLE, quiz.findViewById<View>(R.id.tvFeedback).visibility)
        assertEquals(View.VISIBLE, quiz.findViewById<View>(R.id.btnNextQuestion).visibility)
        quiz.findViewById<Button>(R.id.btnNextQuestion).performClick()

        // Question 2: timer timeout
        assertEquals("Question 2 of 5", quiz.findViewById<TextView>(R.id.tvQuestionProgress).text.toString())
        quiz.handleTimeout()
        assertEquals("0s", quiz.findViewById<TextView>(R.id.tvTimer).text.toString())
        quiz.findViewById<Button>(R.id.btnNextQuestion).performClick()

        // Questions 3..5: select options 1, 2, 3 and finish
        val cards = listOf(R.id.cardOption1, R.id.cardOption2, R.id.cardOption3)
        cards.forEachIndexed { idx, cardId ->
            assertEquals("Question ${idx + 3} of 5", quiz.findViewById<TextView>(R.id.tvQuestionProgress).text.toString())
            quiz.findViewById<MaterialCardView>(cardId).performClick()
            quiz.findViewById<Button>(R.id.btnNextQuestion).performClick()
        }

        val resultIntent = shadowOf(quiz).nextStartedActivity
        assertNotNull(resultIntent)
        assertEquals(ResultActivity::class.java.name, resultIntent.component?.className)
        assertEquals(5, resultIntent.getIntExtra(ResultActivity.EXTRA_TOTAL, 0))

        val score = resultIntent.getIntExtra(ResultActivity.EXTRA_SCORE, -1)
        assertTrue(HighScoreStorage(ApplicationProvider.getApplicationContext()).getHighScore() >= score)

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

        // Play Again button finishes ResultActivity
        resultActivity.findViewById<Button>(R.id.btnPlayAgain).performClick()
        assertTrue(resultActivity.isFinishing)

        // Toolbar back button on fresh ResultActivity finishes it
        val result2 = Robolectric.buildActivity(ResultActivity::class.java, resultIntent).setup().get()
        val toolbar = result2.findViewById<MaterialToolbar>(R.id.resultToolbar)
        for (i in 0 until toolbar.childCount) {
            val child = toolbar.getChildAt(i)
            if (child is ImageButton) {
                child.performClick()
                break
            }
        }
        assertTrue(result2.isFinishing)
    }
}

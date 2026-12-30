package com.internship.quizapp

import com.internship.quizapp.data.QuizRepository
import com.internship.quizapp.data.model.QuizQuestion
import com.internship.quizapp.util.QuizEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizEngineTest {

    @Test
    fun `calculateScore accuracy and conditional grading work properly`() {
        assertEquals(40, QuizEngine.calculateScore(4))
        assertEquals(80, QuizEngine.calculateAccuracyPercent(4, 5))
        assertEquals("Outstanding!", QuizEngine.evaluateGrade(80))
        assertEquals("Great Job!", QuizEngine.evaluateGrade(60))
        assertEquals("Good Effort!", QuizEngine.evaluateGrade(40))
        assertEquals("Keep Practicing!", QuizEngine.evaluateGrade(20))
    }

    @Test
    fun `buildReviewItem tracks correct incorrect and timedOut`() {
        val q = QuizQuestion(1, "Tech", "2+2?", listOf("4", "3", "5", "6"), 0)
        val correct = QuizEngine.buildReviewItem(1, q, 0, timedOut = false)
        assertTrue(correct.isCorrect)

        val wrong = QuizEngine.buildReviewItem(2, q, 1, timedOut = false)
        assertFalse(wrong.isCorrect)
        assertEquals("3", wrong.selectedAnswer)
        assertEquals("4", wrong.correctAnswer)

        val timeout = QuizEngine.buildReviewItem(3, q, null, timedOut = true)
        assertFalse(timeout.isCorrect)
        assertTrue(timeout.timedOut)
    }

    @Test
    fun `localQuestions filters cleanly by topic`() {
        val androidQs = QuizRepository.getLocalQuestions("Android & Kotlin", 5)
        assertEquals(5, androidQs.size)
        assertTrue(androidQs.all { it.category == "Android & Kotlin" })
    }
}

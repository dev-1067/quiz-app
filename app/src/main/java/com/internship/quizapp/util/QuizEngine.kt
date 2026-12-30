package com.internship.quizapp.util

import com.internship.quizapp.data.model.AnswerReviewItem
import com.internship.quizapp.data.model.QuizQuestion

object QuizEngine {

    const val POINTS_PER_CORRECT = 10
    const val QUESTION_TIME_MILLIS = 20_000L
    const val TIMER_TICK_MILLIS = 1_000L

    fun calculateScore(correctCount: Int, pointsPerQuestion: Int = POINTS_PER_CORRECT): Int {
        return (correctCount.coerceAtLeast(0)) * pointsPerQuestion
    }

    fun calculateAccuracyPercent(correctCount: Int, totalCount: Int): Int {
        if (totalCount <= 0) return 0
        return ((correctCount.coerceIn(0, totalCount) * 100.0) / totalCount).toInt()
    }

    fun evaluateGrade(accuracyPercent: Int): String {
        return when {
            accuracyPercent >= 80 -> "Outstanding!"
            accuracyPercent >= 60 -> "Great Job!"
            accuracyPercent >= 40 -> "Good Effort!"
            else -> "Keep Practicing!"
        }
    }

    fun buildReviewItem(
        questionNumber: Int,
        question: QuizQuestion,
        selectedIndex: Int?,
        timedOut: Boolean
    ): AnswerReviewItem {
        val correctText = question.options.getOrElse(question.correctIndex) { "" }
        val selectedText = selectedIndex?.let { question.options.getOrNull(it) }
        val isCorrect = !timedOut && selectedIndex != null && selectedIndex == question.correctIndex
        return AnswerReviewItem(
            questionNumber = questionNumber,
            question = question.question,
            selectedAnswer = selectedText,
            correctAnswer = correctText,
            isCorrect = isCorrect,
            timedOut = timedOut
        )
    }

    fun formatShareSummary(score: Int, correctCount: Int, totalCount: Int): String {
        val percent = calculateAccuracyPercent(correctCount, totalCount)
        return "I scored $score pts ($correctCount/$totalCount • $percent%) in QuizMaster!"
    }
}

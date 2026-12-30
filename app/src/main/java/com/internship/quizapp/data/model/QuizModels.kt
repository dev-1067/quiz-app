package com.internship.quizapp.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class OpenTdbResponse(
    @SerializedName("response_code") val responseCode: Int = 0,
    @SerializedName("results") val results: List<OpenTdbQuestionDto> = emptyList()
)

data class OpenTdbQuestionDto(
    @SerializedName("category") val category: String = "",
    @SerializedName("difficulty") val difficulty: String = "",
    @SerializedName("question") val question: String = "",
    @SerializedName("correct_answer") val correctAnswer: String = "",
    @SerializedName("incorrect_answers") val incorrectAnswers: List<String> = emptyList()
)

data class QuizQuestion(
    val id: Int,
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int
) : Serializable

data class AnswerReviewItem(
    val questionNumber: Int,
    val question: String,
    val selectedAnswer: String?,
    val correctAnswer: String,
    val isCorrect: Boolean,
    val timedOut: Boolean
) : Serializable

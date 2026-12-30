package com.internship.quizapp.ui

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.internship.quizapp.R
import com.internship.quizapp.data.HighScoreStorage
import com.internship.quizapp.data.QuizRepository
import com.internship.quizapp.data.model.AnswerReviewItem
import com.internship.quizapp.data.model.QuizQuestion
import com.internship.quizapp.databinding.ActivityQuizBinding
import com.internship.quizapp.util.QuizEngine
import kotlinx.coroutines.launch

class QuizActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TOPIC = "extra_topic"
        const val EXTRA_COUNT = "extra_count"
        const val EXTRA_USE_LIVE_API = "extra_use_live_api"
    }

    private lateinit var binding: ActivityQuizBinding
    private lateinit var optionCards: List<MaterialCardView>
    private lateinit var optionLabels: List<TextView>

    private var questions: List<QuizQuestion> = emptyList()
    private var currentIndex: Int = 0
    private var correctCount: Int = 0
    private var currentScore: Int = 0
    private var questionAnswered: Boolean = false
    private val reviewItems = mutableListOf<AnswerReviewItem>()

    private var countDownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.quizToolbar.setNavigationOnClickListener { finish() }

        optionCards = listOf(
            binding.cardOption0,
            binding.cardOption1,
            binding.cardOption2,
            binding.cardOption3
        )
        optionLabels = listOf(
            binding.tvOption0,
            binding.tvOption1,
            binding.tvOption2,
            binding.tvOption3
        )

        optionCards.forEachIndexed { idx, card ->
            card.setOnClickListener {
                if (!questionAnswered) {
                    handleOptionSelected(idx)
                }
            }
        }

        binding.btnNextQuestion.setOnClickListener {
            advanceToNextOrFinish()
        }

        loadQuestions()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }

    private fun loadQuestions() {
        val topic = intent.getStringExtra(EXTRA_TOPIC) ?: getString(R.string.topic_all)
        val count = intent.getIntExtra(EXTRA_COUNT, 5)
        val useLiveApi = intent.getBooleanExtra(EXTRA_USE_LIVE_API, false)

        if (useLiveApi) {
            binding.loadingLayout.visibility = View.VISIBLE
            binding.quizContentScroll.visibility = View.GONE
            lifecycleScope.launch {
                questions = QuizRepository.getQuestions(topic, count, fetchFromApi = true)
                binding.loadingLayout.visibility = View.GONE
                binding.quizContentScroll.visibility = View.VISIBLE
                bindCurrentQuestion()
            }
        } else {
            questions = QuizRepository.getLocalQuestions(topic, count)
            bindCurrentQuestion()
        }
    }

    private fun bindCurrentQuestion() {
        if (currentIndex >= questions.size) {
            finishQuiz()
            return
        }

        questionAnswered = false
        val q = questions[currentIndex]

        binding.tvQuestionProgress.text = "Question ${currentIndex + 1} of ${questions.size}"
        binding.tvLiveScore.text = "Score: $currentScore"
        binding.tvQuestionCategory.text = q.category
        binding.tvQuestionText.text = q.question

        val prefixes = listOf("A", "B", "C", "D")
        optionCards.forEachIndexed { idx, card ->
            if (idx < q.options.size) {
                card.visibility = View.VISIBLE
                card.isEnabled = true
                resetOptionCardStyle(card, optionLabels[idx])
                optionLabels[idx].text = "${prefixes[idx]}. ${q.options[idx]}"
            } else {
                card.visibility = View.GONE
            }
        }

        binding.tvFeedback.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.GONE
        binding.btnNextQuestion.text = if (currentIndex == questions.lastIndex) {
            getString(R.string.finish_quiz)
        } else {
            getString(R.string.next_question)
        }

        startQuestionTimer()
    }

    private fun startQuestionTimer() {
        countDownTimer?.cancel()
        binding.progressTimer.progress = 100
        binding.tvTimer.text = "${QuizEngine.QUESTION_TIME_MILLIS / 1000}s"
        binding.tvTimer.setTextColor(ContextCompat.getColor(this, R.color.md_theme_onSurface))

        countDownTimer = object : CountDownTimer(
            QuizEngine.QUESTION_TIME_MILLIS,
            QuizEngine.TIMER_TICK_MILLIS
        ) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = ((millisUntilFinished + 999) / 1000).toInt()
                binding.tvTimer.text = "${seconds}s"
                val progress = ((millisUntilFinished * 100) / QuizEngine.QUESTION_TIME_MILLIS).toInt()
                binding.progressTimer.setProgressCompat(progress, true)
                if (seconds <= 5) {
                    binding.tvTimer.setTextColor(ContextCompat.getColor(this@QuizActivity, R.color.timer_warning))
                }
            }

            override fun onFinish() {
                if (!questionAnswered) {
                    handleTimeout()
                }
            }
        }.start()
    }

    private fun handleOptionSelected(selectedIndex: Int) {
        questionAnswered = true
        countDownTimer?.cancel()

        val q = questions[currentIndex]
        val isCorrect = selectedIndex == q.correctIndex

        if (isCorrect) {
            correctCount++
            currentScore = QuizEngine.calculateScore(correctCount)
            binding.tvLiveScore.text = "Score: $currentScore"
            highlightCorrectCard(optionCards[selectedIndex], optionLabels[selectedIndex])
            binding.tvFeedback.setText(R.string.correct_feedback)
            binding.tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.option_correct_stroke))
        } else {
            highlightWrongCard(optionCards[selectedIndex], optionLabels[selectedIndex])
            highlightCorrectCard(optionCards[q.correctIndex], optionLabels[q.correctIndex])
            binding.tvFeedback.setText(R.string.wrong_feedback)
            binding.tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.option_wrong_stroke))
        }

        reviewItems.add(
            QuizEngine.buildReviewItem(
                questionNumber = currentIndex + 1,
                question = q,
                selectedIndex = selectedIndex,
                timedOut = false
            )
        )
        lockOptionsAndShowNext()
    }

    internal fun handleTimeout() {
        questionAnswered = true
        val q = questions[currentIndex]
        highlightCorrectCard(optionCards[q.correctIndex], optionLabels[q.correctIndex])
        binding.tvTimer.text = "0s"
        binding.progressTimer.setProgressCompat(0, true)
        binding.tvFeedback.setText(R.string.time_up_feedback)
        binding.tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.option_wrong_stroke))

        reviewItems.add(
            QuizEngine.buildReviewItem(
                questionNumber = currentIndex + 1,
                question = q,
                selectedIndex = null,
                timedOut = true
            )
        )
        lockOptionsAndShowNext()
    }

    private fun lockOptionsAndShowNext() {
        optionCards.forEach { it.isEnabled = false }
        binding.tvFeedback.visibility = View.VISIBLE
        binding.btnNextQuestion.visibility = View.VISIBLE
    }

    private fun advanceToNextOrFinish() {
        if (currentIndex < questions.lastIndex) {
            currentIndex++
            bindCurrentQuestion()
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        countDownTimer?.cancel()
        HighScoreStorage(this).updateIfHigher(currentScore)
        val intent = Intent(this, ResultActivity::class.java).apply {
            putExtra(ResultActivity.EXTRA_SCORE, currentScore)
            putExtra(ResultActivity.EXTRA_CORRECT, correctCount)
            putExtra(ResultActivity.EXTRA_TOTAL, questions.size)
            putExtra(ResultActivity.EXTRA_REVIEW_LIST, ArrayList(reviewItems))
        }
        startActivity(intent)
        finish()
    }

    private fun resetOptionCardStyle(card: MaterialCardView, label: TextView) {
        val typedValue = android.util.TypedValue()
        theme.resolveAttribute(com.google.android.material.R.attr.colorSurface, typedValue, true)
        card.setCardBackgroundColor(typedValue.data)
        theme.resolveAttribute(com.google.android.material.R.attr.colorOutline, typedValue, true)
        card.strokeColor = typedValue.data
        theme.resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue, true)
        label.setTextColor(typedValue.data)
    }

    private fun highlightCorrectCard(card: MaterialCardView, label: TextView) {
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.option_correct_bg))
        card.strokeColor = ContextCompat.getColor(this, R.color.option_correct_stroke)
        label.setTextColor(ContextCompat.getColor(this, R.color.option_correct_fg))
    }

    private fun highlightWrongCard(card: MaterialCardView, label: TextView) {
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.option_wrong_bg))
        card.strokeColor = ContextCompat.getColor(this, R.color.option_wrong_stroke)
        label.setTextColor(ContextCompat.getColor(this, R.color.option_wrong_fg))
    }
}

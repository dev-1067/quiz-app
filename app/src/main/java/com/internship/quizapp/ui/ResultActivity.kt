package com.internship.quizapp.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.internship.quizapp.R
import com.internship.quizapp.data.model.AnswerReviewItem
import com.internship.quizapp.databinding.ActivityResultBinding
import com.internship.quizapp.ui.adapter.ReviewAdapter
import com.internship.quizapp.util.QuizEngine

class ResultActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SCORE = "extra_score"
        const val EXTRA_CORRECT = "extra_correct"
        const val EXTRA_TOTAL = "extra_total"
        const val EXTRA_REVIEW_LIST = "extra_review_list"
    }

    private lateinit var binding: ActivityResultBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.resultToolbar.setNavigationOnClickListener { finish() }

        val score = intent.getIntExtra(EXTRA_SCORE, 0)
        val correct = intent.getIntExtra(EXTRA_CORRECT, 0)
        val total = intent.getIntExtra(EXTRA_TOTAL, 0)

        @Suppress("UNCHECKED_CAST", "DEPRECATION")
        val reviewList = (intent.getSerializableExtra(EXTRA_REVIEW_LIST) as? ArrayList<AnswerReviewItem>)
            ?: arrayListOf()

        val accuracy = QuizEngine.calculateAccuracyPercent(correct, total)
        binding.tvGradeTitle.text = QuizEngine.evaluateGrade(accuracy)
        binding.tvFinalScore.text = "$score pts"
        binding.tvAccuracySummary.text = "$correct of $total correct • $accuracy% accuracy"

        binding.recyclerViewReview.apply {
            layoutManager = LinearLayoutManager(this@ResultActivity)
            adapter = ReviewAdapter(reviewList)
        }

        binding.btnPlayAgain.setOnClickListener {
            finish()
        }

        binding.btnShareScore.setOnClickListener {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                putExtra(Intent.EXTRA_TEXT, QuizEngine.formatShareSummary(score, correct, total))
            }
            startActivity(Intent.createChooser(sendIntent, getString(R.string.share_score_via)))
        }
    }
}

package com.internship.quizapp.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.internship.quizapp.R
import com.internship.quizapp.data.HighScoreStorage
import com.internship.quizapp.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var highScoreStorage: HighScoreStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        highScoreStorage = HighScoreStorage(this)
        updateHighScoreLabel()

        binding.btnStartQuiz.setOnClickListener {
            val topic = when (binding.chipGroupTopic.checkedChipId) {
                R.id.chipTopicAndroid -> getString(R.string.topic_android)
                R.id.chipTopicScience -> getString(R.string.topic_science)
                R.id.chipTopicGeneral -> getString(R.string.topic_general)
                else -> getString(R.string.topic_all)
            }
            val count = if (binding.chipGroupCount.checkedChipId == R.id.chipCount10) 10 else 5
            val useLiveApi = binding.switchLiveApi.isChecked

            val intent = Intent(this, QuizActivity::class.java).apply {
                putExtra(QuizActivity.EXTRA_TOPIC, topic)
                putExtra(QuizActivity.EXTRA_COUNT, count)
                putExtra(QuizActivity.EXTRA_USE_LIVE_API, useLiveApi)
            }
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        updateHighScoreLabel()
    }

    private fun updateHighScoreLabel() {
        val best = highScoreStorage.getHighScore()
        binding.tvHighScore.text = "$best pts"
    }
}

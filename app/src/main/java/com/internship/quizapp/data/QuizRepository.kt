package com.internship.quizapp.data

import android.content.Context
import androidx.core.text.HtmlCompat
import com.internship.quizapp.data.model.OpenTdbQuestionDto
import com.internship.quizapp.data.model.QuizQuestion
import com.internship.quizapp.data.remote.QuizApiClient

class HighScoreStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getHighScore(): Int = prefs.getInt(KEY_HIGH_SCORE, 0)

    fun updateIfHigher(score: Int): Boolean {
        val current = getHighScore()
        if (score > current) {
            prefs.edit().putInt(KEY_HIGH_SCORE, score).apply()
            return true
        }
        return false
    }

    companion object {
        private const val PREFS_NAME = "quiz_high_score_prefs"
        private const val KEY_HIGH_SCORE = "best_score"
    }
}

object QuizRepository {

    val localQuestions: List<QuizQuestion> = listOf(
        QuizQuestion(1, "Android & Kotlin", "Which class holds references to item views inside a RecyclerView?", listOf("ViewHolder", "BroadcastReceiver", "ContentProvider", "IntentFilter"), 0),
        QuizQuestion(2, "Android & Kotlin", "Which Android library converts REST API JSON responses into Kotlin objects cleanly with interfaces?", listOf("Retrofit", "Room", "WorkManager", "ExoPlayer"), 0),
        QuizQuestion(3, "Android & Kotlin", "Which Android class executes periodic ticks and finishes after a set duration?", listOf("CountDownTimer", "RecyclerView", "LayoutInflater", "DiffUtil"), 0),
        QuizQuestion(4, "Android & Kotlin", "Which layout wraps a RecyclerView to enable pull-to-refresh gestures?", listOf("SwipeRefreshLayout", "ConstraintLayout", "CoordinatorLayout", "FrameLayout"), 0),
        QuizQuestion(5, "Android & Kotlin", "Which library loads remote images asynchronously with caching and placeholders?", listOf("Glide", "Gson", "KSP", "DataStore"), 0),
        QuizQuestion(6, "Science & Tech", "What does HTTP status code 200 represent?", listOf("OK (Success)", "Not Found", "Unauthorized", "Internal Server Error"), 0),
        QuizQuestion(7, "Science & Tech", "Which data format uses key-value pairs and arrays for REST APIs?", listOf("JSON", "BMP", "WAV", "APK"), 0),
        QuizQuestion(8, "Science & Tech", "What is the chemical symbol for Gold?", listOf("Au", "Ag", "Gd", "Go"), 0),
        QuizQuestion(9, "Science & Tech", "Which planet in our solar system has the most prominent ring system?", listOf("Saturn", "Mars", "Venus", "Mercury"), 0),
        QuizQuestion(10, "Science & Tech", "Which protocol secures HTTP communication using encryption?", listOf("HTTPS (TLS)", "FTP", "SMTP", "ICMP"), 0),
        QuizQuestion(11, "General Knowledge", "Which country is home to the ancient city of Petra?", listOf("Jordan", "Egypt", "Greece", "Peru"), 0),
        QuizQuestion(12, "General Knowledge", "What is the capital city of Japan?", listOf("Tokyo", "Kyoto", "Osaka", "Sapporo"), 0),
        QuizQuestion(13, "General Knowledge", "How many continents are there on Earth?", listOf("7", "5", "6", "8"), 0),
        QuizQuestion(14, "General Knowledge", "Which ocean is the largest on Earth?", listOf("Pacific Ocean", "Atlantic Ocean", "Indian Ocean", "Arctic Ocean"), 0),
        QuizQuestion(15, "General Knowledge", "Who painted the Mona Lisa?", listOf("Leonardo da Vinci", "Michelangelo", "Pablo Picasso", "Vincent van Gogh"), 0)
    )

    suspend fun getQuestions(topic: String, count: Int, fetchFromApi: Boolean): List<QuizQuestion> {
        if (fetchFromApi) {
            try {
                val categoryId = when (topic) {
                    "Science & Tech" -> 18
                    "General Knowledge" -> 9
                    else -> null
                }
                val response = QuizApiClient.service.getTriviaQuestions(amount = count, categoryId = categoryId)
                if (response.responseCode == 0 && response.results.isNotEmpty()) {
                    return response.results.mapIndexed { idx, dto -> mapOpenTdbQuestion(idx + 1, dto) }
                }
            } catch (_: Exception) {
                // Fall back to curated offline bank seamlessly
            }
        }
        return getLocalQuestions(topic, count)
    }

    fun getLocalQuestions(topic: String, count: Int, shuffleOptions: Boolean = true): List<QuizQuestion> {
        val pool = if (topic == "All Topics") {
            localQuestions
        } else {
            localQuestions.filter { it.category.equals(topic, ignoreCase = true) }
        }
        val selected = pool.shuffled().take(count)
        return if (shuffleOptions) {
            selected.map { q ->
                val indexed = q.options.mapIndexed { i, opt -> opt to (i == q.correctIndex) }.shuffled()
                q.copy(
                    options = indexed.map { it.first },
                    correctIndex = indexed.indexOfFirst { it.second }
                )
            }
        } else {
            selected
        }
    }

    fun mapOpenTdbQuestion(id: Int, dto: OpenTdbQuestionDto): QuizQuestion {
        val decodedQuestion = decodeHtml(dto.question)
        val decodedCorrect = decodeHtml(dto.correctAnswer)
        val decodedIncorrect = dto.incorrectAnswers.map { decodeHtml(it) }
        val allOptions = (decodedIncorrect + decodedCorrect).shuffled()
        return QuizQuestion(
            id = id,
            category = decodeHtml(dto.category),
            question = decodedQuestion,
            options = allOptions,
            correctIndex = allOptions.indexOf(decodedCorrect)
        )
    }

    fun decodeHtml(input: String): String {
        return HtmlCompat.fromHtml(input, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
    }
}

package com.internship.quizapp.ui.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.internship.quizapp.R
import com.internship.quizapp.data.model.AnswerReviewItem
import com.internship.quizapp.databinding.ItemReviewBinding

class ReviewAdapter(private val items: List<AnswerReviewItem>) :
    RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder>() {

    inner class ReviewViewHolder(private val binding: ItemReviewBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AnswerReviewItem) {
            val context = binding.root.context
            binding.tvReviewIndex.text = "Question ${item.questionNumber}"
            binding.tvReviewQuestion.text = item.question

            val (statusRes, bgRes, fgRes) = when {
                item.isCorrect -> Triple(
                    R.string.status_correct,
                    R.color.option_correct_bg,
                    R.color.option_correct_fg
                )
                item.timedOut -> Triple(
                    R.string.status_timeout,
                    R.color.option_wrong_bg,
                    R.color.option_wrong_fg
                )
                else -> Triple(
                    R.string.status_incorrect,
                    R.color.option_wrong_bg,
                    R.color.option_wrong_fg
                )
            }

            binding.tvReviewStatus.setText(statusRes)
            binding.tvReviewStatus.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, bgRes))
            binding.tvReviewStatus.setTextColor(ContextCompat.getColor(context, fgRes))

            binding.tvReviewYourAnswer.text = when {
                item.timedOut -> "Your answer: None (Timed Out)"
                item.selectedAnswer != null -> "Your answer: ${item.selectedAnswer}"
                else -> "Your answer: None"
            }

            if (item.isCorrect) {
                binding.tvReviewCorrectAnswer.visibility = View.GONE
            } else {
                binding.tvReviewCorrectAnswer.visibility = View.VISIBLE
                binding.tvReviewCorrectAnswer.text = "Correct answer: ${item.correctAnswer}"
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val binding = ItemReviewBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ReviewViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}

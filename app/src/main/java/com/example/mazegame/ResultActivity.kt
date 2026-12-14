package com.example.mazegame

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.mazegame.data.AppDatabase
import com.example.mazegame.data.Record
import com.example.mazegame.data.RecordRepository
import com.example.mazegame.databinding.ActivityResultBinding
import com.example.mazegame.viewmodel.Difficulty
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Экран результата после прохождения лабиринта.
 * Показывает время и количество столкновений, позволяет сохранить рекорд.
 */
class ResultActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResultBinding

    private var timeMs = 0L
    private var hits = 0
    private var difficultyKey = "easy"
    private var saved = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Получаем данные из Intent
        timeMs = intent.getLongExtra(GameActivity.RESULT_TIME, 0L)
        hits = intent.getIntExtra(GameActivity.RESULT_HITS, 0)
        difficultyKey = intent.getStringExtra(GameActivity.RESULT_DIFFICULTY) ?: "easy"

        // Отображаем результаты
        binding.tvResultTime.text = "Время: ${formatTime(timeMs)}"
        binding.tvResultHits.text = "Касания: $hits"

        // Репозиторий для сохранения в БД
        val repo = RecordRepository(AppDatabase.getDatabase(this).recordDao())

        // Кнопка "Сохранить результат"
        binding.btnSave.setOnClickListener {
            if (saved) return@setOnClickListener
            CoroutineScope(Dispatchers.IO).launch {
                repo.save(
                    Record(
                        timeMillis = timeMs,
                        difficulty = difficultyKey,
                        wallHits = hits
                    )
                )
            }
            saved = true
            binding.btnSave.isEnabled = false
            binding.btnSave.text = getString(R.string.saved)
        }

        // Кнопка "Играть снова"
        binding.btnPlayAgain.setOnClickListener {
            val intent = Intent(this, GameActivity::class.java).apply {
                putExtra(GameActivity.EXTRA_DIFFICULTY,
                    Difficulty.values().firstOrNull { it.key == difficultyKey }?.name ?: "EASY")
                putExtra(GameActivity.EXTRA_CONTROL, "TOUCH")
            }
            startActivity(intent)
            finish()
        }

        // Кнопка "В меню"
        binding.btnToMenu.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
    }

    /**
     * Форматирование времени: мм:сс.д
     */
    private fun formatTime(ms: Long): String {
        val totalSec = ms / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        val tenths = (ms % 1000) / 100
        return String.format(Locale.getDefault(), "%02d:%02d.%d", min, sec, tenths)
    }
}
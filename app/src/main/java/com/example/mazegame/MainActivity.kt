package com.example.mazegame

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.mazegame.databinding.ActivityMainBinding
import com.example.mazegame.viewmodel.ControlType
import com.example.mazegame.viewmodel.Difficulty

/**
 * Главный экран приложения — меню.
 * Пользователь выбирает сложность и способ управления, затем запускает игру.
 */
class MainActivity : AppCompatActivity() {

    // ViewBinding — автоматическая привязка к элементам разметки
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Инициализация ViewBinding
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Кнопка "Начать игру"
        binding.btnStart.setOnClickListener {
            val intent = Intent(this, GameActivity::class.java)

            // Передаём выбранную сложность
            val difficulty = getSelectedDifficulty()
            intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty.name)

            // Передаём выбранный способ управления
            val controlType = getSelectedControlType()
            intent.putExtra(GameActivity.EXTRA_CONTROL, controlType.name)

            startActivity(intent)
        }

        // Кнопка "Рекорды"
        binding.btnRecords.setOnClickListener {
            val intent = Intent(this, RecordsActivity::class.java)
            startActivity(intent)
        }
    }

    /**
     * Определяет выбранный уровень сложности.
     */
    private fun getSelectedDifficulty(): Difficulty {
        return when (binding.rgDifficulty.checkedRadioButtonId) {
            binding.rbMedium.id -> Difficulty.MEDIUM
            binding.rbHard.id -> Difficulty.HARD
            else -> Difficulty.EASY
        }
    }

    /**
     * Определяет выбранный способ управления.
     */
    private fun getSelectedControlType(): ControlType {
        return when (binding.rgControl.checkedRadioButtonId) {
            binding.rbTilt.id -> ControlType.TILT
            else -> ControlType.TOUCH
        }
    }
}
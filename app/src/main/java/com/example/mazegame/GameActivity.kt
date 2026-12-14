package com.example.mazegame

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import com.example.mazegame.databinding.ActivityGameBinding
import com.example.mazegame.viewmodel.ControlType
import com.example.mazegame.viewmodel.Difficulty
import com.example.mazegame.viewmodel.GameViewModel
import java.util.Locale

/**
 * Игровой экран.
 * Отображает лабиринт, шарик, таймер и счётчик столкновений.
 * Поддерживает два режима управления: касание и наклон (акселерометр).
 */
class GameActivity : AppCompatActivity(), SensorEventListener {

    companion object {
        const val EXTRA_DIFFICULTY = "difficulty"
        const val EXTRA_CONTROL = "control"
        const val RESULT_TIME = "time"
        const val RESULT_HITS = "hits"
        const val RESULT_DIFFICULTY = "diff"
    }

    private lateinit var binding: ActivityGameBinding
    private val viewModel: GameViewModel by viewModels()

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null

    // Скорость движения шарика при наклоне
    private var velocityRow = 0.0
    private var velocityCol = 0.0
    private var lastTimestamp = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Не давать экрану гаснуть во время игры
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Инициализация репозитория для БД
        viewModel.initRepository(this)

        // Если это первый запуск (не после поворота экрана) — стартуем игру
        if (savedInstanceState == null) {
            val diff = intent.getStringExtra(EXTRA_DIFFICULTY)?.let { Difficulty.valueOf(it) }
                ?: Difficulty.EASY
            val ctrl = intent.getStringExtra(EXTRA_CONTROL)?.let { ControlType.valueOf(it) }
                ?: ControlType.TOUCH

            viewModel.setDifficulty(diff)
            viewModel.setControlType(ctrl)
            viewModel.startGame()
        }

        setupObservers()
        setupButtons()

        // Инициализация акселерометра
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    /**
     * Подписка на изменения данных в ViewModel.
     */
    private fun setupObservers() {
        // Лабиринт
        viewModel.maze.observe(this) { maze ->
            binding.mazeView.setMaze(maze)
        }

        // Позиция шарика
        viewModel.ballRow.observe(this, Observer { row ->
            binding.mazeView.setBallPosition(row, viewModel.ballCol.value ?: 0.0)
        })

        // Счётчик столкновений
        viewModel.wallHits.observe(this) { hits ->
            binding.tvHits.text = "Касания: $hits"
        }

        // Таймер
        viewModel.elapsedMs.observe(this) { ms ->
            binding.tvTimer.text = formatTime(ms)
        }

        // Завершение игры
        viewModel.isFinished.observe(this) { finished ->
            if (finished) {
                onGameFinished()
            }
        }
    }

    /**
     * Настройка кнопок и коллбэков MazeView.
     */
    private fun setupButtons() {
        // Столкновение со стеной — вибрация и возврат на старт
        binding.mazeView.onWallCollision = {
            vibrate()
            viewModel.registerWallHit()
            binding.mazeView.resetBall()
        }

        // Достигли финиша
        binding.mazeView.onReachFinish = {
            viewModel.maze.value?.let { maze ->
                viewModel.tryMoveBall(maze.finishRow.toDouble(), maze.finishCol.toDouble())
            }
        }

        // Пауза
        binding.btnPause.setOnClickListener {
            viewModel.pause()
            binding.btnPause.text = if (viewModel.isPaused.value == true) "Продолжить" else "Пауза"
        }

        // Выход
        binding.btnExit.setOnClickListener {
            confirmExit()
        }
    }

    override fun onResume() {
        super.onResume()
        // Регистрируем акселерометр только если выбран режим наклона
        if (viewModel.controlType.value == ControlType.TILT) {
            accelerometer?.let {
                sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    /**
     * Обработка данных акселерометра.
     */
    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (viewModel.controlType.value != ControlType.TILT) return
        if (viewModel.isPaused.value == true || viewModel.isFinished.value == true) return

        val now = event.timestamp
        val dt = if (lastTimestamp == 0L) 0.016f else (now - lastTimestamp) / 1_000_000_000f
        lastTimestamp = now

        // values[0] — наклон влево/вправо, values[1] — вперёд/назад
        val ax = event.values[0]
        val ay = event.values[1]

        val sensitivity = 0.0015
        velocityCol += ax * sensitivity * dt * 60
        velocityRow += ay * sensitivity * dt * 60

        // Затухание скорости
        velocityCol *= 0.92
        velocityRow *= 0.92

        val newRow = (viewModel.ballRow.value ?: 0.0) + velocityRow
        val newCol = (viewModel.ballCol.value ?: 0.0) + velocityCol

        viewModel.tryMoveBall(newRow, newCol)

        // Если ViewModel сбросил позицию (столкновение) — гасим скорость
        val m = viewModel.maze.value ?: return
        val curR = viewModel.ballRow.value ?: 0.0
        val curC = viewModel.ballCol.value ?: 0.0
        if (curR == m.startRow.toDouble() && curC == m.startCol.toDouble() &&
            (newRow != m.startRow.toDouble() || newCol != m.startCol.toDouble())) {
            velocityRow = 0.0
            velocityCol = 0.0
            vibrate()
            binding.mazeView.resetBall()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    /**
     * Переход на экран результата.
     */
    private fun onGameFinished() {
        val intent = Intent(this, ResultActivity::class.java).apply {
            putExtra(RESULT_TIME, viewModel.elapsedMs.value ?: 0L)
            putExtra(RESULT_HITS, viewModel.wallHits.value ?: 0)
            putExtra(RESULT_DIFFICULTY, viewModel.difficulty.value?.key ?: "easy")
        }
        startActivity(intent)
        finish()
    }

    /**
     * Диалог подтверждения выхода.
     */
    private fun confirmExit() {
        AlertDialog.Builder(this)
            .setTitle("Выход")
            .setMessage("Вернуться в меню? Прогресс будет потерян.")
            .setPositiveButton("Да") { _, _ -> finish() }
            .setNegativeButton("Нет", null)
            .show()
    }

    /**
     * Вибрация при столкновении.
     */
    private fun vibrate() {
        val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(80)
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

    /**
     * Сохранение состояния при повороте экрана.
     * ViewModel уже сохраняет данные, но сохраним параметры запуска для надёжности.
     */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(EXTRA_DIFFICULTY, viewModel.difficulty.value?.name ?: Difficulty.EASY.name)
        outState.putString(EXTRA_CONTROL, viewModel.controlType.value?.name ?: ControlType.TOUCH.name)
    }
}
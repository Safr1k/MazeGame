package com.example.mazegame.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mazegame.data.AppDatabase
import com.example.mazegame.data.Record
import com.example.mazegame.data.RecordRepository
import com.example.mazegame.game.Maze
import com.example.mazegame.game.MazeGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Уровни сложности.
 * cols/rows — размер лабиринта в ячейках.
 * key — строка для записи в БД.
 */
enum class Difficulty(val cols: Int, val rows: Int, val key: String) {
    EASY(8, 8, "easy"),
    MEDIUM(12, 12, "medium"),
    HARD(18, 18, "hard")
}

/**
 * Способы управления.
 */
enum class ControlType {
    TOUCH,   // перетаскивание пальцем
    TILT     // наклон устройства (акселерометр)
}

class GameViewModel : ViewModel() {

    // Репозиторий для работы с БД (инициализируется один раз)
    private lateinit var repository: RecordRepository

    // --- Настройки игры ---
    private val _difficulty = MutableLiveData(Difficulty.EASY)
    val difficulty: LiveData<Difficulty> = _difficulty

    private val _controlType = MutableLiveData(ControlType.TOUCH)
    val controlType: LiveData<ControlType> = _controlType

    // --- Состояние игры ---
    private val _maze = MutableLiveData<Maze?>(null)
    val maze: LiveData<Maze?> = _maze

    // Позиция шарика (в координатах ячеек, дробные для плавности)
    private val _ballRow = MutableLiveData(0.0)
    val ballRow: LiveData<Double> = _ballRow

    private val _ballCol = MutableLiveData(0.0)
    val ballCol: LiveData<Double> = _ballCol

    // Таймер (миллисекунды)
    private val _elapsedMs = MutableLiveData(0L)
    val elapsedMs: LiveData<Long> = _elapsedMs

    // Количество столкновений со стенами
    private val _wallHits = MutableLiveData(0)
    val wallHits: LiveData<Int> = _wallHits

    // Флаги состояния
    private val _isFinished = MutableLiveData(false)
    val isFinished: LiveData<Boolean> = _isFinished

    private val _isPaused = MutableLiveData(false)
    val isPaused: LiveData<Boolean> = _isPaused

    // Переменные для таймера
    private var startTime = 0L
    private var pausedElapsed = 0L
    private var timerJob: Job? = null

    /**
     * Инициализация репозитория (вызывается один раз из Activity).
     */
    fun initRepository(context: android.content.Context) {
        if (!::repository.isInitialized) {
            repository = RecordRepository(AppDatabase.getDatabase(context).recordDao())
        }
    }

    // --- Сеттеры настроек ---
    fun setDifficulty(d: Difficulty) {
        _difficulty.value = d
    }

    fun setControlType(c: ControlType) {
        _controlType.value = c
    }

    /**
     * Старт новой игры.
     */
    fun startGame() {
        val d = _difficulty.value ?: Difficulty.EASY

        // Генерируем лабиринт
        val maze = MazeGenerator.generate(d.cols, d.rows)
        _maze.value = maze

        // Сбрасываем состояние
        _ballRow.value = 0.0
        _ballCol.value = 0.0
        _wallHits.value = 0
        _elapsedMs.value = 0L
        _isFinished.value = false
        _isPaused.value = false
        pausedElapsed = 0L

        // Запускаем таймер
        startTimer()
    }

    /**
     * Запуск таймера (обновление каждые 50 мс).
     */
    private fun startTimer() {
        timerJob?.cancel()
        startTime = System.currentTimeMillis() - pausedElapsed

        timerJob = viewModelScope.launch {
            while (true) {
                if (_isPaused.value != true && _isFinished.value != true) {
                    _elapsedMs.value = System.currentTimeMillis() - startTime
                }
                delay(50)
            }
        }
    }

    /**
     * Пауза / продолжение.
     */
    fun pause() {
        if (_isPaused.value == true) {
            // Продолжаем
            _isPaused.value = false
            startTime = System.currentTimeMillis() - (_elapsedMs.value ?: 0L)
        } else {
            // Ставим на паузу
            pausedElapsed = _elapsedMs.value ?: 0L
            _isPaused.value = true
        }
    }
    /**
     * Увеличить счётчик столкновений со стенами.
     */
    fun registerWallHit() {
        _wallHits.value = (_wallHits.value ?: 0) + 1
    }
    /**
     * Попытка переместить шарик.
     * @param newRow новая строка (дробная для плавности)
     * @param newCol новый столбец
     *
     * Если шарик упирается в стену — возвращается на старт и увеличивается счётчик столкновений.
     */
    fun tryMoveBall(newRow: Double, newCol: Double) {
        val m = _maze.value ?: return
        if (_isFinished.value == true || _isPaused.value == true) return

        // Текущая ячейка (округляем до целой)
        val curR = (_ballRow.value ?: 0.0).toInt().coerceIn(0, m.rows - 1)
        val curC = (_ballCol.value ?: 0.0).toInt().coerceIn(0, m.cols - 1)

        // Целевая ячейка
        val targetR = newRow.toInt().coerceIn(0, m.rows - 1)
        val targetC = newCol.toInt().coerceIn(0, m.cols - 1)

        // Если пытаемся перейти в другую ячейку — проверяем стену
        if (curR != targetR || curC != targetC) {
            if (m.hasWallBetween(curR, curC, targetR, targetC)) {
                // Столкновение! Возврат на старт.
                _wallHits.value = (_wallHits.value ?: 0) + 1
                _ballRow.value = m.startRow.toDouble()
                _ballCol.value = m.startCol.toDouble()
                return
            }
        }

        // Обновляем позицию
        _ballRow.value = newRow.coerceIn(0.0, (m.rows - 1).toDouble())
        _ballCol.value = newCol.coerceIn(0.0, (m.cols - 1).toDouble())

        // Проверяем финиш
        if (_ballRow.value!!.toInt() == m.finishRow &&
            _ballCol.value!!.toInt() == m.finishCol) {
            finishGame()
        }
    }

    /**
     * Завершение игры.
     */
    private fun finishGame() {
        _isFinished.value = true
        timerJob?.cancel()
    }

    /**
     * Сохранение рекорда в БД.
     */
    fun saveRecord() {
        val d = _difficulty.value ?: return
        viewModelScope.launch {
            repository.save(
                Record(
                    timeMillis = _elapsedMs.value ?: 0L,
                    difficulty = d.key,
                    wallHits = _wallHits.value ?: 0
                )
            )
        }
    }

    /**
     * Получение репозитория (для использования в Activity).
     */
    fun getRepository(): RecordRepository = repository

    /**
     * Очистка ресурсов при уничтожении ViewModel.
     */
    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
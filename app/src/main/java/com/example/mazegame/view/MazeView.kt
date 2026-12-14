package com.example.mazegame.view

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.example.mazegame.game.Maze
import kotlin.math.min

/**
 * Кастомный View для отрисовки лабиринта на Canvas.
 * Рисует стены, старт, финиш и шарик с градиентом.
 * Обрабатывает касания для режима управления TOUCH.
 */
class MazeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Ссылка на лабиринт
    private var maze: Maze? = null

    // Позиция шарика (в координатах ячеек)
    private var ballRow: Double = 0.0
    private var ballCol: Double = 0.0

    // Размеры ячейки и смещение (вычисляются в onSizeChanged)
    private var cellSize = 0f
    private var offsetX = 0f
    private var offsetY = 0f

    // Кисти для рисования
    private val wallPaint = Paint().apply {
        color = Color.parseColor("#2C3E50")  // Тёмно-синий
        style = Paint.Style.STROKE
        strokeWidth = 6f
        isAntiAlias = true
        pathEffect = CornerPathEffect(4f)  // Скруглённые углы стен
    }

    private val bgPaint = Paint().apply {
        color = Color.parseColor("#ECF0F1")  // Светло-серый фон
    }

    private val startPaint = Paint().apply {
        color = Color.parseColor("#2ECC71")  // Зелёный
        style = Paint.Style.FILL
    }

    private val finishPaint = Paint().apply {
        color = Color.parseColor("#E74C3C")  // Красный
        style = Paint.Style.FILL
    }

    private val ballPaint = Paint().apply {
        isAntiAlias = true
    }

    private val shadowPaint = Paint().apply {
        color = Color.parseColor("#44000000")  // Полупрозрачный чёрный
        style = Paint.Style.FILL
        maskFilter = BlurMaskFilter(8f, BlurMaskFilter.Blur.NORMAL)
    }

    // Коллбэки для Activity
    var onWallCollision: (() -> Unit)? = null
    var onReachFinish: (() -> Unit)? = null

    /**
     * Устанавливает лабиринт для отрисовки.
     */
    fun setMaze(m: Maze?) {
        maze = m
        ballRow = m?.startRow?.toDouble() ?: 0.0
        ballCol = m?.startCol?.toDouble() ?: 0.0
        requestLayout()  // Пересчитать размеры
        invalidate()     // Перерисовать
    }

    /**
     * Устанавливает позицию шарика (вызывается из ViewModel).
     */
    fun setBallPosition(row: Double, col: Double) {
        ballRow = row
        ballCol = col
        invalidate()
    }

    /**
     * Возвращает шарик на стартовую позицию.
     */
    fun resetBall() {
        val m = maze ?: return
        ballRow = m.startRow.toDouble()
        ballCol = m.startCol.toDouble()
        invalidate()
    }

    /**
     * Вычисление размеров View (квадратный лабиринт).
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val m = maze
        if (m == null) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }

        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)

        // Лабиринт должен быть квадратным, вписанным в доступное пространство
        val side = min(w, h)
        setMeasuredDimension(side, side)
    }

    /**
     * Пересчёт размеров ячеек при изменении размера View.
     */
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val m = maze ?: return

        // Размер ячейки = сторона / количество ячеек
        cellSize = min(w, h).toFloat() / maxOf(m.cols, m.rows)

        // Центрируем лабиринт
        offsetX = (w - cellSize * m.cols) / 2f
        offsetY = (h - cellSize * m.rows) / 2f
    }

    /**
     * Основная отрисовка.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val m = maze ?: return

        // 1. Фон всего View
        canvas.drawColor(Color.parseColor("#F4F6F7"))

        // 2. Подложка под лабиринт (скруглённый прямоугольник)
        val bgRect = RectF(
            offsetX, offsetY,
            offsetX + cellSize * m.cols,
            offsetY + cellSize * m.rows
        )
        canvas.drawRoundRect(bgRect, 12f, 12f, bgPaint)

        // 3. Стартовая точка
        drawCircleInCell(canvas, m.startRow, m.startCol, startPaint, 0.35f)

        // 4. Финишная точка (мишень)
        drawFinish(canvas, m.finishRow, m.finishCol)

        // 5. Стены
        for (r in 0 until m.rows) {
            for (c in 0 until m.cols) {
                val cell = m.grid[r][c]
                val left = offsetX + c * cellSize
                val top = offsetY + r * cellSize
                val right = left + cellSize
                val bottom = top + cellSize

                if (cell.topWall) canvas.drawLine(left, top, right, top, wallPaint)
                if (cell.bottomWall) canvas.drawLine(left, bottom, right, bottom, wallPaint)
                if (cell.leftWall) canvas.drawLine(left, top, left, bottom, wallPaint)
                if (cell.rightWall) canvas.drawLine(right, top, right, bottom, wallPaint)
            }
        }

        // 6. Шарик (с тенью и градиентом)
        drawBall(canvas)
    }

    /**
     * Рисует круг в центре ячейки.
     */
    private fun drawCircleInCell(
        canvas: Canvas, row: Int, col: Int, paint: Paint, radiusFactor: Float
    ) {
        val cx = offsetX + col * cellSize + cellSize / 2f
        val cy = offsetY + row * cellSize + cellSize / 2f
        canvas.drawCircle(cx, cy, cellSize * radiusFactor, paint)
    }

    /**
     * Рисует финишную точку в виде мишени (красный круг с белым центром).
     */
    private fun drawFinish(canvas: Canvas, row: Int, col: Int) {
        val cx = offsetX + col * cellSize + cellSize / 2f
        val cy = offsetY + row * cellSize + cellSize / 2f
        val r = cellSize * 0.38f

        // Внешний красный круг
        canvas.drawCircle(cx, cy, r, finishPaint)

        // Белый центр
        val innerPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, r * 0.55f, innerPaint)

        // Маленький красный центр
        canvas.drawCircle(cx, cy, r * 0.25f, finishPaint)
    }

    /**
     * Рисует шарик с тенью и градиентом.
     */
    private fun drawBall(canvas: Canvas) {
        // Координаты центра шарика (в пикселях)
        val cx = offsetX + (ballCol.toFloat() + 0.5f) * cellSize
        val cy = offsetY + (ballRow.toFloat() + 0.5f) * cellSize
        val radius = cellSize * 0.32f

        // 1. Тень (смещена вниз-вправо)
        canvas.drawCircle(cx + 3f, cy + 5f, radius, shadowPaint)

        // 2. Градиентный шарик (от светлого к тёмному)
        val gradient = RadialGradient(
            cx - radius * 0.3f, cy - radius * 0.3f, radius * 1.3f,
            intArrayOf(
                Color.parseColor("#5DADE2"),  // Светло-синий (блик)
                Color.parseColor("#2874A6"),  // Средний синий
                Color.parseColor("#1B4F72")   // Тёмно-синий (тень)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        ballPaint.shader = gradient
        canvas.drawCircle(cx, cy, radius, ballPaint)

        // 3. Блик (белая точка сверху-слева)
        val highlight = Paint().apply {
            color = Color.parseColor("#AAFFFFFF")  // Полупрозрачный белый
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx - radius * 0.35f, cy - radius * 0.35f, radius * 0.2f, highlight)
    }

    /**
     * Обработка касаний (режим TOUCH).
     * Пользователь может перетаскивать шарик по ячейкам.
     */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val m = maze ?: return false

        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                // Определяем, в какую ячейку попал палец
                val targetCol = ((event.x - offsetX) / cellSize).toInt()
                    .coerceIn(0, m.cols - 1)
                val targetRow = ((event.y - offsetY) / cellSize).toInt()
                    .coerceIn(0, m.rows - 1)

                // Текущая ячейка шарика
                val curCol = ballCol.toInt()
                val curRow = ballRow.toInt()

                // Разрешаем движение только на 1 клетку за раз
                val dr = (targetRow - curRow).coerceIn(-1, 1)
                val dc = (targetCol - curCol).coerceIn(-1, 1)

                if (dr != 0 || dc != 0) {
                    val nextRow = curRow + dr
                    val nextCol = curCol + dc

                    // Проверяем, есть ли стена
                    if (m.hasWallBetween(curRow, curCol, nextRow, nextCol)) {
                        // Столкновение — вызываем коллбэк
                        onWallCollision?.invoke()
                        return true
                    }

                    // Перемещаем шарик
                    ballRow = nextRow.toDouble()
                    ballCol = nextCol.toDouble()
                    invalidate()

                    // Проверяем финиш
                    if (nextRow == m.finishRow && nextCol == m.finishCol) {
                        onReachFinish?.invoke()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
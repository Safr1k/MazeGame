package com.example.mazegame

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mazegame.data.AppDatabase
import com.example.mazegame.data.Record
import com.example.mazegame.data.RecordRepository
import com.example.mazegame.databinding.ActivityRecordsBinding
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Экран таблицы рекордов.
 * Показывает топ-10 лучших времён для каждой сложности.
 */
class RecordsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRecordsBinding
    private lateinit var repo: RecordRepository
    private val adapter = RecordsAdapter()
    private var currentDifficulty = "easy"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecordsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Инициализация репозитория
        repo = RecordRepository(AppDatabase.getDatabase(this).recordDao())

        // Настройка RecyclerView
        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = adapter

        // Вкладки по сложности
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_easy))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_medium))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_hard))

        // Переключение вкладок
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentDifficulty = when (tab.position) {
                    1 -> "medium"
                    2 -> "hard"
                    else -> "easy"
                }
                observeRecords()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // Загружаем первую вкладку
        observeRecords()
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    /**
     * Подписка на поток рекордов из Room.
     */
    private fun observeRecords() {
        lifecycleScope.launch {
            repo.getTopRecords(currentDifficulty).collectLatest { list ->
                adapter.submit(list)
                binding.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                binding.recycler.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
            }
        }
    }
}

/**
 * Адаптер для списка рекордов.
 */
class RecordsAdapter : RecyclerView.Adapter<RecordsAdapter.VH>() {

    private var items: List<Record> = emptyList()

    fun submit(list: List<Record>) {
        items = list
        notifyDataSetChanged()
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val pos: TextView = view.findViewById(R.id.tvPosition)
        val time: TextView = view.findViewById(R.id.tvTime)
        val date: TextView = view.findViewById(R.id.tvDate)
        val hits: TextView = view.findViewById(R.id.tvHits)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_record, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = items[position]
        holder.pos.text = "#${position + 1}"
        holder.time.text = formatTime(r.timeMillis)
        holder.hits.text = "${r.wallHits} кас."
        holder.date.text = SimpleDateFormat("dd.MM.yy HH:mm", Locale.getDefault())
            .format(Date(r.date))
    }

    override fun getItemCount() = items.size

    private fun formatTime(ms: Long): String {
        val totalSec = ms / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        val tenths = (ms % 1000) / 100
        return String.format(Locale.getDefault(), "%02d:%02d.%d", min, sec, tenths)
    }
}
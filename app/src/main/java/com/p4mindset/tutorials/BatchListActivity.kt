package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class BatchListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: BatchAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_batch_list)

        recyclerView = findViewById(R.id.recyclerViewBatches)
        recyclerView.layoutManager = LinearLayoutManager(this)

        findViewById<FloatingActionButton>(R.id.fabAddBatch).setOnClickListener {
            startActivity(Intent(this, AddBatchActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadBatches()
    }

    private fun loadBatches() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@BatchListActivity)
            val batches = db.appDao().getAllBatches()
            val teachers = db.appDao().getAllTeachers().associateBy { it.id }
            
            adapter = BatchAdapter(batches, teachers)
            recyclerView.adapter = adapter
        }
    }

    class BatchAdapter(
        private val batches: List<Batch>,
        private val teachers: Map<Int, Teacher>
    ) : RecyclerView.Adapter<BatchAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val details: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val batch = batches[position]
            val teacherName = teachers[batch.teacherId]?.name ?: "Unknown Teacher"
            holder.name.text = batch.name
            holder.details.text = "Time: ${batch.time} | Teacher: $teacherName"
        }

        override fun getItemCount() = batches.size
    }
}

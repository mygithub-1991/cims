package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class BatchListActivity : BaseNavigationActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var adapter: BatchAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_batch_list_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Batches")

        recyclerView = findViewById(R.id.recyclerViewBatches)
        emptyState = findViewById(R.id.emptyState)
        recyclerView.layoutManager = LinearLayoutManager(this)

        findViewById<FloatingActionButton>(R.id.fabAddBatch).setOnClickListener {
            startActivity(Intent(this, AddBatchActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstBatch).setOnClickListener {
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

            if (batches.isEmpty()) {
                recyclerView.visibility = View.GONE
                emptyState.visibility = View.VISIBLE
            } else {
                recyclerView.visibility = View.VISIBLE
                emptyState.visibility = View.GONE
                adapter = BatchAdapter(batches, teachers) { batch, action ->
                    when (action) {
                        "edit" -> editBatch(batch)
                        "delete" -> confirmDelete(batch)
                    }
                }
                recyclerView.adapter = adapter
            }
        }
    }

    private fun editBatch(batch: Batch) {
        val intent = Intent(this, AddBatchActivity::class.java)
        intent.putExtra("BATCH_ID", batch.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    private fun confirmDelete(batch: Batch) {
        AlertDialog.Builder(this)
            .setTitle("Delete Batch")
            .setMessage("Are you sure you want to delete ${batch.name}? This can be recovered from the Recovery section.")
            .setPositiveButton("Delete") { _, _ ->
                deleteBatch(batch)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteBatch(batch: Batch) {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@BatchListActivity)
            val updatedBatch = batch.copy(
                isDeleted = true,
                deletedAt = System.currentTimeMillis()
            )
            db.appDao().updateBatch(updatedBatch)
            ToastHelper.success(this@BatchListActivity, "Batch deleted successfully")
            loadBatches()
        }
    }

    class BatchAdapter(
        private val batches: List<Batch>,
        private val teachers: Map<Int, Teacher>,
        private val onAction: (Batch, String) -> Unit
    ) : RecyclerView.Adapter<BatchAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val details: TextView = view.findViewById(android.R.id.text2)
            val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_batch, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val batch = batches[position]
            val teacherName = teachers[batch.teacherId]?.name ?: "Unknown Teacher"
            holder.name.text = batch.name
            holder.details.text = "Time: ${batch.time} | Teacher: $teacherName"

            holder.btnEdit.setOnClickListener {
                onAction(batch, "edit")
            }

            holder.btnDelete.setOnClickListener {
                onAction(batch, "delete")
            }
        }

        override fun getItemCount() = batches.size
    }
}

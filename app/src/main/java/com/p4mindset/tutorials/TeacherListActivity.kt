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

class TeacherListActivity : BaseNavigationActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var adapter: TeacherAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_list_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Teachers")

        recyclerView = findViewById(R.id.recyclerViewTeachers)
        emptyState = findViewById(R.id.emptyState)
        recyclerView.layoutManager = LinearLayoutManager(this)

        findViewById<FloatingActionButton>(R.id.fabAddTeacher).setOnClickListener {
            startActivity(Intent(this, AddTeacherActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstTeacher).setOnClickListener {
            startActivity(Intent(this, AddTeacherActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadTeachers()
    }

    private fun loadTeachers() {
        lifecycleScope.launch {
            val teachers = AppDatabase.getDatabase(this@TeacherListActivity).appDao().getAllTeachers()

            if (teachers.isEmpty()) {
                recyclerView.visibility = View.GONE
                emptyState.visibility = View.VISIBLE
            } else {
                recyclerView.visibility = View.VISIBLE
                emptyState.visibility = View.GONE
                adapter = TeacherAdapter(teachers) { teacher, action ->
                    when (action) {
                        "edit" -> editTeacher(teacher)
                        "delete" -> confirmDelete(teacher)
                    }
                }
                recyclerView.adapter = adapter
            }
        }
    }

    private fun editTeacher(teacher: Teacher) {
        val intent = Intent(this, AddTeacherActivity::class.java)
        intent.putExtra("TEACHER_ID", teacher.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    private fun confirmDelete(teacher: Teacher) {
        AlertDialog.Builder(this)
            .setTitle("Delete Teacher")
            .setMessage("Are you sure you want to delete ${teacher.name}? This can be recovered from the Recovery section.")
            .setPositiveButton("Delete") { _, _ ->
                deleteTeacher(teacher)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteTeacher(teacher: Teacher) {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@TeacherListActivity)
            val updatedTeacher = teacher.copy(
                isDeleted = true,
                deletedAt = System.currentTimeMillis()
            )
            db.appDao().updateTeacher(updatedTeacher)
            ToastHelper.success(this@TeacherListActivity, "Teacher deleted successfully")
            loadTeachers()
        }
    }

    class TeacherAdapter(
        private val teachers: List<Teacher>,
        private val onAction: (Teacher, String) -> Unit
    ) : RecyclerView.Adapter<TeacherAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val subject: TextView = view.findViewById(android.R.id.text2)
            val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_teacher, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val teacher = teachers[position]
            holder.name.text = teacher.name
            holder.subject.text = "Subject: ${teacher.subject} | Contact: ${teacher.contactNumber}"

            holder.btnEdit.setOnClickListener {
                onAction(teacher, "edit")
            }

            holder.btnDelete.setOnClickListener {
                onAction(teacher, "delete")
            }
        }

        override fun getItemCount() = teachers.size
    }
}

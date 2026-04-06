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
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class StudentListActivity : BaseNavigationActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var searchView: SearchView
    private lateinit var adapter: StudentAdapter
    private var allStudents: List<Student> = emptyList()
    private var schools: Map<Int, School> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_list_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Students")

        recyclerView = findViewById(R.id.recyclerViewStudents)
        emptyState = findViewById(R.id.emptyState)
        searchView = findViewById(R.id.searchView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        setupSearchView()

        findViewById<FloatingActionButton>(R.id.fabAddStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterStudents(newText ?: "")
                return true
            }
        })
    }

    private fun filterStudents(query: String) {
        val filteredList = if (query.isEmpty()) {
            allStudents
        } else {
            allStudents.filter { student ->
                student.name.contains(query, ignoreCase = true) ||
                student.rollNumber.contains(query, ignoreCase = true) ||
                student.contactNumber.contains(query, ignoreCase = true) ||
                student.board?.contains(query, ignoreCase = true) == true ||
                (student.schoolId != null && schools[student.schoolId]?.schoolName?.contains(query, ignoreCase = true) == true)
            }
        }
        updateRecyclerView(filteredList)
    }

    override fun onResume() {
        super.onResume()
        loadStudents()
    }

    private fun loadStudents() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@StudentListActivity)
            allStudents = db.appDao().getAllStudents()
            schools = db.appDao().getAllSchools().associateBy { it.id }
            filterStudents(searchView.query.toString())
        }
    }

    private fun updateRecyclerView(students: List<Student>) {
        if (students.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            adapter = StudentAdapter(students) { student, action ->
                when (action) {
                    "edit" -> editStudent(student)
                    "delete" -> confirmDelete(student)
                }
            }
            recyclerView.adapter = adapter
        }
    }

    private fun editStudent(student: Student) {
        val intent = Intent(this, AddStudentActivity::class.java)
        intent.putExtra("STUDENT_ID", student.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    private fun confirmDelete(student: Student) {
        AlertDialog.Builder(this)
            .setTitle("Delete Student")
            .setMessage("Are you sure you want to delete ${student.name}? This can be recovered from the Recovery section.")
            .setPositiveButton("Delete") { _, _ ->
                deleteStudent(student)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteStudent(student: Student) {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@StudentListActivity)
            val updatedStudent = student.copy(
                isDeleted = true,
                deletedAt = System.currentTimeMillis()
            )
            db.appDao().updateStudent(updatedStudent)
            ToastHelper.success(this@StudentListActivity, "Student deleted successfully")
            loadStudents()
        }
    }

    class StudentAdapter(
        private val students: List<Student>,
        private val onAction: (Student, String) -> Unit
    ) : RecyclerView.Adapter<StudentAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val roll: TextView = view.findViewById(android.R.id.text2)
            val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_student, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val student = students[position]
            holder.name.text = student.name

            // Show paid fees vs total fees with payment status
            val paidAmount = String.format("%.0f", student.paidFees)
            val totalAmount = String.format("%.0f", student.totalFees)
            val paymentStatus = if (student.paidFees >= student.totalFees) "✓" else "⚠"
            holder.roll.text = "Roll: ${student.rollNumber} | $paymentStatus Paid: ₹$paidAmount / ₹$totalAmount"

            holder.btnEdit.setOnClickListener {
                onAction(student, "edit")
            }

            holder.btnDelete.setOnClickListener {
                onAction(student, "delete")
            }
        }

        override fun getItemCount() = students.size
    }
}

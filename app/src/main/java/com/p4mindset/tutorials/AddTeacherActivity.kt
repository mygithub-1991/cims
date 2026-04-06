package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.sync.AutoSyncManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTeacherActivity : AppCompatActivity() {

    private var selectedDate: Long = System.currentTimeMillis()
    private var editMode = false
    private var teacherId: Int = 0
    private var existingTeacher: Teacher? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_teacher)

        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        // Check if in edit mode
        editMode = intent.getBooleanExtra("EDIT_MODE", false)
        teacherId = intent.getIntExtra("TEACHER_ID", 0)

        val etName = findViewById<EditText>(R.id.etTeacherName)
        val etSubject = findViewById<EditText>(R.id.etSubject)
        val etContact = findViewById<EditText>(R.id.etTeacherContact)
        val etSalary = findViewById<EditText>(R.id.etSalary)
        val btnDate = findViewById<Button>(R.id.btnDateOfJoining)
        val btnSave = findViewById<Button>(R.id.btnSaveTeacher)

        // Update button text and toolbar title based on mode
        btnSave.text = if (editMode) "Update Teacher" else "Save Teacher"
        supportActionBar?.title = if (editMode) "Edit Teacher" else "Add Teacher"

        // Load existing teacher data if in edit mode
        if (editMode && teacherId > 0) {
            lifecycleScope.launch {
                existingTeacher = AppDatabase.getDatabase(this@AddTeacherActivity).appDao().getTeacherById(teacherId)
                existingTeacher?.let { teacher ->
                    etName.setText(teacher.name)
                    etSubject.setText(teacher.subject)
                    etContact.setText(teacher.contactNumber)
                    etSalary.setText(teacher.salary.toString())
                    selectedDate = teacher.dateOfJoining
                    btnDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)
                }
            }
        }

        btnDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                selectedDate = calendar.timeInMillis
                btnDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(calendar.time)
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val subject = etSubject.text.toString()
            val contact = etContact.text.toString()
            val salaryStr = etSalary.text.toString()

            if (name.isNotEmpty() && subject.isNotEmpty() && contact.isNotEmpty() && salaryStr.isNotEmpty()) {
                lifecycleScope.launch {
                    if (editMode && existingTeacher != null) {
                        // Update existing teacher (updates still go to local DB first)
                        val updatedTeacher = existingTeacher!!.copy(
                            name = name,
                            subject = subject,
                            contactNumber = contact,
                            salary = salaryStr.toDouble(),
                            dateOfJoining = selectedDate,
                            updatedAt = System.currentTimeMillis(),
                            syncPending = true // Mark for sync
                        )
                        AppDatabase.getDatabase(this@AddTeacherActivity).appDao().updateTeacher(updatedTeacher)
                        ToastHelper.success(this@AddTeacherActivity, "Teacher updated successfully")

                        // Trigger sync for updates
                        AutoSyncManager.triggerSyncInBackground(this@AddTeacherActivity)
                    } else {
                        // Add new teacher - Use API-first strategy
                        val teacher = Teacher(
                            name = name,
                            subject = subject,
                            contactNumber = contact,
                            salary = salaryStr.toDouble(),
                            dateOfJoining = selectedDate
                        )

                        val result = com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.saveTeacher(
                            this@AddTeacherActivity,
                            teacher
                        )

                        when (result) {
                            is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedAndSynced -> {
                                ToastHelper.success(this@AddTeacherActivity, "Teacher saved to server")
                            }
                            is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedLocally -> {
                                ToastHelper.success(this@AddTeacherActivity, "Teacher saved locally. Will sync when online.")
                            }
                        }
                    }

                    finish()
                }
            } else {
                ToastHelper.error(this, "Please fill all fields")
            }
        }
    }
}

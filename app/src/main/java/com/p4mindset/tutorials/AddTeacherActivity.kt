package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTeacherActivity : AppCompatActivity() {

    private var selectedDate: Long = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_teacher)

        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val etName = findViewById<EditText>(R.id.etTeacherName)
        val etSubject = findViewById<EditText>(R.id.etSubject)
        val etContact = findViewById<EditText>(R.id.etTeacherContact)
        val etSalary = findViewById<EditText>(R.id.etSalary)
        val btnDate = findViewById<Button>(R.id.btnDateOfJoining)
        val btnSave = findViewById<Button>(R.id.btnSaveTeacher)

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
                val teacher = Teacher(
                    name = name,
                    subject = subject,
                    contactNumber = contact,
                    salary = salaryStr.toDouble(),
                    dateOfJoining = selectedDate
                )

                lifecycleScope.launch {
                    AppDatabase.getDatabase(this@AddTeacherActivity).appDao().insertTeacher(teacher)
                    ToastHelper.success(this@AddTeacherActivity, "Teacher Saved")
                    finish()
                }
            } else {
                ToastHelper.error(this, "Please fill all fields")
            }
        }
    }
}

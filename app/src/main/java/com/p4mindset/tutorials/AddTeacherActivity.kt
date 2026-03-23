package com.p4mindset.tutorials

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class AddTeacherActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_teacher)

            val etName = findViewById<EditText>(R.id.etTeacherName)
        val etSubject = findViewById<EditText>(R.id.etSubject)
        val etContact = findViewById<EditText>(R.id.etTeacherContact)
        val btnSave = findViewById<Button>(R.id.btnSaveTeacher)

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val subject = etSubject.text.toString()
            val contact = etContact.text.toString()

            if (name.isNotEmpty() && subject.isNotEmpty() && contact.isNotEmpty()) {
                val teacher = Teacher(
                    name = name,
                    subject = subject,
                    contactNumber = contact
                )

                lifecycleScope.launch {
                    AppDatabase.getDatabase(this@AddTeacherActivity).appDao().insertTeacher(teacher)
                    Toast.makeText(this@AddTeacherActivity, "Teacher Saved", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

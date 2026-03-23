package com.p4mindset.tutorials

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class AddBatchActivity : AppCompatActivity() {

    private var selectedTeacherId: Int = -1
    private lateinit var teachersList: List<Teacher>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_batch)

        val etName = findViewById<EditText>(R.id.etBatchName)
        val etTime = findViewById<EditText>(R.id.etBatchTime)
        val spinner = findViewById<Spinner>(R.id.spinnerTeachers)
        val btnSave = findViewById<Button>(R.id.btnSaveBatch)

        // Load teachers into spinner
        lifecycleScope.launch {
            teachersList = AppDatabase.getDatabase(this@AddBatchActivity).appDao().getAllTeachers()
            if (teachersList.isEmpty()) {
                Toast.makeText(this@AddBatchActivity, "Please add a teacher first", Toast.LENGTH_LONG).show()
                finish()
                return@launch
            }

            val teacherNames = teachersList.map { it.name }
            val adapter = ArrayAdapter(this@AddBatchActivity, android.R.layout.simple_spinner_item, teacherNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                selectedTeacherId = teachersList[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedTeacherId = -1
            }
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val time = etTime.text.toString()

            if (name.isNotEmpty() && time.isNotEmpty() && selectedTeacherId != -1) {
                val batch = Batch(
                    name = name,
                    time = time,
                    teacherId = selectedTeacherId
                )

                lifecycleScope.launch {
                    AppDatabase.getDatabase(this@AddBatchActivity).appDao().insertBatch(batch)
                    Toast.makeText(this@AddBatchActivity, "Batch Saved", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

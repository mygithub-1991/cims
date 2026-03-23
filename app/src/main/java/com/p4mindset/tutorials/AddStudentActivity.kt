package com.p4mindset.tutorials

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class AddStudentActivity : AppCompatActivity() {

    private var selectedBatchId: Int = -1
    private lateinit var batchesList: List<Batch>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        val etName = findViewById<EditText>(R.id.etName)
        val etRollNumber = findViewById<EditText>(R.id.etRollNumber)
        val etContact = findViewById<EditText>(R.id.etContact)
        val etTotalFees = findViewById<EditText>(R.id.etTotalFees)
        val spinner = findViewById<Spinner>(R.id.spinnerBatches)
        val btnSave = findViewById<Button>(R.id.btnSaveStudent)

        // Load batches into spinner
        lifecycleScope.launch {
            batchesList = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getAllBatches()
            if (batchesList.isEmpty()) {
                Toast.makeText(this@AddStudentActivity, "Please add a batch first", Toast.LENGTH_LONG).show()
                finish()
                return@launch
            }

            val batchNames = batchesList.map { it.name }
            val adapter = ArrayAdapter(this@AddStudentActivity, android.R.layout.simple_spinner_item, batchNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                selectedBatchId = batchesList[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedBatchId = -1
            }
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val roll = etRollNumber.text.toString()
            val contact = etContact.text.toString()
            val feesStr = etTotalFees.text.toString()

            if (name.isNotEmpty() && roll.isNotEmpty() && contact.isNotEmpty() && feesStr.isNotEmpty() && selectedBatchId != -1) {
                val student = Student(
                    name = name,
                    rollNumber = roll,
                    contactNumber = contact,
                    totalFees = feesStr.toDouble(),
                    paidFees = 0.0,
                    batchId = selectedBatchId
                )

                lifecycleScope.launch {
                    AppDatabase.getDatabase(this@AddStudentActivity).appDao().insertStudent(student)
                    Toast.makeText(this@AddStudentActivity, "Student Saved", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

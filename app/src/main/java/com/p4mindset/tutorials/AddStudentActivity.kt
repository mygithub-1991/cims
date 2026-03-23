package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class AddStudentActivity : AppCompatActivity() {

    private var selectedBatchId: Int = -1
    private lateinit var batchesList: List<Batch>
    private var currentRollNumber: String = ""
    private var editMode = false
    private var studentId: Int = 0
    private var existingStudent: Student? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        // Check if in edit mode
        editMode = intent.getBooleanExtra("EDIT_MODE", false)
        studentId = intent.getIntExtra("STUDENT_ID", 0)

        val etRollNumber = findViewById<EditText>(R.id.etRollNumber)
        val etName = findViewById<EditText>(R.id.etName)
        val etContact = findViewById<EditText>(R.id.etContact)
        val etTotalFees = findViewById<EditText>(R.id.etTotalFees)
        val spinnerBatches = findViewById<Spinner>(R.id.spinnerBatches)
        val rgPaymentMode = findViewById<RadioGroup>(R.id.rgPaymentMode)
        val layoutInstallments = findViewById<View>(R.id.layoutInstallments)
        val spinnerInstallmentType = findViewById<Spinner>(R.id.spinnerInstallmentType)
        val etReferredBy = findViewById<EditText>(R.id.etReferredBy)
        val btnSave = findViewById<Button>(R.id.btnSaveStudent)

        // Update button text and toolbar title based on mode
        btnSave.text = if (editMode) "Update Student" else "Complete Admission"
        supportActionBar?.title = if (editMode) "Edit Student" else "Add Student"

        // 1. Roll Number Auto-generation or load existing
        lifecycleScope.launch {
            if (editMode && studentId > 0) {
                existingStudent = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getStudentById(studentId)
                existingStudent?.let { student ->
                    currentRollNumber = student.rollNumber
                    etRollNumber.setText(currentRollNumber)
                    etName.setText(student.name)
                    etContact.setText(student.contactNumber)
                    etTotalFees.setText(student.totalFees.toString())
                    etReferredBy.setText(student.referredBy ?: "")

                    // Set payment mode
                    if (student.paymentMode == "One-time") {
                        rgPaymentMode.check(R.id.rbOneTime)
                    } else {
                        rgPaymentMode.check(R.id.rbInstallments)
                        layoutInstallments.visibility = View.VISIBLE
                    }
                }
            } else {
                val count = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getStudentCount()
                currentRollNumber = "P4${100 + count}"
                etRollNumber.setText(currentRollNumber)
            }
        }

        // 2. Load batches
        lifecycleScope.launch {
            batchesList = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getAllBatches()
            if (batchesList.isEmpty()) {
                ToastHelper.warning(this@AddStudentActivity, "Please add a batch first")
                finish()
                return@launch
            }
            val batchNames = batchesList.map { it.name }
            val adapter = ArrayAdapter(this@AddStudentActivity, android.R.layout.simple_spinner_item, batchNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerBatches.adapter = adapter

            // Set selected batch if in edit mode
            if (editMode && existingStudent != null) {
                val batchIndex = batchesList.indexOfFirst { it.id == existingStudent!!.batchId }
                if (batchIndex >= 0) {
                    spinnerBatches.setSelection(batchIndex)
                }
            }
        }

        spinnerBatches.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedBatchId = batchesList[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 3. Installment Logic
        rgPaymentMode.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbInstallments) {
                layoutInstallments.visibility = View.VISIBLE
            } else {
                layoutInstallments.visibility = View.GONE
            }
        }

        val installmentTypes = listOf("Monthly", "Quarterly", "Half-yearly")
        val installmentAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, installmentTypes)
        installmentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerInstallmentType.adapter = installmentAdapter

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val contact = etContact.text.toString()
            val feesStr = etTotalFees.text.toString()
            val paymentMode = if (rgPaymentMode.checkedRadioButtonId == R.id.rbOneTime) "One-time" else "Installments"
            val installmentType = if (paymentMode == "Installments") spinnerInstallmentType.selectedItem.toString() else null
            val referredBy = etReferredBy.text.toString()

            if (name.isNotEmpty() && contact.isNotEmpty() && feesStr.isNotEmpty() && selectedBatchId != -1) {
                lifecycleScope.launch {
                    if (editMode && existingStudent != null) {
                        // Update existing student
                        val updatedStudent = existingStudent!!.copy(
                            name = name,
                            contactNumber = contact,
                            totalFees = feesStr.toDouble(),
                            batchId = selectedBatchId,
                            paymentMode = paymentMode,
                            installmentType = installmentType,
                            referredBy = referredBy,
                            updatedAt = System.currentTimeMillis()
                        )
                        AppDatabase.getDatabase(this@AddStudentActivity).appDao().updateStudent(updatedStudent)
                        ToastHelper.success(this@AddStudentActivity, "Student updated successfully")
                    } else {
                        // Add new student
                        val student = Student(
                            rollNumber = currentRollNumber,
                            name = name,
                            contactNumber = contact,
                            totalFees = feesStr.toDouble(),
                            paidFees = 0.0,
                            batchId = selectedBatchId,
                            paymentMode = paymentMode,
                            installmentType = installmentType,
                            referredBy = referredBy
                        )
                        AppDatabase.getDatabase(this@AddStudentActivity).appDao().insertStudent(student)
                        ToastHelper.success(this@AddStudentActivity, "Admission Completed: $currentRollNumber")
                    }
                    finish()
                }
            } else {
                ToastHelper.error(this, "Please fill all required fields")
            }
        }
    }
}

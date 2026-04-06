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
import com.p4mindset.tutorials.sync.AutoSyncManager
import kotlinx.coroutines.launch

class AddStudentActivity : AppCompatActivity() {

    private var selectedBatchId: Int = -1
    private var selectedSchoolId: Int? = null
    private lateinit var batchesList: List<Batch>
    private lateinit var schoolsList: List<School>
    private var currentRollNumber: String = ""
    private var editMode = false
    private var studentId: Int = 0
    private var existingStudent: Student? = null
    private var selectedBoard: String? = null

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
        val spinnerSchool = findViewById<Spinner>(R.id.spinnerSchool)
        val spinnerBatches = findViewById<Spinner>(R.id.spinnerBatches)
        val rgPaymentMode = findViewById<RadioGroup>(R.id.rgPaymentMode)
        val layoutInstallments = findViewById<View>(R.id.layoutInstallments)
        val spinnerInstallmentType = findViewById<Spinner>(R.id.spinnerInstallmentType)
        val etReferredBy = findViewById<EditText>(R.id.etReferredBy)
        val spinnerBoard = findViewById<Spinner>(R.id.spinnerBoard)
        val layoutCustomBoard = findViewById<View>(R.id.layoutCustomBoard)
        val etCustomBoard = findViewById<EditText>(R.id.etCustomBoard)
        val btnSave = findViewById<Button>(R.id.btnSaveStudent)

        // Update button text and toolbar title based on mode
        btnSave.text = if (editMode) "Update Student" else "Complete Admission"
        supportActionBar?.title = if (editMode) "Edit Student" else "Add Student"

        // Make Roll Number read-only always (auto-generated)
        etRollNumber.isEnabled = false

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

                    // Store board for later selection
                    selectedBoard = student.board
                }
            } else {
                val count = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getStudentCount()
                currentRollNumber = "P4${100 + count}"
                etRollNumber.setText(currentRollNumber)
            }
        }

        // 2. Load schools
        lifecycleScope.launch {
            schoolsList = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getAllSchools()
            if (schoolsList.isNotEmpty()) {
                val schoolNames = mutableListOf("-- Select School --")
                schoolNames.addAll(schoolsList.map { it.schoolName })

                val schoolAdapter = ArrayAdapter(this@AddStudentActivity, android.R.layout.simple_spinner_item, schoolNames)
                schoolAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerSchool.adapter = schoolAdapter

                // Set selected school if in edit mode - post to ensure adapter is ready
                if (editMode && existingStudent != null && existingStudent!!.schoolId != null) {
                    spinnerSchool.post {
                        val schoolIndex = schoolsList.indexOfFirst { it.id == existingStudent!!.schoolId }
                        if (schoolIndex >= 0) {
                            spinnerSchool.setSelection(schoolIndex + 1) // +1 because of placeholder
                            selectedSchoolId = schoolsList[schoolIndex].id
                        }
                    }
                }
            } else {
                // If no schools, show warning message
                val schoolAdapter = ArrayAdapter(this@AddStudentActivity, android.R.layout.simple_spinner_item, listOf("⚠ No schools available - Please add schools first"))
                schoolAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerSchool.adapter = schoolAdapter
                spinnerSchool.isEnabled = false
            }
        }

        spinnerSchool.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (schoolsList.isNotEmpty() && position > 0) {
                    // position - 1 because first item is placeholder
                    selectedSchoolId = schoolsList[position - 1].id
                } else {
                    selectedSchoolId = null
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedSchoolId = null
            }
        }

        // 3. Load batches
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

            // Set selected batch if in edit mode - post to ensure adapter is ready
            if (editMode && existingStudent != null) {
                spinnerBatches.post {
                    val batchIndex = batchesList.indexOfFirst { it.id == existingStudent!!.batchId }
                    if (batchIndex >= 0) {
                        spinnerBatches.setSelection(batchIndex)
                        selectedBatchId = batchesList[batchIndex].id
                    }
                }
            }
        }

        spinnerBatches.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedBatchId = batchesList[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 4. Installment Logic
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

        // Set installment type if in edit mode
        if (editMode && existingStudent != null && existingStudent!!.installmentType != null) {
            spinnerInstallmentType.post {
                val installmentIndex = installmentTypes.indexOf(existingStudent!!.installmentType)
                if (installmentIndex >= 0) {
                    spinnerInstallmentType.setSelection(installmentIndex)
                }
            }
        }

        // 5. Board Selection
        val boardOptions = listOf("State Board", "ICSE", "CBSE", "Others")
        val boardAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, boardOptions)
        boardAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBoard.adapter = boardAdapter

        spinnerBoard.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = boardOptions[position]
                if (selected == "Others") {
                    layoutCustomBoard.visibility = View.VISIBLE
                    selectedBoard = null // Will be set from custom text field
                } else {
                    layoutCustomBoard.visibility = View.GONE
                    selectedBoard = selected
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Set selected board if in edit mode - post to ensure adapter is ready
        if (editMode && existingStudent != null && selectedBoard != null) {
            spinnerBoard.post {
                val boardIndex = when {
                    boardOptions.contains(selectedBoard) -> {
                        boardOptions.indexOf(selectedBoard)
                    }
                    else -> {
                        // Custom board value - select "Others" and show text field
                        layoutCustomBoard.visibility = View.VISIBLE
                        etCustomBoard.setText(selectedBoard)
                        boardOptions.indexOf("Others")
                    }
                }
                if (boardIndex >= 0) {
                    spinnerBoard.setSelection(boardIndex)
                }
            }
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val contact = etContact.text.toString()
            val feesStr = etTotalFees.text.toString()
            val paymentMode = if (rgPaymentMode.checkedRadioButtonId == R.id.rbOneTime) "One-time" else "Installments"
            val installmentType = if (paymentMode == "Installments") spinnerInstallmentType.selectedItem.toString() else null
            val referredBy = etReferredBy.text.toString()

            // Get board value
            val boardValue = if (spinnerBoard.selectedItem.toString() == "Others") {
                val customBoard = etCustomBoard.text.toString().trim()
                if (customBoard.isNotEmpty()) customBoard else null
            } else {
                spinnerBoard.selectedItem.toString()
            }

            // Validation
            if (name.isEmpty() || contact.isEmpty() || feesStr.isEmpty()) {
                ToastHelper.error(this, "Please fill all required fields")
                return@setOnClickListener
            }

            if (selectedBatchId == -1) {
                ToastHelper.error(this, "Please select a batch")
                return@setOnClickListener
            }

            // Validate school selection
            if (schoolsList.isNotEmpty() && selectedSchoolId == null) {
                ToastHelper.error(this, "Please select a school")
                return@setOnClickListener
            }

            // Validate board selection
            if (boardValue == null) {
                ToastHelper.error(this, "Please select a board or enter custom board name")
                return@setOnClickListener
            }

            if (name.isNotEmpty() && contact.isNotEmpty() && feesStr.isNotEmpty() && selectedBatchId != -1) {
                lifecycleScope.launch {
                    if (editMode && existingStudent != null) {
                        // Update existing student (updates still go to local DB first)
                        val updatedStudent = existingStudent!!.copy(
                            name = name,
                            contactNumber = contact,
                            totalFees = feesStr.toDouble(),
                            batchId = selectedBatchId,
                            paymentMode = paymentMode,
                            installmentType = installmentType,
                            referredBy = referredBy,
                            board = boardValue,
                            schoolId = selectedSchoolId,
                            updatedAt = System.currentTimeMillis(),
                            syncPending = true // Mark for sync
                        )
                        AppDatabase.getDatabase(this@AddStudentActivity).appDao().updateStudent(updatedStudent)
                        ToastHelper.success(this@AddStudentActivity, "Student updated successfully")

                        // Trigger sync for updates
                        AutoSyncManager.triggerSyncInBackground(this@AddStudentActivity)
                    } else {
                        // Add new student - Use API-first strategy with retry on duplicate roll number
                        var attempts = 0
                        var success = false
                        var finalRollNumber = currentRollNumber

                        while (!success && attempts < 5) {
                            try {
                                val student = Student(
                                    rollNumber = finalRollNumber,
                                    name = name,
                                    contactNumber = contact,
                                    totalFees = feesStr.toDouble(),
                                    paidFees = 0.0,
                                    batchId = selectedBatchId,
                                    paymentMode = paymentMode,
                                    installmentType = installmentType,
                                    referredBy = referredBy,
                                    board = boardValue,
                                    schoolId = selectedSchoolId
                                )

                                val result = com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.saveStudent(
                                    this@AddStudentActivity,
                                    student
                                )

                                when (result) {
                                    is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedAndSynced -> {
                                        ToastHelper.success(this@AddStudentActivity, "Admission Completed: $finalRollNumber (Synced to server)")
                                    }
                                    is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedLocally -> {
                                        ToastHelper.success(this@AddStudentActivity, "Admission Completed: $finalRollNumber (Will sync when online)")
                                    }
                                }
                                success = true
                            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                                // Roll number already exists, generate new one
                                attempts++
                                val count = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getStudentCount()
                                finalRollNumber = "P4${100 + count + attempts}"
                            }
                        }

                        if (!success) {
                            ToastHelper.error(this@AddStudentActivity, "Failed to generate unique roll number. Please try again.")
                            return@launch
                        }
                    }
                    finish()
                }
            } else {
                ToastHelper.error(this, "Please fill all required fields")
            }
        }
    }
}

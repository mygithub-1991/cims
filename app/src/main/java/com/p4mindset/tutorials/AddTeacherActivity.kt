package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.textfield.TextInputLayout
import com.p4mindset.tutorials.presentation.teacher.AddTeacherUiState
import com.p4mindset.tutorials.presentation.teacher.AddTeacherViewModel
import com.p4mindset.tutorials.utils.ContactPickerHelper
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Activity for adding or editing a teacher - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - Form validation
 * - Teacher save/update logic
 * - Loading state management
 * - Survives configuration changes
 */
@AndroidEntryPoint
class AddTeacherActivity : AppCompatActivity() {

    // ViewModel injected by Hilt
    private val viewModel: AddTeacherViewModel by viewModels()

    private var selectedDate: Long = System.currentTimeMillis()
    private var editMode = false
    private var teacherId: Int = 0
    private var existingTeacher: Teacher? = null
    private lateinit var contactPickerHelper: ContactPickerHelper
    private var isProcessing = false

    // Contact picker launcher
    private val contactPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                contactPickerHelper.getPhoneNumberFromUri(uri)?.let { phoneNumber ->
                    findViewById<EditText>(R.id.etTeacherContact).setText(phoneNumber)
                }
            }
        }
    }

    // Permission launcher
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        contactPickerHelper.handlePermissionResult(isGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_teacher)

        // Setup Standalone Toolbar with back button
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        editMode = intent.getBooleanExtra("EDIT_MODE", false)
        teacherId = intent.getIntExtra("TEACHER_ID", 0)
        
        supportActionBar?.title = if (editMode) "Edit Teacher" else "Add New Teacher"
        toolbar.setNavigationOnClickListener { finish() }

        // Initialize contact picker helper
        contactPickerHelper = ContactPickerHelper(this, contactPickerLauncher, permissionLauncher)

        val etName = findViewById<EditText>(R.id.etTeacherName)
        val etSubject = findViewById<EditText>(R.id.etSubject)
        val etContact = findViewById<EditText>(R.id.etTeacherContact)
        val contactInputLayout = findViewById<TextInputLayout>(R.id.tilTeacherContact)
        val etSalary = findViewById<EditText>(R.id.etSalary)
        val btnDate = findViewById<Button>(R.id.btnDateOfJoining)
        val btnSave = findViewById<Button>(R.id.btnSaveTeacher)

        // Setup contact picker icon click
        contactInputLayout.setEndIconOnClickListener {
            contactPickerHelper.pickContact()
        }

        btnSave.text = if (editMode) "Update Teacher" else "Save Teacher"

        // Setup observers BEFORE loading data
        setupObservers(btnSave, findViewById(R.id.progressBar), etName, etSubject, etContact, etSalary, btnDate)

        // Load teacher data via ViewModel
        if (editMode && teacherId > 0) {
            viewModel.loadTeacher(teacherId)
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
            saveTeacher(etName, etSubject, etContact, etSalary)
        }
    }

    /**
     * Setup LiveData observers for ViewModel state
     */
    private fun setupObservers(btnSave: Button, progressBar: ProgressBar, etName: EditText, etSubject: EditText, etContact: EditText, etSalary: EditText, btnDate: Button) {
        // Observe UI state
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is AddTeacherUiState.Loading -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddTeacherUiState.Loaded -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                }
                is AddTeacherUiState.Saving -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddTeacherUiState.Saved -> {
                    isProcessing = false
                    ToastHelper.success(this, state.message)
                    finish()
                }
                is AddTeacherUiState.ValidationError -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
                is AddTeacherUiState.Error -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
            }
        }

        // Observe teacher data (for edit mode)
        viewModel.teacherData.observe(this) { teacher ->
            teacher?.let {
                existingTeacher = it
                selectedDate = it.dateOfJoining

                etName.setText(it.name)
                etSubject.setText(it.subject)
                etContact.setText(it.contactNumber)
                etSalary.setText(it.salary.toString())
                btnDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)
            }
        }
    }

    private fun saveTeacher(etName: EditText, etSubject: EditText, etContact: EditText, etSalary: EditText) {
        if (isProcessing) return

        // Collect form data
        val name = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etName.text.toString())
        val subject = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etSubject.text.toString())
        val contact = etContact.text.toString().trim()
        val salaryStr = etSalary.text.toString().trim()

        // Delegate to ViewModel - validation and save logic now in ViewModel!
        viewModel.saveTeacher(
            name = name,
            subject = subject,
            contact = contact,
            salary = salaryStr,
            dateOfJoining = selectedDate,
            existingTeacher = existingTeacher
        )
    }
}

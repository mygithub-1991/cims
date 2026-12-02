package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.presentation.batch.AddBatchUiState
import com.p4mindset.tutorials.presentation.batch.AddBatchViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Activity for adding or editing a batch - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - Form validation
 * - Batch save/update logic
 * - Loading state management
 * - Survives configuration changes
 */
@AndroidEntryPoint
class AddBatchActivity : AppCompatActivity() {

    // ViewModel injected by Hilt
    private val viewModel: AddBatchViewModel by viewModels()

    private var selectedTeacherId: Int = -1
    private lateinit var teachersList: List<Teacher>
    private var editMode = false
    private var batchId: Int = 0
    private var existingBatch: Batch? = null
    private var isProcessing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_batch)

        // Setup Standalone Toolbar with back button
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        editMode = intent.getBooleanExtra("EDIT_MODE", false)
        batchId = intent.getIntExtra("BATCH_ID", 0)

        supportActionBar?.title = if (editMode) "Edit Batch" else "Add New Batch"
        toolbar.setNavigationOnClickListener { finish() }

        val etName = findViewById<EditText>(R.id.etBatchName)
        val etTime = findViewById<EditText>(R.id.etBatchTime)
        val spinner = findViewById<Spinner>(R.id.spinnerTeachers)
        val btnSave = findViewById<Button>(R.id.btnSaveBatch)

        btnSave.text = if (editMode) "Update Batch" else "Save Batch"

        // Setup observers BEFORE loading data
        setupObservers(btnSave, findViewById(R.id.progressBar), etName, etTime)

        // Load batch data via ViewModel if editing
        if (editMode && batchId > 0) {
            viewModel.loadBatch(batchId)
        }

        // Load teachers into spinner
        lifecycleScope.launch {
            teachersList = AppDatabase.getDatabase(this@AddBatchActivity).appDao().getAllTeachers()
            if (teachersList.isEmpty()) {
                ToastHelper.warning(this@AddBatchActivity, "Please add a teacher first")
                finish()
                return@launch
            }

            val teacherNames = teachersList.map { it.name }
            val adapter = ArrayAdapter(this@AddBatchActivity, android.R.layout.simple_spinner_item, teacherNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter

            // Set selected teacher if editing
            if (editMode && existingBatch != null) {
                val teacherIndex = teachersList.indexOfFirst { it.id == existingBatch!!.teacherId }
                if (teacherIndex >= 0) {
                    spinner.setSelection(teacherIndex)
                }
            }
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
            saveBatch(etName, etTime)
        }
    }

    /**
     * Setup LiveData observers for ViewModel state
     */
    private fun setupObservers(btnSave: Button, progressBar: ProgressBar, etName: EditText, etTime: EditText) {
        // Observe UI state
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is AddBatchUiState.Loading -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddBatchUiState.Loaded -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                }
                is AddBatchUiState.Saving -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddBatchUiState.Saved -> {
                    isProcessing = false
                    ToastHelper.success(this, state.message)
                    finish()
                }
                is AddBatchUiState.ValidationError -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
                is AddBatchUiState.Error -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
            }
        }

        // Observe batch data (for edit mode)
        viewModel.batchData.observe(this) { batch ->
            batch?.let {
                existingBatch = it
                selectedTeacherId = it.teacherId

                etName.setText(it.name)
                etTime.setText(it.time)
            }
        }
    }

    private fun saveBatch(etName: EditText, etTime: EditText) {
        if (isProcessing) return

        // Collect form data
        val name = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etName.text.toString())
        val time = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etTime.text.toString())

        // Delegate to ViewModel - validation and save logic now in ViewModel!
        viewModel.saveBatch(
            name = name,
            time = time,
            teacherId = selectedTeacherId,
            existingBatch = existingBatch
        )
    }
}
